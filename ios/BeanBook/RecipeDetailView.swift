import Foundation
import SwiftUI

struct RecipeDetailView: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss

    let initialRecipe: Recipe
    let presenting: Bool
    let endPresentation: () -> Void
    let onRepeat: () -> Void
    let onOpenBean: (String) -> Void
    let onPromoCard: () -> Void
    let onEdit: () -> Void
    let onDelete: () -> Void

    @State private var showShare = false
    @State private var shareURL: URL?
    @State private var confirmDelete = false
    @State private var errorMessage: String?
    @State private var cupFrame: CGRect = .zero

    /// 实时从 Store 取最新的一杯：编辑保存后详情页无需重新进入就能看到更新。
    private var recipe: Recipe { store.recipe(initialRecipe.id) ?? initialRecipe }

    private var isMenu: Bool { store.data.menu.contains { $0.id == initialRecipe.id } }
    private var bean: Bean? { store.bean(recipe.beanId) }
    var body: some View {
        VStack(spacing: 0) {
            topBar
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 17) {
                    cupCard
                    promoCardEntry.floatIn(3)
                    VStack(alignment: .leading, spacing: 14) {
                        HStack {
                            Text("配方层次").font(.display(18)).foregroundStyle(C.ink)
                            Spacer()
                            Text("\(recipe.totalGrams) g").font(.mono(16, weight: .bold)).foregroundStyle(C.ink)
                        }
                        RatioRibbon(layers: recipe.layers)
                        ForEach(Array(recipe.layers.indices), id: \.self) { index in layerRow(index) }
                    }.padding(18).frostPanel(26).floatIn(4)
                    if !recipe.notes.isEmpty { notesCard }
                    if let bean { beanCard(bean) }
                    Button {
                        confirmDelete = true
                    } label: {
                        Text("删除这杯配方")
                            .font(.system(size: 11.5))
                            .foregroundStyle(C.muted)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 13)
                    }
                    .buttonStyle(.plain)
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
                    OutlineActionButton(title: "分享文件", action: shareRecipeFile)
                    OutlineActionButton(title: "编辑", action: onEdit)
                    PrimaryActionButton(title: isMenu ? "制作这杯" : "再调一杯", action: onRepeat)
                }
            }.floatIn(5, lift: 39)
        }
        .coordinateSpace(name: "recipe-stage")
        .allowsHitTesting(!presenting)
        .accessibilityHidden(presenting)
        .overlay {
            if presenting {
                GeometryReader { geo in
                    let initial = CGRect(x: 20, y: 98, width: max(0, geo.size.width - 40), height: 222)
                    BrewArrival(cup: initialRecipe, target: cupFrame.isEmpty ? initial : cupFrame, finish: endPresentation)
                }
                .onDisappear(perform: endPresentation)
            }
        }
        .sheet(isPresented: $showShare) {
            if let shareURL {
                ShareSheet(items: [shareURL])
            }
        }
        .alert("删除这一杯？", isPresented: $confirmDelete) {
            Button("删除", role: .destructive) { onDelete() }
            Button("再想想", role: .cancel) {}
        } message: {
            Text(isMenu ? "只移除菜单配方，历史记录与库存不变。" : "删除这次记录，不影响菜单，已扣库存不退回。")
        }
        .alert("无法分享", isPresented: Binding(
            get: { errorMessage != nil },
            set: { if !$0 { errorMessage = nil } }
        )) {
            Button("好", role: .cancel) {}
        } message: {
            Text(errorMessage ?? "")
        }
        .toolbar(.hidden, for: .navigationBar)
    }

    private var topBar: some View {
        HStack {
            RoundIconButton(systemName: "chevron.left", accessibilityLabel: "返回") {
                dismiss()
            }
            Text(isMenu ? "菜单配方" : "配方详情").font(.display(17)).foregroundStyle(C.ink)
            Spacer()
            RoundIconButton(
                systemName: "pencil",
                accessibilityLabel: "编辑配方",
                background: C.lime,
                foreground: C.onAccent
            ) {
                onEdit()
            }
            RoundIconButton(systemName: "square.and.arrow.up", accessibilityLabel: "分享配方文件") {
                shareRecipeFile()
            }
            Menu {
                Button("随杯卡") { onPromoCard() }
                Button("编辑配方") { onEdit() }
                Button("删除这一杯", role: .destructive) { confirmDelete = true }
            } label: {
                Image(systemName: "ellipsis")
                    .font(.system(size: 16, weight: .medium))
                    .foregroundStyle(C.ink)
                    .frame(width: 44, height: 44)
                    .liquidGlassSurface(in: Circle(), interactive: true)
            }
        }
        .padding(.horizontal, 20)
        .padding(.top, 8)
        .padding(.bottom, 10)
    }

    private var cupCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Text(isMenu ? "每杯配方" : "\(recipe.createdAt.date.dayLabel)  ·  \(recipe.dateTitle)").font(.mono(12)).foregroundStyle(C.muted)
                Spacer()
                BeanRating(rating: recipe.rating, size: 14)
                Text(ratingLabel).font(.system(size: 12)).foregroundStyle(C.inkSoft)
            }
            CupCanvasView(layers: recipe.layers, mixed: recipe.stirred, capacity: recipe.resolvedCapacity, glass: recipe.glass, art: recipe.latteArt)
                .frame(maxWidth: .infinity).frame(height: 222)
                .shadow(color: .black.opacity(0.13), radius: 12, x: 5, y: 9)
                .opacity(presenting ? 0 : 1)
                .onGeometryChange(for: CGRect.self) { $0.frame(in: .named("recipe-stage")) } action: { frame in
                    if presenting && !frame.isEmpty { cupFrame = frame }
                }
            HStack(alignment: .center) {
                titleBlock
                Spacer(minLength: 8)
                Text("\(recipe.totalGrams) g").font(.mono(23, weight: .semibold)).foregroundStyle(C.ink)
                    .lineLimit(1).minimumScaleFactor(0.7).layoutPriority(1)
            }
            VStack(spacing: 13) {
                HStack(spacing: 4) {
                    metric("杯容量", "\(recipe.resolvedCapacity)g")
                    metric("用豆", "\(recipe.beanGrams)g")
                    metric("层数", "\(recipe.layers.count) 层")
                    metric("评分", String(format: "%.1f", Double(recipe.rating)))
                }
                ProgressBar(value: Double(recipe.totalGrams) / Double(max(1, recipe.resolvedCapacity)), tint: C.limeDeep, height: 4)
            }.padding(17).frostPanel(25, color: C.sky).floatIn(2)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 7) {
                    TagPill(title: recipe.mouthfeel, background: C.card, dot: C.butterDeep)
                    TagPill(title: recipe.sweetness, background: C.card, dot: C.roseDeep)
                    if recipe.stirred { TagPill(title: "已搅拌", background: C.card, dot: C.limeDeep) }
                }
            }.scrollClipDisabled()
        }
    }

    private func metric(_ name: String, _ value: String) -> some View {
        VStack(spacing: 5) {
            Text(value).font(.mono(17, weight: .semibold)).foregroundStyle(C.ink)
                .lineLimit(1).minimumScaleFactor(0.68)
            Text(name).font(.system(size: 11)).foregroundStyle(C.inkSoft)
        }.frame(maxWidth: .infinity)
    }

    private var titleBlock: some View {
        VStack(alignment: .leading, spacing: 6) {
            if let price = recipe.price { Text("¥\(price)").font(.mono(13)).foregroundStyle(C.forest) }
            Text(recipe.name)
                .font(.display(29)).tracking(-0.7).fixedSize(horizontal: false, vertical: true)
                .foregroundStyle(C.ink)
            VStack(alignment: .leading, spacing: 6) {
                if let bean {
                    Button {
                        onOpenBean(bean.id)
                    } label: {
                        HStack(spacing: 3) {
                            Text(bean.name)
                            Image(systemName: "chevron.right").font(.system(size: 8, weight: .semibold))
                        }
                        .font(.system(size: 12.5))
                        .foregroundStyle(C.muted)
                    }
                    .buttonStyle(.plain)
                } else {
                    Text(recipe.beanName.isEmpty ? "未记豆子" : recipe.beanName)
                        .font(.system(size: 12.5))
                        .foregroundStyle(C.muted)
                }
            }
        }
    }

    private var promoCardEntry: some View {
        Button(action: onPromoCard) {
            HStack(spacing: 12) {
                Image("tasting_pass").resizable().scaledToFit().frame(width: 55, height: 55)
                VStack(alignment: .leading, spacing: 4) {
                    Text("制作随杯卡").font(.system(size: 16, weight: .semibold)).foregroundStyle(C.ink)
                    Text("AI 文案、插画与打印").font(.system(size: 12)).foregroundStyle(C.inkSoft)
                }
                Spacer()
                if recipe.promoCard != nil { TagPill(title: "已保存", dot: C.lime) }
                Image(systemName: "arrow.up.right").font(.system(size: 14, weight: .semibold)).foregroundStyle(C.ink)
                    .frame(width: 34, height: 34).liquidGlassSurface(in: Circle())
            }.padding(.vertical, 11).padding(.horizontal, 15).frostPanel(26, color: C.limeSoft)
        }.buttonStyle(.plain)
    }

    private func layerRow(_ index: Int) -> some View {
        let layer = recipe.layers[index]
        let percent = layer.grams * 100 / max(1, recipe.totalGrams)
        return HStack(spacing: 10) {
            Text(String(format: "%02d", index + 1)).font(.mono(11)).foregroundStyle(C.muted)
            Circle().fill(Color(hex: layer.colorHex).gradient).frame(width: 12, height: 12)
                .overlay(Circle().stroke(C.ink.opacity(0.12), lineWidth: 1))
            Text(layer.name).font(.system(size: 14, weight: .medium)).foregroundStyle(C.ink)
            Spacer()
            Text("\(layer.grams)g").font(.mono(15, weight: .semibold)).foregroundStyle(C.ink)
            Text("\(percent)%").font(.mono(12)).foregroundStyle(C.muted).frame(width: 42, alignment: .trailing)
        }
    }

    private var notesCard: some View {
        VStack(alignment: .leading, spacing: 7) {
            Overline(text: "品鉴笔记", color: C.forest)
            Text(recipe.notes)
                .font(.system(size: 14))
                .foregroundStyle(C.inkSoft)
                .lineSpacing(3)
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .frostPanel(23, color: C.limeSoft)
    }

    private func beanCard(_ bean: Bean) -> some View {
        Button {
            onOpenBean(bean.id)
        } label: {
            HStack(spacing: 12) {
                BeanArtwork(bean: bean, showStatus: false, bare: true).frame(width: 50, height: 56)
                VStack(alignment: .leading, spacing: 3) {
                    Text(bean.name)
                        .font(.system(size: 14, weight: .medium))
                        .foregroundStyle(C.ink)
                        .lineLimit(1)
                    Text("\(bean.origin) · \(bean.roast.label) · \(bean.process)")
                        .font(.system(size: 10.5))
                        .foregroundStyle(C.muted)
                }
                Spacer()
                Text(formatGrams(bean.remainingGrams))
                    .font(.system(size: 11.5, weight: .medium))
                    .foregroundStyle(C.forest)
                Image(systemName: "chevron.right")
                    .font(.system(size: 9, weight: .semibold))
                    .foregroundStyle(C.mutedLight)
            }
            .padding(14)
            .frostPanel(23)
        }
        .buttonStyle(.plain)
    }

    private var ratingLabel: String {
        switch recipe.rating {
        case 5: return "惊艳"
        case 4: return "很好喝"
        case 3: return "还不错"
        case 2: return "一般"
        default: return "再试试"
        }
    }

    private func shareRecipeFile() {
        if let url = store.makeRecipeShareFile(recipe) {
            shareURL = url
            showShare = true
        } else {
            errorMessage = "生成离线配方文件失败，请稍后再试。"
        }
    }
}

struct RatioRibbon: View {
    let layers: [RecipeLayer]
    var body: some View {
        Canvas { context, size in
            let sum = CGFloat(max(1, layers.reduce(0) { $0 + $1.grams }))
            var x = CGFloat.zero
            for layer in layers {
                let width = CGFloat(layer.grams) / sum * size.width
                let rect = CGRect(x: x, y: 0, width: max(0, width - 1), height: size.height)
                context.fill(Path(roundedRect: rect, cornerRadius: 3), with: .color(Color(hex: layer.colorHex)))
                x += width
            }
        }.frame(height: 12).background(C.ink.opacity(0.08)).clipShape(Capsule())
        .overlay(Capsule().strokeBorder(C.ink.opacity(0.08), lineWidth: 1))
    }
}
