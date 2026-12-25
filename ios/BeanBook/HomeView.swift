import Foundation
import SwiftUI

struct HomeView: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.colorScheme) private var scheme
    let onOpenBean: (String) -> Void
    let onOpenRecipe: (String) -> Void
    let onSeeBeans: () -> Void
    let onSeeMenu: () -> Void
    let onHistory: () -> Void
    let onAddBean: () -> Void
    let onMake: () -> Void
    let onStats: () -> Void

    private var latest: Recipe? { store.recentRecipes.first }
    private var average: Double {
        guard !store.data.recipes.isEmpty else { return 0 }
        return Double(store.data.recipes.map(\.rating).reduce(0, +)) / Double(store.data.recipes.count)
    }

    private var days: [Date] {
        let now = Date(), cal = Calendar.current
        let monday = (cal.component(.weekday, from: now) + 5) % 7
        return (0..<7).compactMap { cal.date(byAdding: .day, value: $0 - monday, to: now) }
    }

    private var counts: [Date: Int] {
        store.data.recipes.reduce(into: [:]) { result, recipe in
            let date = Date(timeIntervalSince1970: Double(recipe.createdAt) / 1000)
            result[Calendar.current.startOfDay(for: date), default: 0] += 1
        }
    }

    var body: some View {
        AdaptivePage(maxWidth: 660) {
            VStack(alignment: .leading, spacing: 18) {
                HStack {
                    VStack(alignment: .leading, spacing: 3) {
                        Text("今天").font(.display(32))
                        Text(Date(), format: .dateTime.month(.wide).day().weekday(.wide).locale(Locale(identifier: "zh_CN")))
                            .font(.system(size: 13)).foregroundStyle(C.muted)
                    }
                    Spacer()
                    RoundIconButton(systemName: "plus", accessibilityLabel: "添加豆子", action: onAddBean)
                    RoundIconButton(systemName: "chart.bar.fill", accessibilityLabel: "查看统计", action: onStats)
                }.floatIn(0, lift: 12)
                week.floatIn(1, lift: 17)
                Button(action: onMake) {
                    ZStack(alignment: .bottom) {
                        Image(decorative: "crema").resizable().scaledToFit().frame(height: 274).padding(.bottom, 7)
                        HStack(spacing: 10) {
                            Text("调一杯").font(.system(size: 16, weight: .semibold))
                            Image(systemName: "arrow.up.right").font(.system(size: 14, weight: .bold))
                        }.padding(.horizontal, 25).frame(height: 49).actionCapsule()
                    }.frame(maxWidth: .infinity).contentShape(Rectangle())
                }.buttonStyle(.plain).floatIn(2, lift: 34)
                HStack(spacing: 12) {
                    widget("豆仓", formatGrams(store.data.totalRemaining), "共 \(store.data.beans.count) 支", onSeeBeans, true)
                    widget("菜单", "\(store.data.menu.count) 款", average == 0 ? "暂无评分" : String(format:"均分 %.1f", average), onSeeMenu, false)
                }
                heading("最近调过", action: onHistory).floatIn(5)
                if store.recentRecipes.isEmpty {
                    EmptyState(title: "还没有制作记录", message: "从菜单选一杯，或从自由创作开始。", actionTitle: "去调一杯", action: onMake)
                }
                ForEach(Array(store.recentRecipes.prefix(3).enumerated()), id: \.element.id) { index, recipe in
                    Button { onOpenRecipe(recipe.id) } label: {
                        HStack(spacing: 14) {
                            MiniCupView(layers: recipe.layers, mixed: recipe.stirred, capacity: recipe.resolvedCapacity, glass: recipe.glass, art: recipe.latteArt).frame(width: 50, height: 60)
                            VStack(alignment: .leading, spacing: 5) {
                                Text(recipe.name).font(.display(16))
                                Text("\(recipe.beanName)  ·  \(recipe.totalGrams)g  ·  \(recipe.layers.count) 层").font(.system(size: 12)).foregroundStyle(C.muted)
                                if !recipe.notes.isEmpty { Text(recipe.notes).font(.system(size: 11)).foregroundStyle(C.muted) }
                            }.lineLimit(1)
                            Spacer(minLength: 1)
                            VStack(alignment: .trailing, spacing: 7) {
                                Text(recipe.dateTitle).font(.mono(11)).foregroundStyle(C.muted)
                                BeanRating(rating: recipe.rating, size: 11)
                            }
                        }.contentShape(Rectangle())
                    }.buttonStyle(.plain).floatIn(index + 5)
                }
                heading("最近在用", action: onSeeBeans)
                ForEach(Array(store.recentBeans.prefix(5))) { bean in
                    Button { onOpenBean(bean.id) } label: {
                        HStack(spacing: 13) {
                            BeanArtwork(bean: bean, showStatus: false, bare: true).frame(width: 50, height: 62)
                            VStack(alignment: .leading, spacing: 5) {
                                Text(bean.name).font(.display(16))
                                Text("\(bean.roaster.isEmpty ? bean.process : bean.roaster) · \(bean.roast.short) · 第\(bean.ageDays)天").font(.system(size: 12)).foregroundStyle(C.muted)
                            }.lineLimit(1)
                            Spacer(minLength: 1)
                            VStack(alignment: .trailing) {
                                StatusPill(status: bean.status)
                                Text("\(formatGrams(bean.remainingGrams)) / \(formatGrams(bean.totalGrams))").font(.mono(11))
                            }
                        }.contentShape(Rectangle())
                    }.buttonStyle(.plain)
                }
                OutlineActionButton(title: "＋  添加豆子", action: onAddBean)
            }.padding(.top, 12).foregroundStyle(C.ink)
        }
    }

    private var week: some View {
        let totals = counts
        return Button(action: onStats) {
            HStack(spacing: 0) {
                ForEach(Array(days.enumerated()), id: \.offset) { i, date in
                    let today = Calendar.current.isDateInToday(date)
                    let count = totals[Calendar.current.startOfDay(for: date), default: 0]
                    VStack(spacing: 5) {
                        Text(["一","二","三","四","五","六","日"][i]).font(.system(size: 11)).opacity(0.74)
                        Text("\(Calendar.current.component(.day, from: date))").font(.mono(17, weight: .semibold))
                        Circle().fill(count > 0 ? (today ? Color.white : C.lime) : .clear).frame(width: 5,height: 5)
                    }.foregroundStyle(today ? .white : C.ink).frame(width: 40, height: 64)
                        .background(today ? Color(hex: "EF692B") : .clear, in: Capsule())
                        .frame(maxWidth: .infinity).accessibilityElement(children: .combine).accessibilityValue("\(count) 杯")
                }
            }.contentShape(Rectangle())
        }.buttonStyle(.plain)
    }

    private func heading(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack { Text(title).font(.display(20)); Spacer(); Text("查看全部  ›").font(.system(size: 13)).foregroundStyle(C.muted) }
        }.buttonStyle(.plain).padding(.top, 6)
    }

    private func widget(_ title: String, _ value: String, _ note: String, _ action: @escaping () -> Void, _ beans: Bool) -> some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 5) {
                HStack { Text(title).font(.system(size: 14, weight: .semibold)); Spacer(); Image(systemName: "arrow.up.right").font(.system(size: 12)) }
                Spacer()
                Text(value).font(.mono(23, weight: .bold)).lineLimit(1).minimumScaleFactor(0.65).padding(.trailing, 44)
                Text(note).font(.system(size: 12)).foregroundStyle(C.inkSoft)
            }.frame(height: 97).padding(15).frame(maxWidth: .infinity)
            .overlay(alignment: .bottomTrailing) {
                if beans { Image(decorative: "beans_2").resizable().scaledToFit().frame(width: 60, height: 78).padding(6) }
                else if let latest {
                    MiniCupView(layers: latest.layers, mixed: latest.stirred, capacity: latest.resolvedCapacity, glass: latest.glass, art: latest.latteArt).frame(width: 52, height: 70).rotationEffect(.degrees(9)).padding(9)
                }
            }.frostPanel(25, color: beans ? C.peach : C.sky)
        }.buttonStyle(.plain).floatIn(beans ? 3 : 4, from: beans ? -1 : 1)
    }
}

struct ProgressBar: View {
    let value: Double
    var tint: Color = C.lime
    var height: CGFloat = 4

    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule().fill(C.lineSoft)
                Capsule()
                    .fill(tint)
                    .frame(width: max(geo.size.width * CGFloat(min(max(value, 0), 1)), value > 0 ? CGFloat(4) : 0))
            }
        }
        .frame(height: height)
    }
}

