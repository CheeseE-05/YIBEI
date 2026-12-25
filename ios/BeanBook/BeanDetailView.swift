import Foundation
import SwiftUI

struct BeanDetailView: View {
    @Namespace private var sheetMotion
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss

    let bean: Bean
    let onEdit: () -> Void
    let onMake: () -> Void
    let onOpenRecipe: (String) -> Void

    @State private var changing = false
    @State private var confirmDelete = false

    private var related: [Recipe] {
        store.data.recipes.filter { $0.beanId == bean.id }.sorted { $0.createdAt > $1.createdAt }
    }

    var body: some View {
        VStack(spacing: 0) {
            topBar
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 18) {
                    BeanArtwork(bean: bean, showStatus: false, bare: true).floatIn(0, from: -0.5, lift: 36)
                        .frame(maxWidth: .infinity).frame(height: 210)
                        .rotationEffect(.degrees(-6)).shadow(color: .black.opacity(0.12), radius: 12, y: 10)
                    titleBlock.floatIn(1)
                    flavorTags.floatIn(2)
                    Button { changing = true } label: { bestWindow }.buttonStyle(.plain).sheetAnchor(bean.id, in: sheetMotion)
                        .accessibilityHint("切换豆子状态").floatIn(3)
                    details.floatIn(4)
                    if !bean.note.isEmpty { noteBlock }
                    recentRecipes
                    deleteButton
                }
                .padding(.horizontal, 20)
                .padding(.top, 4)
                .padding(.bottom, 94)
            }
        }
        .background(PaperBackground())
        .overlay(alignment: .bottom) {
            BottomActionBar {
                HStack(spacing: 10) {
                    OutlineActionButton(title: "编辑", action: onEdit)
                    PrimaryActionButton(title: "调一杯", action: onMake)
                }
            }.floatIn(5, lift: 39)
        }
        .sheet(isPresented: $changing) { BeanPhaseSheet(bean: bean).sheetZoom(bean.id, in: sheetMotion) }
        .alert("删除这支豆子？", isPresented: $confirmDelete) {
            Button("删除", role: .destructive) {
                store.deleteBean(bean)
                dismiss()
            }
            Button("再想想", role: .cancel) {}
        } message: {
            Text("豆子会从豆仓移除；已有配方仍会保留。")
        }
        .toolbar(.hidden, for: .navigationBar)
    }

    private var topBar: some View {
        HStack {
            RoundIconButton(systemName: "chevron.left", accessibilityLabel: "返回") {
                dismiss()
            }
            Text("豆子详情").font(.display(17)).foregroundStyle(C.ink)
            Spacer()
            RoundIconButton(systemName: "pencil", accessibilityLabel: "编辑豆子", action: onEdit)
        }
        .padding(.horizontal, 20)
        .padding(.top, 8)
        .padding(.bottom, 10)
    }

    private var titleBlock: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(bean.name)
                .font(.display(29)).tracking(-0.7).minimumScaleFactor(0.75).fixedSize(horizontal: false, vertical: true)
                .foregroundStyle(C.ink)
            Text("\(originFlag(bean.origin)) \(bean.displayOrigin)   /   \(bean.roaster.isEmpty ? "未记录烘焙商" : bean.roaster)   /   第 \(bean.ageDays) 天")
            .font(.system(size: 13))
            .foregroundStyle(C.muted)
        }
    }

    private var flavorTags: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 7) {
                if bean.flavors.isEmpty {
                    TagPill(title: bean.process, dot: C.lime)
                } else {
                    ForEach(bean.flavors, id: \.self) { flavor in
                        TagPill(title: flavor, dot: C.lime)
                    }
                }
            }
        }.scrollClipDisabled()
    }

    private var bestWindow: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .lastTextBaseline) {
                Text(formatGrams(bean.remainingGrams)).font(.mono(27, weight: .semibold)).foregroundStyle(C.ink)
                Text("/ \(formatGrams(bean.totalGrams))").font(.mono(13)).foregroundStyle(C.inkSoft)
                Spacer(minLength: 4)
                StatusPill(status: bean.status)
            }.lineLimit(1).minimumScaleFactor(0.72)
            StockGauge(ratio: bean.remainingRatio)
            HStack {
                Text(bean.ageHint)
                Spacer()
                Text("切换状态  ›").foregroundStyle(C.limeDeep)
            }.font(.system(size: 12)).foregroundStyle(C.inkSoft)
            HStack {
                if bean.status == .frozen {
                    Text("\(bean.freezeStart.date.dayLabel) 冷冻 · \(bean.packSummary)")
                } else if bean.status == .active {
                    Text("\(bean.openedAt.date.dayLabel) 开袋 · \(bean.storage.label)")
                } else { Text(bean.storage.label) }
            }.font(.system(size: 12)).foregroundStyle(C.inkSoft)
        }.padding(18).frostPanel(26, color: bean.roast.paperTone)
    }

    private var details: some View {
        BrewCard {
            VStack(alignment: .leading, spacing: 14) {
                Text("豆子档案").font(.display(18)).foregroundStyle(C.ink)
                LazyVGrid(
                    columns: [GridItem(.flexible()), GridItem(.flexible())],
                    alignment: .leading,
                    spacing: 16
                ) {
                    DetailCell(label: "烘焙度", value: bean.roast.label)
                    DetailCell(label: "处理法", value: bean.process)
                    DetailCell(label: "产区", value: bean.region.isEmpty ? "未记录" : bean.region)
                    DetailCell(label: "烘焙日", value: bean.roastDate.date.dayLabel)
                    DetailCell(label: "总克重", value: formatGrams(bean.totalGrams))
                    DetailCell(label: "剩余", value: formatGrams(bean.remainingGrams))
                }
            }
            .padding(18)
        }
    }

    private var noteBlock: some View {
        HStack(alignment: .top, spacing: 12) {
            Capsule().fill(C.lime).frame(width: 3, height: 54)
            VStack(alignment: .leading, spacing: 5) {
                Overline(text: "品鉴笔记")
                Text(bean.note)
                    .font(.system(size: 14))
                    .foregroundStyle(C.inkSoft)
                    .lineSpacing(3)
            }
        }.frame(maxWidth: .infinity, alignment: .leading).padding(16).frostPanel(23, color: C.limeSoft)
    }

    private var recentRecipes: some View {
        VStack(alignment: .leading, spacing: 12) {
            SectionHeading(title: "用这支豆调过", overline: "CUPS WITH THIS BEAN")
            if related.isEmpty {
                EmptyState(
                    title: "还没有用过这支豆",
                    message: "去调一杯，它会自动记到这支豆的名下。",
                    actionTitle: "用这支豆调一杯",
                    action: onMake
                )
                .frostPanel(26)
            } else {
                ForEach(related) { recipe in
                    Button {
                        onOpenRecipe(recipe.id)
                    } label: {
                        HStack(spacing: 12) {
                            ZStack {
                                RoundedRectangle(cornerRadius: 16).fill(C.paperSoft)
                                MiniCupView(layers: recipe.layers, mixed: recipe.stirred, capacity: recipe.resolvedCapacity, glass: recipe.glass, art: recipe.latteArt)
                                    .padding(7)
                            }
                            .frame(width: 58, height: 70)
                            VStack(alignment: .leading, spacing: 4) {
                                Text(recipe.name)
                                    .font(.system(size: 14, weight: .medium))
                                    .foregroundStyle(C.ink)
                                    .lineLimit(1)
                                Text("\(recipe.dateTitle) · \(recipe.totalGrams)g · \(recipe.layers.count) 层")
                                    .font(.system(size: 10.5))
                                    .foregroundStyle(C.muted)
                            }
                            Spacer()
                            BeanRating(rating: recipe.rating, size: 13)
                        }
                        .padding(12)
                        .frostPanel(23)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private var deleteButton: some View {
        Button {
            confirmDelete = true
        } label: {
            Text("删除这支豆子")
                .font(.system(size: 11.5))
                .foregroundStyle(C.muted)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 14)
        }
        .buttonStyle(.plain)
    }
}

private struct DetailCell: View {
    let label: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(.mono(11))
                .foregroundStyle(C.muted)
            Text(value)
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(C.ink)
                .lineLimit(1)
        }
    }
}


struct BeanPhaseEdit {
    var status: BeanStatus
    var place: Storage
    var date: Date
    var pack: String
    var grams: Int { Int(pack) ?? 0 }
    var millis: Int64 { Int64(Calendar.current.startOfDay(for: date).timeIntervalSince1970 * 1000) }
    init(_ bean: Bean?) {
        status = bean?.status ?? .resting
        place = bean?.storage == .fridge ? .fridge : .room
        pack = String(bean?.bagSize ?? 18)
        if let bean, status != .resting {
            date = (bean.status == .frozen ? bean.freezeStart : bean.openedAt).date
        } else { date = Date() }
    }
    func problem(_ bean: Bean?, roast: Date) -> String? {
        let cal = Calendar.current
        if roast > Date() { return "烘焙日期不能晚于今天。" }
        if status == .frozen && !(1...999).contains(grams) { return "每袋请填写 1 至 999 克。" }
        if status != .resting {
            let earliest = max(roast, (bean?.thawedAt ?? 0).date,
                bean?.status == .frozen && status != .frozen ? (bean?.freezeStart ?? 0).date : Date.distantPast)
            if date > Date() || cal.startOfDay(for: date) < cal.startOfDay(for: earliest) {
                return "日期请选在 \(earliest.dayLabel) 至今天之间。"
            }
        }
        return nil
    }
}

struct BeanPhaseFields: View {
    @Binding var edit: BeanPhaseEdit
    let bean: Bean?
    let roast: Date
    let remaining: Double
    var body: some View {
        VStack(alignment: .leading, spacing: 13) {
            Text("豆子状态").font(.subheadline)
            Picker("豆子状态", selection: $edit.status) {
                ForEach(BeanStatus.allCases) { Text($0.label).tag($0) }
            }.pickerStyle(.segmented).onChange(of: edit.status) { _, next in
                edit.date = next == bean?.status ? BeanPhaseEdit(bean).date : Date()
            }
            if edit.status != .resting {
                DatePicker(edit.status == .active ? "开袋冲煮日" : "开始冷冻日", selection: $edit.date, in: ...Date(), displayedComponents: .date)
                    .font(.subheadline)
            }
            if edit.status == .frozen {
                HStack {
                    Text("每袋克数").font(.subheadline)
                    Spacer()
                    TextField("18", text: $edit.pack).keyboardType(.numberPad).multilineTextAlignment(.trailing)
                        .padding(10).frame(width: 85).lensWell(12)
                    Text("g").font(.caption)
                }
                var preview: Bean { var b = Bean.empty(); b.remainingGrams = max(0, remaining); b.packGrams = edit.grams; return b }
                if (1...999).contains(edit.grams) {
                    Text(preview.packSummary).font(.subheadline).foregroundStyle(C.limeDeep)
                }
                Text("冷冻期间暂停计算豆龄。每次按整袋扣库，最后不足一袋的余量单独分装。").font(.caption).foregroundStyle(C.muted)
            } else {
                Picker("保存方式", selection: $edit.place) {
                    Text("常温").tag(Storage.room); Text("冷藏").tag(Storage.fridge)
                }.pickerStyle(.segmented)
            }
            if let error = edit.problem(bean, roast: roast) { Text(error).font(.caption).foregroundStyle(C.roseDeep) }
        }.foregroundStyle(C.ink)
    }
}

struct BeanPhaseSheet: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    let bean: Bean
    @State private var edit: BeanPhaseEdit
    init(bean: Bean) { self.bean = bean; _edit = State(initialValue: BeanPhaseEdit(bean)) }
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                JournalHeader(title: bean.name, back: { dismiss() })
                Text("烘焙日 \(bean.roastDate.date.dayLabel)  ·  余 \(formatGrams(bean.remainingGrams))").font(.subheadline).foregroundStyle(C.inkSoft)
                BeanPhaseFields(edit: $edit, bean: bean, roast: bean.roastDate.date, remaining: bean.remainingGrams)
                    .padding(17).frostPanel()
                PrimaryActionButton(title: "确认状态", enabled: edit.problem(bean, roast: bean.roastDate.date) == nil) {
                    store.updateBean(bean.withStatus(edit.status, date: edit.millis, grams: edit.grams, place: edit.place))
                    dismiss()
                }
            }.padding(20)
        }.brewSheet(.height(530))
    }
}

struct BeanStatusList: View {
    @Namespace private var sheetMotion
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    @State private var selected: Bean?
    var body: some View {
        AdaptivePage {
            VStack(spacing: 14) {
                JournalHeader(title: "切换豆子状态", back: { dismiss() })
                if store.data.beans.isEmpty { Text("请先在豆仓新增豆子。").foregroundStyle(C.muted) }
                ForEach(store.recentBeans) { bean in
                    Button { selected = bean } label: {
                        HStack {
                            BeanArtwork(bean: bean, showStatus: false, bare: true).frame(width: 52, height: 62)
                            VStack(alignment: .leading, spacing: 6) {
                                Text(bean.name).font(.headline)
                                Text(bean.ageHint).font(.caption).foregroundStyle(C.inkSoft)
                            }
                            Spacer()
                            StatusPill(status: bean.status)
                        }.padding(13).frostPanel()
                    }.buttonStyle(.plain).sheetAnchor(bean.id, in: sheetMotion)
                }
            }.padding(.top, 12)
        }.sheet(item: $selected) { BeanPhaseSheet(bean: $0).sheetZoom($0.id, in: sheetMotion) }
    }
}
