import Foundation
import SwiftUI

private enum MenuFilter: String, CaseIterable, Identifiable, Equatable {
    case all, month, best
    var id: String { rawValue }
    var label: String {
        switch self {
        case .all: return "全部"
        case .month: return "本月"
        case .best: return "高分"
        }
    }
}

struct MenuView: View {
    @EnvironmentObject private var store: AppStore
    let onOpenSettings: () -> Void
    let onOpenRecipe: (String) -> Void
    let onOpenPromoCard: (String) -> Void
    let onMake: () -> Void

    @State private var filter: MenuFilter = .all

    private var recipes: [Recipe] {
        let calendar = Calendar.current
        return store.recentRecipes.filter { recipe in
            switch filter {
            case .all: return true
            case .month:
                return calendar.isDate(recipe.createdAt.date, equalTo: Date(), toGranularity: .month)
            case .best:
                return recipe.rating >= 4
            }
        }
    }

    private var grouped: [MenuDay] {
        let calendar = Calendar.current
        let groups = Dictionary(grouping: recipes) { calendar.startOfDay(for: $0.createdAt.date) }
        return groups.sorted { $0.key > $1.key }.map {
            MenuDay(id: $0.key, recipes: $0.value.sorted { $0.createdAt > $1.createdAt })
        }
    }

    private var average: Double {
        guard !store.data.recipes.isEmpty else { return 0 }
        return Double(store.data.recipes.map(\.rating).reduce(0, +)) / Double(store.data.recipes.count)
    }

    private var monthCount: Int {
        let calendar = Calendar.current
        return store.data.recipes.filter {
            calendar.isDate($0.createdAt.date, equalTo: Date(), toGranularity: .month)
        }.count
    }

    var body: some View {
        AdaptivePage(maxWidth: 920) {
            VStack(alignment: .leading, spacing: 12) {
                header
                summary
                filters
                if recipes.isEmpty {
                    EmptyState(
                        title: store.data.recipes.isEmpty ? "日记还是空的" : "这个筛选下还没有",
                        message: store.data.recipes.isEmpty
                            ? "调好的每一杯都会自动收进这里，像一本慢慢写厚的咖啡日记。"
                            : "换一个筛选条件，或者去调一杯新的。",
                        actionTitle: "去调一杯",
                        action: onMake
                    )
                    .frostPanel(28)
                } else {
                    ForEach(grouped) { group in
                        dayHeader(group.id, count: group.recipes.count)
                        ForEach(group.recipes) { recipe in
                            VStack(alignment: .leading, spacing: 9) {
                                Button { onOpenRecipe(recipe.id) } label: { MenuRecipeCard(recipe: recipe) }
                                    .buttonStyle(.plain)
                                HStack {
                                    Text(recipe.dateTitle).font(.mono(11)).foregroundStyle(C.muted)
                                    Spacer()
                                    Button { onOpenPromoCard(recipe.id) } label: {
                                        HStack(spacing: 5) { Image("tasting_pass").resizable().frame(width: 26, height: 26); Text("制作随杯卡") }
                                            .font(.system(size: 12, weight: .medium)).padding(.horizontal, 12).frame(height: 35)
                                            .foregroundStyle(C.ink).liquidGlassSurface(in: Capsule(), interactive: true)
                                    }.buttonStyle(.plain)
                                }
                            }.padding(18).frostPanel(27, color: recipe.stirred ? C.peach : C.sky)
                        }
                    }
                    footer
                }
            }
            .padding(.top, 12)
        }
    }

    private var header: some View {
        HStack {
            Text("配方日记").font(.display(30)).foregroundStyle(C.ink)
            Spacer()
            Button(action: onOpenSettings) {
                Label("设置与数据", systemImage: "slider.horizontal.3")
                    .font(.system(size: 13, weight: .medium)).foregroundStyle(C.ink)
                    .padding(.horizontal, 15).frame(height: 42)
                    .liquidGlassSurface(in: Capsule(), interactive: true)
            }.buttonStyle(.plain)
        }
    }

    private var summary: some View {
        let rating = average == 0 ? "—" : String(format: "%.1f", average)
        return HStack(spacing: 0) {
            summaryValue("共计", "\(store.data.recipes.count) 杯")
            summaryValue("本月", "\(monthCount) 杯")
            summaryValue("均分", rating)
            summaryValue("咖啡豆", "\(Set(store.data.recipes.compactMap(\.beanId)).count) 支")
        }.padding(.vertical,14).frostPanel(24,color:C.peach)
    }

    private func summaryValue(_ name: String, _ value: String) -> some View {
        VStack(spacing:5) {
            Text(value).font(.mono(19, weight: .semibold)).foregroundStyle(C.ink).lineLimit(1).minimumScaleFactor(0.65)
            Text(name).font(.system(size:11)).foregroundStyle(C.inkSoft)
        }.frame(maxWidth:.infinity)
    }

    private var filters: some View {
        Picker("配方筛选", selection: $filter) {
            ForEach(MenuFilter.allCases) { item in
                Text(item.label).tag(item)
            }
        }.pickerStyle(.segmented)
    }

    private func dayHeader(_ date: Date, count: Int) -> some View {
        HStack(spacing: 7) {
            Text(dayTitle(date))
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(C.inkSoft)
            Text("\(count) 杯")
                .font(.mono(9))
                .foregroundStyle(C.mutedLight)
            Spacer()

        }
        .padding(.top, 8)
    }

    private var footer: some View {
        VStack(spacing: 5) {
            Rectangle().fill(C.line).frame(width: 36, height: 1)
            Text("一杯一杯，慢慢写厚。")
                .font(.system(size: 11))
                .foregroundStyle(C.muted)
            Text("YIBEI · KEEP DRINKING SLOWLY")
                .font(.mono(8))
                .foregroundStyle(C.mutedLight)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 24)
    }

    private func monthTitle() -> String {
        let f = DateFormatter()
        f.dateFormat = "yyyy · MM"
        return f.string(from: Date())
    }

    private func dayTitle(_ date: Date) -> String {
        let calendar = Calendar.current
        if calendar.isDateInToday(date) { return "今天" }
        if calendar.isDateInYesterday(date) { return "昨天" }
        let f = DateFormatter()
        f.locale = Locale(identifier: "zh_CN")
        f.dateFormat = "M月d日 EEE"
        return f.string(from: date)
    }
}

private struct MenuRecipeCard: View {
    let recipe: Recipe
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 14) {
                VStack(alignment:.leading,spacing: 9) {
                    BeanRating(rating: recipe.rating, size: 13)
                    Text(recipe.name).font(.display(21)).tracking(-0.5).foregroundStyle(C.ink).lineLimit(2)
                    Text(recipe.beanName.isEmpty ? "未记豆子" : recipe.beanName)
                    HStack(spacing: 9) {
                        Text("\(recipe.totalGrams)g  ·  \(recipe.layers.count) 层").font(.mono(13,weight:.medium))
                        if let price = recipe.price { Text("¥\(price)").font(.mono(13)).foregroundStyle(C.forest) }
                    }
                    RatioRibbon(layers:recipe.layers)
                    Text(recipe.layers.map(\.name).joined(separator:" / ")).lineLimit(2)
                }.frame(maxWidth:.infinity,alignment:.leading).font(.system(size:12)).foregroundStyle(C.inkSoft)
                MiniCupView(layers:recipe.layers,mixed:recipe.stirred,capacity:recipe.resolvedCapacity,glass:recipe.glass)
                    .frame(width:112,height:140).shadow(color:.black.opacity(0.15), radius:9,y:7)
            }
            if !recipe.notes.isEmpty { Text(recipe.notes).font(.system(size: 13)).foregroundStyle(C.inkSoft).lineLimit(2) }
        }.contentShape(Rectangle())
    }
}

private struct MenuDay: Identifiable {
    let id: Date
    let recipes: [Recipe]
}
