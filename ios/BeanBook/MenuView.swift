import Foundation
import SwiftUI

struct MenuView: View {
    @EnvironmentObject private var store: AppStore
    var choosing = false
    var flight: Namespace.ID? = nil
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    let onOpenRecipe: (String) -> Void
    let onOpenPromoCard: (String) -> Void
    let onAdd: () -> Void
    let onManage: () -> Void
    let onBrew: (Recipe) -> Void
    @State private var filter = 0

    private var items: [Recipe] {
        store.data.menu.filter {
            if filter == 1 { return Calendar.current.isDate($0.createdAt.date, equalTo: Date(), toGranularity: .month) }
            return filter != 2 || $0.rating >= 4
        }
    }
    var body: some View {
        AdaptivePage {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    Text(choosing ? "调一杯" : "菜单").font(.display(30))
                    Spacer()
                    if !choosing {
                        Menu {
                            Button("管理菜单", systemImage: "list.bullet", action: onManage)
                        } label: { Image(systemName: "ellipsis").frame(width: 44, height: 44).glassButton() }
                        .accessibilityLabel("更多")
                    }
                    Button(action: onAdd) {
                        Label(choosing ? "自由创作" : "新增菜单", systemImage: "plus")
                            .font(.system(size: 14, weight: .medium)).padding(.horizontal, 15).frame(height: 44).actionCapsule()
                    }.buttonStyle(.plain)
                }.floatIn(0, lift: 12)
                Text(choosing ? "选择一杯" : "常备配方  /  \(store.data.menu.count) 款")
                    .font(.subheadline).foregroundStyle(C.inkSoft).floatIn(1, lift: 15)
                if !choosing {
                    Picker("筛选菜单", selection: $filter) {
                        Text("全部").tag(0); Text("本月新增").tag(1); Text("高分").tag(2)
                    }.pickerStyle(.segmented).floatIn(2)
                }
                if items.isEmpty {
                    Text(store.data.menu.isEmpty ? (choosing ? "从自由创作开始，完成后也会加入菜单。" : "点「新增菜单」，保存你的第一款配方。") : "没有符合条件的配方。")
                        .frame(maxWidth: .infinity).padding(24).frostPanel().foregroundStyle(C.inkSoft)
                }
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(minimum: 0), spacing: 12), count: 2), spacing: 14) {
                    ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                        VStack(alignment: .leading, spacing: 9) {
                            Button { onOpenRecipe(item.id) } label: {
                                VStack(alignment: .leading, spacing: 7) {
                                    MiniCupView(layers: item.layers, mixed: item.stirred, capacity: item.resolvedCapacity,
                                                glass: item.glass, art: item.latteArt).frame(height: 130)
                                        .cupFlight(item.id, namespace: flight, source: true)
                                    Text(item.name).font(.display(17)).lineLimit(1).minimumScaleFactor(0.85)
                                    Text(item.beanName.isEmpty ? "不记豆子" : "\(item.beanName) · \(item.beanGrams) g")
                                        .font(.caption).lineLimit(1).truncationMode(.middle).foregroundStyle(C.inkSoft)
                                    HStack {
                                        Text("\(item.totalGrams) g")
                                        Spacer()
                                        if let price = item.price { Text("¥\(price)") }
                                    }.font(.mono(12)).foregroundStyle(C.forest)
                                }.frame(maxWidth: .infinity, alignment: .leading).contentShape(Rectangle())
                            }.buttonStyle(.plain)
                            if !choosing {
                                HStack(spacing: 10) {
                                    Button("制作") { onBrew(item) }.frame(maxWidth: .infinity).frame(height: 44).actionCapsule()
                                    Button { onOpenPromoCard(item.id) } label: {
                                        Image(systemName: "rectangle.on.rectangle").frame(width: 44, height: 44).glassButton()
                                    }.accessibilityLabel("制作随杯卡")
                                }.buttonStyle(.plain).font(.subheadline)
                            }
                        }.padding(12).frame(maxWidth: .infinity).frostPanel(25, color: item.stirred ? C.peach : C.card)
                            .floatIn(2 + index, from: index.isMultiple(of: 2) ? -1 : 1, lift: 38)
                            .transition(.scale(scale: 0.94).combined(with: .opacity))
                    }
                }
            }.foregroundStyle(C.ink).padding(.top, 12)
                .animation(reduceMotion ? nil : .spring(duration: 0.37, bounce: 0.09), value: filter)
        }
    }
}

struct ManageMenu: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    let edit: (Recipe) -> Void
    @State private var remove: Recipe?

    var body: some View {
        AdaptivePage {
            VStack(spacing: 15) {
                JournalHeader(title: "管理菜单", back: { dismiss() })
                if store.data.menu.isEmpty { Text("菜单里还没有配方").foregroundStyle(C.muted) }
                ForEach(store.data.menu) { item in
                    HStack {
                        Text(item.name).font(.headline)
                        Spacer()
                        Button("编辑") { edit(item) }.padding(12).glassButton()
                        Button("移除", role: .destructive) { remove = item }.padding(12).glassButton()
                    }.padding(14).frostPanel()
                }
            }.padding(.top, 12)
        }.alert("从菜单移除这款配方？", isPresented: Binding(get: { remove != nil }, set: { if !$0 { remove = nil } })) {
            Button("移除", role: .destructive) { if let remove { store.deleteRecipe(remove) } }
            Button("取消", role: .cancel) {}
        } message: { Text("咖啡记录、豆子记录和库存不变。") }
    }
}

struct JournalHeader: View {
    let title: String
    let back: () -> Void
    var body: some View {
        HStack {
            RoundIconButton(systemName: "chevron.left", accessibilityLabel: "返回", action: back)
            Text(title).font(.display(23)).foregroundStyle(C.ink)
            Spacer()
        }
    }
}

struct HistoryView: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    let beans: Bool
    let open: (String) -> Void
    @State private var selected = Calendar.current.startOfDay(for: Date())
    @State private var month = false
    private var cal: Calendar {
        var c = Calendar(identifier: .gregorian); c.firstWeekday = 2; return c
    }
    private var groups: [Date: [Recipe]] {
        Dictionary(grouping: store.recentRecipes.filter {
            !beans || ($0.beanGrams > 0 && !$0.beanName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
        }) {
            cal.startOfDay(for: $0.createdAt.date)
        }
    }
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var forward = true
    private func move(_ direction: Int) {
        forward = direction > 0
        let date = cal.date(byAdding: month ? .month : .weekOfYear, value: direction, to: selected) ?? selected
        withAnimation(reduceMotion ? nil : .spring(duration: 0.38, bounce: 0.07)) {
            selected = min(date, cal.startOfDay(for: Date()))
        }
    }
    private var days: [Date] {
        let first = month ? cal.dateInterval(of: .month, for: selected)!.start : selected
        let offset = (cal.component(.weekday, from: first) + 5) % 7
        let count = month ? ((offset + cal.range(of: .day, in: .month, for: first)!.count + 6) / 7) * 7 : 7
        return (0..<count).compactMap { cal.date(byAdding: .day, value: $0 - offset, to: first) }
    }
    var body: some View {
        let entries = groups
        return AdaptivePage {
            VStack(alignment: .leading, spacing: 16) {
                JournalHeader(title: beans ? "豆子记录" : "咖啡记录", back: { dismiss() })
                HStack {
                    Button { move(-1) } label: { Image(systemName: "chevron.left").frame(width: 33,height: 40) }.accessibilityLabel("上一页")
                    Text("\(String(cal.component(.year, from: selected))) 年 \(cal.component(.month, from: selected)) 月").font(.headline)
                    Button { move(1) } label: { Image(systemName: "chevron.right").frame(width: 33,height: 40) }
                        .disabled(cal.isDate(selected, equalTo: Date(), toGranularity: month ? .month : .weekOfYear)).accessibilityLabel("下一页")
                    Spacer()
                    Picker("日历", selection: $month) {
                        Text("周").tag(false); Text("月").tag(true)
                    }.pickerStyle(.segmented).frame(width: 105)
                }
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 0), count: 7), spacing: 5) {
                    ForEach(Array("一二三四五六日"), id: \.self) { Text(String($0)).font(.caption).foregroundStyle(C.muted) }
                    ForEach(days, id: \.self) { date in
                        let chosen = cal.isDate(selected, inSameDayAs: date)
                        Button { selected = date } label: {
                            VStack(spacing: 4) {
                                Text("\(cal.component(.day, from: date))").font(.mono(15))
                                Circle().fill(entries[date] == nil ? Color.clear : chosen ? .white : C.lime).frame(width: 5, height: 5)
                            }.frame(maxWidth: .infinity).frame(height: 44)
                                .foregroundStyle(chosen ? .white : C.ink)
                                .background {
                                    if chosen {
                                        let accent = Color(hex: "DF6228")
                                        Capsule().fill(accent).artworkLight(accent)
                                    }
                                }
                        }.buttonStyle(.plain).disabled(date > Date()).opacity(date > Date() ? 0.28 : 1)
                            .accessibilityLabel("\(date.dayLabel)，\(entries[date]?.count ?? 0) 条")
                    }
                }.id(days.first)
                    .transition(reduceMotion ? .opacity : .asymmetric(
                        insertion: .offset(x: forward ? 46 : -46).combined(with: .opacity),
                        removal: .offset(x: forward ? -38 : 38).combined(with: .opacity)))
                    .padding(12).frostPanel(25).floatIn(1)
                HStack {
                    Text(selected.dayLabel).font(.display(18))
                    Spacer()
                    Button("今天") { selected = cal.startOfDay(for: Date()) }.font(.subheadline).foregroundStyle(C.limeDeep)
                }
                if entries[selected] == nil {
                    Text("这一天还没有记录").frame(maxWidth: .infinity).padding(25).frostPanel().foregroundStyle(C.muted)
                }
                ForEach(Array((entries[selected] ?? []).enumerated()), id: \.element.id) { index, cup in
                    Button { open(cup.id) } label: {
                        HStack {
                            if beans {
                                Text(cup.beanName).font(.headline).multilineTextAlignment(.leading)
                                Spacer(minLength: 0)
                                Text("\(cup.beanGrams) g").font(.headline.bold()).monospacedDigit().fixedSize()
                            } else {
                                MiniCupView(layers: cup.layers, mixed: cup.stirred, capacity: cup.resolvedCapacity,
                                            glass: cup.glass, art: cup.latteArt).frame(width: 64, height: 76)
                                VStack(alignment: .leading, spacing: 5) {
                                    Text(cup.name).font(.headline)
                                    Text(cup.layers.map { "\($0.name) \($0.grams)g" }.joined(separator: " · "))
                                        .font(.caption).foregroundStyle(C.inkSoft)
                                }
                                Spacer()
                                Text(cup.createdAt.date, style: .time).font(.caption2).foregroundStyle(C.muted)
                            }
                        }.padding(beans ? 18 : 13).frostPanel(24)
                            .contentShape(RoundedRectangle(cornerRadius: 24)).floatIn(2 + index)
                    }.buttonStyle(.plain)
                }
            }.padding(.top, 12).foregroundStyle(C.ink)
                .animation(reduceMotion ? nil : .spring(duration: 0.38, bounce: 0.09), value: month)
        }
    }
}
