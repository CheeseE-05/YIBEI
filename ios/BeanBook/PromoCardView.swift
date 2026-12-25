import Foundation
import SwiftUI

// 随杯卡在预览与导出时共用纸张、版心和文字样式。手动布局为归一化坐标。

/// 自动排版时，各元素在卡面坐标系里的真实 frame，用于编辑器显示选框 / 初始化手动布局。
struct PromoCardElementFramesKey: PreferenceKey {
    static var defaultValue: [String: CGRect] = [:]
    static func reduce(value: inout [String: CGRect], nextValue: () -> [String: CGRect]) {
        value.merge(nextValue()) { _, new in new }
    }
}

struct PromoCardView: View {
    let recipe: Recipe
    let bean: Bean?
    let config: PromoCardConfig
    var price: Int? = nil
    var photoImage: UIImage? = nil
    var beanImage: UIImage? = nil
    var illustrationImage: UIImage? = nil
    /// 相册导入 + Vision 自动抠图后的透明 PNG。
    var importedImage: UIImage? = nil
    /// 自动排版时上报元素 frame（编辑器选框用）。
    var onElementFrames: (([String: CGRect]) -> Void)? = nil

    private var isCotton: Bool { config.template == .magazine }
    private var nightPrint: Bool { config.template == .poster }
    private var printInk: Color { nightPrint ? Color(hex: "FFF4DA") : PromoCardPalette.ink }
    private var printMuted: Color { nightPrint ? Color(hex: "D8CBB6") : Color(hex: "736454") }
    private var printSoft: Color { nightPrint ? Color(hex: "EEDFC9") : PromoCardPalette.inkSoft }
    // 调色只影响油墨，浅色纸加深油墨，深色纸改用浅色反印。
    private var accent: Color {
        let rgb = UInt32(config.themeHex.trimmingCharacters(in: CharacterSet(charactersIn: "#")), radix: 16) ?? 0xA24C31
        let fraction = nightPrint ? 0.54 : 0.82
        func channel(_ shift: Int) -> Double {
            Double((rgb >> shift) & 255) / 255 * fraction + (nightPrint ? 0.46 : 0)
        }
        return Color(red: channel(16), green: channel(8), blue: channel(0))
    }
    private var isPortrait: Bool { config.ratio.isPortrait }

    // MARK: 内容（全部支持手动覆盖，nil 时按配方自动生成）

    private var categoryText: String {
        let custom = config.categoryOverride?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return custom.isEmpty ? promoDrinkCategory(for: recipe) : custom
    }
    private var roastTags: [String] {
        if let custom = config.roastTagsOverride, !custom.isEmpty { return custom }
        return promoBeanTags(bean: bean)
    }
    private var englishName: String {
        let custom = config.englishName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return custom.isEmpty ? promoDefaultEnglishName(recipe: recipe, bean: bean) : custom
    }
    private var chineseName: String { config.title }
    private var ingredientsChinese: String {
        let custom = config.ingredientsChineseOverride?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return custom.isEmpty ? promoIngredientsChinese(for: recipe) : custom
    }
    private var ingredientsEnglish: String {
        let custom = config.ingredientsEnglishOverride?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        if !custom.isEmpty { return custom }
        let beanName = bean?.name ?? recipe.beanName
        let english = promoIngredientsEnglish(for: recipe)
        if beanName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { return english }
        return "\(english) ｜ \(beanName)"
    }
    private var flavorKeywords: [String] {
        if let custom = config.keywordsOverride, !custom.isEmpty { return custom }
        return promoFlavorKeywords(recipe: recipe, bean: bean)
    }
    private var flavorReference: String {
        let custom = config.flavorReferenceOverride?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return custom.isEmpty ? flavorKeywords.joined(separator: "、") : custom
    }
    private var flavorEnglishText: String {
        let custom = config.flavorEnglishOverride?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return custom.isEmpty ? promoFlavorEnglish(recipe: recipe, bean: bean) : custom
    }
    private var hiddenElements: Set<PromoCardElement> {
        Set(config.hiddenElements ?? [])
    }
    private var manualLayouts: [String: PromoCardElementLayout] {
        config.manualLayout?.layouts(for: config.ratio) ?? [:]
    }
    private var usesManualLayout: Bool { !manualLayouts.isEmpty }

    var body: some View {
        GeometryReader { geo in
            let size = geo.size
            let u = size.width / 640
            ZStack {
                Color(hex: nightPrint ? "252321" : config.template == .minimal ? "FFFFFE" : "FEF7E8")
                Image(decorative: "cotton_stock").resizable().scaledToFill()
                    .frame(width: size.width, height: size.height).clipped()
                    .opacity(config.template == .minimal ? 0.055 : isCotton ? 0.165 : 0.13)
                if usesManualLayout {
                    manualLayoutView(size: size, u: u)
                } else {
                    autoLayoutView(size: size, u: u)
                }
            }
            .frame(width: size.width, height: size.height)
        }
        .coordinateSpace(name: "promoCard")
        .onPreferenceChange(PromoCardElementFramesKey.self) { frames in
            onElementFrames?(frames)
        }
        .clipped()
    }

    // MARK: - 自动流式排版

    private var illustrationScaleFactor: CGFloat {
        switch config.template {
        case .magazine: return 1.0
        case .poster: return 1.02
        case .minimal: return 0.78
        }
    }

    @ViewBuilder
    private func autoLayoutView(size: CGSize, u: CGFloat) -> some View {
        let scale = illustrationScaleFactor
        Group {
            if isCotton {
                cottonLayout(size: size, u: u)
            } else if isPortrait {
                portraitAutoLayout(size: size, u: u, illustrationScale: scale)
            } else {
                landscapeAutoLayout(size: size, u: u, illustrationScale: scale)
            }
        }
    }

    private var showsPrice: Bool { !hiddenElements.contains(.price) && (price ?? 0) > 0 }

    private func cottonHeading(width: CGFloat, u: CGFloat, h: CGFloat) -> some View {
        HStack(alignment: .top, spacing: 10 * u) {
            VStack(alignment: .leading, spacing: 4 * u) {
                if !hiddenElements.contains(.englishName) {
                    englishNameView(u: u, h: h)
                        .modifier(ElementFrameReporter(element: .englishName))
                }
                if !hiddenElements.contains(.chineseName) {
                    chineseNameView(u: u, h: h)
                        .modifier(ElementFrameReporter(element: .chineseName))
                }
            }
            // 标题右侧预留价格栏，使填写价格前后的折行尽量一致。
            .frame(maxWidth: width * 0.79, alignment: .leading)
            Spacer(minLength: 0)
            if showsPrice {
                priceView(u: u, h: h).fixedSize()
                    .modifier(ElementFrameReporter(element: .price))
            }
        }
    }

    private func cottonLayout(size: CGSize, u: CGFloat) -> some View {
        let h = size.height
        let margin = (isPortrait ? 42 : 36) * u
        let textWidth = size.width - 2 * margin - (isPortrait ? 0 : (254 + 20) * u)
        return VStack(alignment: .leading, spacing: 0) {
            headerRow(u: u, h: h)
            if !hiddenElements.contains(.category) || (!hiddenElements.contains(.roastTags) && !roastTags.isEmpty) {
                printInk.opacity(0.75).frame(height: 1.35 * u).padding(.top, 10 * u)
            }
            if isPortrait {
                cottonHeading(width: textWidth, u: u, h: h).padding(.top, 14 * u)
                Spacer(minLength: 10 * u)
                ingredientsElement(u: u, h: h)
                Spacer(minLength: 4 * u)
                illustrationElement(side: h * 0.405)
                    .frame(maxWidth: .infinity)
                keywordsElement(u: u, h: h).frame(maxWidth: .infinity)
                Spacer(minLength: 12 * u)
                flavorElement(u: u, h: h)
            } else {
                HStack(spacing: 20 * u) {
                    VStack(alignment: .leading, spacing: 0) {
                        cottonHeading(width: textWidth, u: u, h: h).padding(.top, 15 * u)
                        Spacer(minLength: 8 * u)
                        ingredientsElement(u: u, h: h)
                        Spacer(minLength: 8 * u)
                        flavorElement(u: u, h: h)
                    }.frame(maxWidth: .infinity, alignment: .leading)
                    VStack(spacing: 0) {
                        illustrationElement(side: min(250 * u, h * 0.64))
                        keywordsElement(u: u, h: h)
                    }.frame(width: 254 * u)
                }
            }
        }
        .padding(.horizontal, margin).padding(.vertical, (isPortrait ? 37 : 25) * u)
        .frame(width: size.width, height: h)
    }

    private func portraitAutoLayout(size: CGSize, u: CGFloat, illustrationScale: CGFloat) -> some View {
        let h = size.height
        let side = h * 0.355 * illustrationScale
        return VStack(spacing: 0) {
            headerRow(u: u, h: h)
            Spacer(minLength: 10 * u)
            if nightPrint {
                illustrationElement(side: side)
                Spacer(minLength: 12 * u)
            }
            namesBlock(u: u, h: h)
            if !nightPrint {
                Spacer(minLength: 12 * u)
                illustrationElement(side: side)
            }
            Spacer(minLength: 10 * u)
            keywordsElement(u: u, h: h)
            Spacer(minLength: 14 * u)
            ingredientsElement(u: u, h: h)
            Spacer(minLength: 16 * u)
            flavorElement(u: u, h: h)
        }
        .padding(.horizontal, 42 * u)
        .padding(.vertical, 37 * u)
        .frame(width: size.width, height: h)
    }

    private func landscapeAutoLayout(size: CGSize, u: CGFloat, illustrationScale: CGFloat) -> some View {
        let h = size.height
        let side = min(254 * u, h * 0.65) * illustrationScale
        return VStack(spacing: 0) {
            headerRow(u: u, h: h)
            HStack(spacing: 20 * u) {
                VStack(alignment: .leading, spacing: 0) {
                    Spacer(minLength: 8 * u)
                    namesBlock(u: u, h: h)
                    Spacer(minLength: 7 * u)
                    ingredientsElement(u: u, h: h)
                    Spacer(minLength: 7 * u)
                    flavorElement(u: u, h: h)
                }.frame(maxWidth: .infinity, alignment: .leading)
                VStack(spacing: 10 * u) {
                    illustrationElement(side: side)
                    keywordsElement(u: u, h: h)
                }.frame(width: 260 * u)
            }
        }
        .padding(.horizontal, 36 * u).padding(.vertical, 25 * u)
        .frame(width: size.width, height: h)
    }

    // MARK: - 手动布局（拖拽后）

    private func manualLayoutView(size: CGSize, u: CGFloat) -> some View {
        ZStack(alignment: .topLeading) {
            if isCotton {
                let edge = [PromoCardElement.category, .roastTags].compactMap { element -> Double? in
                    guard !hiddenElements.contains(element), let box = manualLayouts[element.rawValue] else { return nil }
                    return box.centerY + (box.height ?? 0) * box.scale / 2
                }.max() ?? 0
                if edge > 0, edge < 0.19 {
                    printInk.opacity(0.75).frame(width: size.width - (isPortrait ? 84 : 72) * u, height: 1.35 * u)
                        .position(x: size.width / 2, y: edge * size.height + 10.675 * u)
                }
            }
            ForEach(PromoCardElement.allCases.filter { !hiddenElements.contains($0) }) { element in
                if let layout = manualLayouts[element.rawValue] {
                    manualElement(element, size: size, u: u, layout: layout)
                }
            }
        }
    }

    @ViewBuilder
    private func manualElement(
        _ element: PromoCardElement,
        size: CGSize,
        u: CGFloat,
        layout: PromoCardElementLayout
    ) -> some View {
        let h = size.height
        let width: CGFloat? = layout.width.map { CGFloat($0) * size.width }
        let height: CGFloat? = layout.height.map { CGFloat($0) * size.height }
        let fallbackWidth = size.width * 0.6
        let alignment = textAlignment(layout.alignment ?? (element == .roastTags || element == .price ? "right" : element == .keywords || (!isCotton && isPortrait && element != .category) ? "center" : "left"))
        Group {
            switch element {
            case .category:
                categoryView(u: u, h: h, alignment: alignment)
            case .roastTags:
                roastTagsView(u: u, h: h, alignment: alignment)
            case .price:
                priceView(u: u, h: h)
            case .englishName:
                englishNameView(u: u, h: h, alignment: alignment)
            case .chineseName:
                chineseNameView(u: u, h: h, alignment: alignment)
            case .ingredients:
                ingredientsView(u: u, h: h, alignment: alignment)
            case .flavorReference:
                flavorView(u: u, h: h, alignment: alignment)
            case .keywords:
                keywordsView(u: u, h: h)
            case .illustration:
                printArtwork(size: CGSize(width: width ?? fallbackWidth, height: height ?? fallbackWidth))
            }
        }
        .frame(width: width ?? fallbackWidth, alignment: frameAlignment(alignment))
        .scaleEffect(layout.scale)
        .position(x: layout.centerX * size.width, y: layout.centerY * size.height)
    }

    // MARK: - 顶部信息（元素版）

    private func headerRow(u: CGFloat, h: CGFloat) -> some View {
        HStack(alignment: .top, spacing: 12 * u) {
            if !hiddenElements.contains(.category) {
                categoryView(u: u, h: h)
                    .modifier(ElementFrameReporter(element: .category))
            }
            Spacer(minLength: 0)
            VStack(alignment: .trailing, spacing: 3 * u) {
                if !hiddenElements.contains(.roastTags) {
                    roastTagsView(u: u, h: h)
                        .modifier(ElementFrameReporter(element: .roastTags))
                }
                if !isCotton && showsPrice {
                    priceView(u: u, h: h)
                        .modifier(ElementFrameReporter(element: .price))
                }
            }
        }
    }

    private func categoryView(u: CGFloat, h: CGFloat, alignment: TextAlignment = .leading) -> some View {
        let baseSize = fontSize(.category, u: u)
        return VStack(alignment: alignment == .center ? .center : (alignment == .trailing ? .trailing : .leading), spacing: 2 * u) {
            Text(categoryText)
                .font(.system(size: baseSize, weight: .medium))
                .tracking(1.4 * u)
                .foregroundStyle(printSoft)
            if let origin = promoOriginLine(bean: bean) {
                Text(origin)
                    .font(.system(size: baseSize * 0.862))
                    .tracking(0.4 * u)
                    .foregroundStyle(printMuted)
            }
        }
        .multilineTextAlignment(alignment)
    }

    private func roastTagsView(u: CGFloat, h: CGFloat, alignment: TextAlignment = .trailing) -> some View {
        let baseSize = fontSize(.roastTags, u: u)
        return VStack(alignment: alignment == .center ? .center : (alignment == .leading ? .leading : .trailing), spacing: 2 * u) {
            ForEach(roastTags, id: \.self) { tag in
                Text(tag)
                    .font(.system(size: baseSize, weight: .regular))
                    .tracking(0.4 * u)
                    .foregroundStyle(printMuted)
                    .lineLimit(1)
            }
        }
        .multilineTextAlignment(alignment)
    }

    private func priceView(u: CGFloat, h: CGFloat) -> some View {
        HStack(alignment: .bottom, spacing: 3 * u) {
            Text("¥\(price ?? 0)")
                .font(.system(size: fontSize(.price, u: u), weight: isCotton ? .bold : .medium, design: isCotton ? .default : .serif))
                .foregroundStyle(printInk)

        }
    }

    // MARK: - 名称 / 配料 / 风味 / 关键词（元素版）

    private func namesBlock(u: CGFloat, h: CGFloat) -> some View {
        VStack(alignment: isPortrait ? .center : .leading, spacing: 5 * u) {
            if !hiddenElements.contains(.chineseName) {
                chineseNameView(u: u, h: h, alignment: isPortrait ? .center : .leading)
                    .modifier(ElementFrameReporter(element: .chineseName))
            }
            if !hiddenElements.contains(.englishName) {
                englishNameView(u: u, h: h, alignment: isPortrait ? .center : .leading)
                    .modifier(ElementFrameReporter(element: .englishName))
            }
        }
    }

    private func englishNameView(u: CGFloat, h: CGFloat, alignment: TextAlignment = .leading) -> some View {
        Text(englishName)
            .font(isCotton ? .system(size: fontSize(.englishName, u: u), weight: .bold)
                           : .custom("Baskerville-Italic", fixedSize: fontSize(.englishName, u: u)))
            .foregroundStyle(isCotton ? printInk : accent)
            .lineLimit(2)
            .minimumScaleFactor(0.62)
            .tracking(-0.25 * u)
            .lineSpacing(-1 * u)
            .multilineTextAlignment(alignment)
    }

    private func chineseNameView(u: CGFloat, h: CGFloat, alignment: TextAlignment = .leading) -> some View {
        Text(chineseName)
            .font(.system(size: fontSize(.chineseName, u: u), weight: isCotton ? .medium : .semibold, design: isCotton ? .default : .serif))
            .tracking((isCotton ? 0.8 : 3.0) * u)
            .foregroundStyle(printInk)
            .lineLimit(2)
            .minimumScaleFactor(0.75)
            .multilineTextAlignment(alignment)
    }

    @ViewBuilder
    private func ingredientsElement(u: CGFloat, h: CGFloat) -> some View {
        if !hiddenElements.contains(.ingredients) {
            ingredientsView(u: u, h: h, alignment: !isCotton && isPortrait ? .center : .leading)
                .modifier(ElementFrameReporter(element: .ingredients))
        }
    }

    private func ingredientsView(u: CGFloat, h: CGFloat, alignment: TextAlignment = .leading) -> some View {
        let baseSize = fontSize(.ingredients, u: u)
        return VStack(alignment: alignment == .center ? .center : (alignment == .trailing ? .trailing : .leading), spacing: 2.5 * u) {
            Text(ingredientsChinese)
                .font(.system(size: baseSize, weight: .medium))
                .foregroundStyle(printSoft)
                .lineLimit(2)
            Text(ingredientsEnglish)
                .font(.system(size: baseSize * 0.912))
                .foregroundStyle(printMuted)
                .lineLimit(2)
        }
        .multilineTextAlignment(alignment)
    }

    @ViewBuilder
    private func flavorElement(u: CGFloat, h: CGFloat) -> some View {
        if !hiddenElements.contains(.flavorReference) {
            flavorView(u: u, h: h, alignment: !isCotton && isPortrait ? .center : .leading)
                .modifier(ElementFrameReporter(element: .flavorReference))
        }
    }

    private func flavorView(u: CGFloat, h: CGFloat, alignment: TextAlignment = .leading) -> some View {
        let baseSize = fontSize(.flavorReference, u: u)
        return VStack(alignment: alignment == .center ? .center : (alignment == .trailing ? .trailing : .leading), spacing: 3 * u) {
            Text("风味   /   TASTING NOTES")
                .font(.system(size: baseSize, weight: .medium))
                .tracking(1.0 * u)
                .foregroundStyle(accent)
            Text(flavorReference)
                .font(.system(size: baseSize * 1.07))
                .foregroundStyle(printSoft)
                .lineLimit(2)
            if !flavorEnglishText.isEmpty {
                Text(flavorEnglishText)
                    .font(.system(size: baseSize * 0.957))
                    .foregroundStyle(printMuted)
                    .lineLimit(2)
            }
        }
        .multilineTextAlignment(alignment)
    }

    @ViewBuilder
    private func keywordsElement(u: CGFloat, h: CGFloat) -> some View {
        if !hiddenElements.contains(.keywords) {
            keywordsView(u: u, h: h)
                .modifier(ElementFrameReporter(element: .keywords))
        }
    }

    private func keywordsView(u: CGFloat, h: CGFloat) -> some View {
        Text(flavorKeywords.prefix(3).joined(separator: "　"))
            .font(.system(size: fontSize(.keywords, u: u), weight: .medium))
            .tracking(2.6 * u)
            .foregroundStyle(accent)
            .lineLimit(1)
            .minimumScaleFactor(0.7)
    }

    @ViewBuilder
    private func illustrationElement(side: CGFloat) -> some View {
        if !hiddenElements.contains(.illustration) {
            printArtwork(size: CGSize(width: side, height: side))
                .modifier(ElementFrameReporter(element: .illustration))
        }
    }

    private func printArtwork(size: CGSize) -> some View {
        let side = min(size.width, size.height)
        return cover(size: CGSize(width: side, height: side))
            .frame(width: size.width, height: size.height)
    }

    /// 元素实际字号：自定义（8–72 设计点）优先，否则沿用原有比例；u = 卡宽/640。
    private func fontSize(_ element: PromoCardElement, u: CGFloat) -> CGFloat {
        promoFontSize(for: element, config: config) * u
    }

    private func textAlignment(_ value: String?) -> TextAlignment {
        switch value {
        case "center": return .center
        case "right": return .trailing
        default: return .leading
        }
    }

    private func frameAlignment(_ value: TextAlignment) -> Alignment {
        switch value {
        case .center: return .center
        case .trailing: return .trailing
        default: return .leading
        }
    }

    // MARK: - 主视觉：AI 插画 / 相册导入 / 配方杯图 / 豆子插画 / 相册图

    // 非咖啡配方继续使用真实分层杯图。
    private var cottonCup: String? {
        let ids = Set(recipe.layers.map(\.ingredientId))
        guard !ids.isDisjoint(with: ["coldbrew", "espresso"]) else { return nil }
        let milky = !ids.isDisjoint(with: ["milk", "oat", "coconut", "soy", "foam", "cream"])
        if recipe.glass == .latte { return milky ? "ink_latte" : "ink_ceramic" }
        return "ink_" + recipe.glass.rawValue + (milky ? "_milk" : "")
    }

    @ViewBuilder
    private func cover(size: CGSize) -> some View {
        switch config.cover {
        case .cup:
            if isCotton, recipe.latteArt == nil, let artwork = cottonCup {
                Image(decorative: artwork).resizable().scaledToFit()
                    .frame(width: size.width, height: size.height)
            } else {
                MiniCupView(layers: recipe.layers, mixed: recipe.stirred, capacity: recipe.resolvedCapacity, glass: recipe.glass, art: recipe.latteArt)
                    .frame(width: size.width, height: size.height)
            }
        case .bean:
            if let beanImage {
                Image(uiImage: beanImage)
                    .resizable()
                    .scaledToFit()
                    .frame(width: size.width, height: size.height)
            } else if let bean {
                PromoBeanCover(bean: bean)
                    .frame(width: size.width, height: size.height)
            } else {
                MiniCupView(layers: recipe.layers, mixed: recipe.stirred, capacity: recipe.resolvedCapacity, glass: recipe.glass, art: recipe.latteArt)
                    .frame(width: size.width, height: size.height)
            }
        case .photo:
            if let photoImage {
                Image(uiImage: photoImage)
                    .resizable()
                    .scaledToFit()
                    .frame(width: size.width, height: size.height)
            } else {
                MiniCupView(layers: recipe.layers, mixed: recipe.stirred, capacity: recipe.resolvedCapacity, glass: recipe.glass, art: recipe.latteArt)
                    .frame(width: size.width, height: size.height)
            }
        case .illustration:
            if let illustrationImage {
                cutoutImage(Image(uiImage: illustrationImage), size: size)
            } else {
                illustrationPlaceholder(size: size)
            }
        case .imported:
            if let importedImage {
                cutoutImage(Image(uiImage: importedImage), size: size)
            } else {
                importedPlaceholder(size: size)
            }
        }
    }

    @ViewBuilder
    private func cutoutImage(_ image: Image, size: CGSize) -> some View {
        let base = image
            .resizable()
            .scaledToFit()
            .frame(width: size.width, height: size.height)
        if config.illustrationShadow == true {
            base.shadow(
                color: printInk.opacity(0.16),
                radius: size.width * 0.025,
                x: 0,
                y: size.width * 0.018
            )
        } else {
            base
        }
    }

    private func illustrationPlaceholder(size: CGSize) -> some View {
        VStack(spacing: size.width * 0.03) {
            Image(systemName: "sparkles")
                .font(.system(size: size.width * 0.09, weight: .light))
                .foregroundStyle(accent.opacity(0.7))
            Text("AI 插画待生成")
                .font(.system(size: size.width * 0.038, weight: .medium))
                .foregroundStyle(printMuted)
            Text("在卡片编辑器点「AI 插画」")
                .font(.system(size: size.width * 0.03))
                .foregroundStyle(printMuted.opacity(0.8))
        }
        .frame(width: size.width, height: size.height)
    }

    private func importedPlaceholder(size: CGSize) -> some View {
        VStack(spacing: size.width * 0.03) {
            Image(systemName: "photo.badge.arrow.down")
                .font(.system(size: size.width * 0.085, weight: .light))
                .foregroundStyle(printMuted)
            Text("导入图片可自动抠图")
                .font(.system(size: size.width * 0.036, weight: .medium))
                .foregroundStyle(printMuted)
            Text("透明背景直接叠在纸上")
                .font(.system(size: size.width * 0.028))
                .foregroundStyle(printMuted.opacity(0.8))
        }
        .frame(width: size.width, height: size.height)
    }
}

/// 给自动排版里的元素上报真实 frame（不参与布局，只用于编辑器选框与手动布局初始化）。
private struct ElementFrameReporter: ViewModifier {
    let element: PromoCardElement

    func body(content: Content) -> some View {
        content.background {
            GeometryReader { proxy in
                Color.clear.preference(
                    key: PromoCardElementFramesKey.self,
                    value: [element.rawValue: proxy.frame(in: .named("promoCard"))]
                )
            }
        }
    }
}

// MARK: - 卡片里用的豆子插画（固定奶油色系，不依赖 AppStore）

struct PromoBeanCover: View {
    let bean: Bean

    private var tone: Color { Color(hex: bean.roast.toneHex) }
    private var bg: Color { Color(hex: bean.status.bgHex) }

    var body: some View {
        GeometryReader { geo in
            let w = geo.size.width
            let h = geo.size.height
            ZStack {
                bg

                Ellipse()
                    .fill(tone)
                    .frame(width: w * 0.44, height: h * 0.58)
                    .rotationEffect(.degrees(-24))
                    .shadow(color: PromoCardPalette.ink.opacity(0.22), radius: max(w, h) * 0.02, x: w * 0.01, y: h * 0.02)
                Path { path in
                    path.move(to: CGPoint(x: w * 0.46, y: h * 0.30))
                    path.addCurve(
                        to: CGPoint(x: w * 0.52, y: h * 0.72),
                        control1: CGPoint(x: w * 0.62, y: h * 0.42),
                        control2: CGPoint(x: w * 0.36, y: h * 0.58)
                    )
                }
                .stroke(PromoCardPalette.ink.opacity(0.45), style: StrokeStyle(lineWidth: max(w, h) * 0.006, lineCap: .round))
                Circle()
                    .fill(Color.white.opacity(0.55))
                    .frame(width: max(w, h) * 0.016)
                    .offset(x: -w * 0.06, y: -h * 0.12)
            }
        }
        .clipped()
    }
}
