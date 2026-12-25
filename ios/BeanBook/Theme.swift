import Foundation
import SwiftUI
import UIKit

extension Color {
    init(hex: String) {
        let clean = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: clean).scanHexInt64(&value)
        let r, g, b, a: Double
        switch clean.count {
        case 8:
            r = Double((value >> 24) & 0xFF) / 255
            g = Double((value >> 16) & 0xFF) / 255
            b = Double((value >> 8) & 0xFF) / 255
            a = Double(value & 0xFF) / 255
        default:
            r = Double((value >> 16) & 0xFF) / 255
            g = Double((value >> 8) & 0xFF) / 255
            b = Double(value & 0xFF) / 255
            a = 1
        }
        self.init(.sRGB, red: r, green: g, blue: b, opacity: a)
    }

    static func blend(_ colors: [(Color, Double)]) -> Color {
        var r: CGFloat = 0
        var g: CGFloat = 0
        var b: CGFloat = 0
        var total: Double = 0
        for (color, weight) in colors {
            // 注意：色板是动态颜色（浅色/暗色两套），必须先按当前 trait 解析，否则 getRed 会失败。
            let ui = UIColor(color).resolvedColor(with: UITraitCollection.current)
            var rr: CGFloat = 0
            var gg: CGFloat = 0
            var bb: CGFloat = 0
            var aa: CGFloat = 0
            if ui.getRed(&rr, green: &gg, blue: &bb, alpha: &aa) {
                r += rr * weight
                g += gg * weight
                b += bb * weight
                total += weight
            }
        }
        guard total > 0 else { return C.line }
        return Color(.sRGB, red: r / total, green: g / total, blue: b / total, opacity: 1)
    }
}

/// 应用外观偏好（跟随系统 / 浅色 / 深色），持久化在 UserDefaults 的 `appearanceMode` 键。
enum AppAppearance: String, CaseIterable, Identifiable {
    case system, light, dark

    var id: String { rawValue }

    var label: String {
        switch self {
        case .system: return "跟随系统"
        case .light: return "浅色"
        case .dark: return "深色"
        }
    }

    var symbol: String {
        switch self {
        case .system: return "circle.lefthalf.filled"
        case .light: return "sun.max"
        case .dark: return "moon"
        }
    }

    /// 传给 `.preferredColorScheme`；nil 表示跟随系统。
    var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }

    static let storageKey = "appearanceMode"

    static var current: AppAppearance {
        AppAppearance(rawValue: UserDefaults.standard.string(forKey: storageKey) ?? "") ?? .system
    }
}

/// 品牌色板：全部是动态颜色（浅色 / 暗色两套），因此现有页面无需逐个改颜色即可适配黑暗模式。
/// `contrast` / `onContrast` 是「深色对比卡片」的语义色：浅色模式下就是原来的墨色卡片，
/// 暗色模式下卡片保持深色（比背景略亮一档）以维持原有「黑卡 + 白字」的设计语言。
enum C {
    /// 动态颜色：浅色模式用 lightHex，暗色模式用 darkHex。
    static func adaptive(_ lightHex: String, _ darkHex: String) -> Color {
        Color(uiColor: UIColor { trait in
            let hex = trait.userInterfaceStyle == .dark ? darkHex : lightHex
            return UIColor(Color(hex: hex))
        })
    }

    // 背景与表面
    static let paper = adaptive("F7F6F2", "151515")
    static let paperSoft = adaptive("EDEBE6", "242321")
    static let card = adaptive("FFFFFF", "302E2B")
    static let pure = Color.white

    // 文字
    static let ink = adaptive("24211E", "F6F6F8")
    static let inkSoft = adaptive("524C46", "D8D9E1")
    static let muted = adaptive("736D66", "B0B1BE")
    static let mutedLight = adaptive("89837A", "9596A2")

    // 分隔线
    static let line = adaptive("DDDAD5", "41434C")
    static let lineSoft = adaptive("EAE6DF", "353640")

    // 深色对比卡片（黑卡 + 白字）语义色
    static let contrast = adaptive("22232A", "292A33")
    static let contrastSoft = adaptive("373943", "353744")
    static let onContrast = Color(hex: "F9F9FC")
    /// 品牌亮色按钮上的文字色：浅/暗两种模式下都保持深墨色，保证对比度。
    static let onAccent = Color(hex: "24211E")

    // 品牌与点缀
    static let lime = Color(hex: "FF904E")
    static let limeDeep = adaptive("B04412", "FFA673")
    static let limeSoft = adaptive("FFE3CD", "54331E")
    static let butter = adaptive("FFF2BE", "453822")
    static let butterDeep = adaptive("C99534", "EBCB78")
    static let rose = adaptive("FCDCE0", "482D38")
    static let roseDeep = adaptive("B35269", "EC9DA9")
    static let sky = adaptive("DBEEE6", "253934")
    static let skyDeep = adaptive("367D83", "91D8D4")
    static let peach = adaptive("FBE4D3", "423229")
    static let forest = adaptive("873616", "FFD5B0")
    static let brown = adaptive("824930", "E7AF85")
    static let dark = adaptive("24211E", "101114")
}

extension Font {
    static func display(_ size: CGFloat) -> Font { .system(size: size, weight: .bold) }
    static func mono(_ size: CGFloat, weight: Font.Weight = .medium) -> Font {
        .system(size: size, weight: weight, design: .rounded).monospacedDigit()
    }
}

struct PaperBackground: View {
    @Environment(\.colorScheme) private var scheme
    var body: some View {
        Image(decorative: scheme == .dark ? "mist_night" : "mist_day")
            .resizable().ignoresSafeArea().allowsHitTesting(false)
    }
}

private struct InsideGlass: EnvironmentKey {
    static let defaultValue = false
}

private extension EnvironmentValues {
    var insideGlass: Bool {
        get { self[InsideGlass.self] }
        set { self[InsideGlass.self] = newValue }
    }
}

private struct Lens: ViewModifier {
    @Environment(\.accessibilityReduceTransparency) private var opaque
    @Environment(\.insideGlass) private var inside
    @Environment(\.isEnabled) private var enabled
    let radius: CGFloat
    let color: Color
    enum Kind { case panel, well, button }
    let kind: Kind

    private var tint: Color? {
        if color == C.card { return nil }
        if kind == .well { return color.opacity(0.25) }
        if kind == .button { return color.opacity(0.36) }
        if color == C.limeSoft { return color.opacity(0.30) }
        if color == C.rose { return color.opacity(0.25) }
        return color.opacity(0.14)
    }

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: radius, style: .continuous)
        if opaque {
            content.background(color, in: shape).background(C.paper, in: shape)
        } else if inside && kind != .button {
            content.background(tint ?? (kind == .well ? C.ink.opacity(0.055) : Color.clear), in: shape)
        } else {
            // Keep one native material per panel. Only small controls need their own lens.
            content.environment(\.insideGlass, true)
                .contentShape(shape)
                .liquidGlassSurface(in: shape, tint: tint, interactive: enabled && kind != .well)
        }
    }
}

// Bounce the colour of the artwork locally. The material and touch response
// are still owned by the system; there is no extra glass or gesture layer.
private struct ArtworkLight: ViewModifier {
    @Environment(\.insideGlass) private var inside
    @Environment(\.accessibilityReduceTransparency) private var opaque
    let color: Color
    func body(content: Content) -> some View {
        if inside && !opaque {
            content.shadow(color: color.opacity(0.14), radius: 20, x: 0, y: 0)
        } else { content }
    }
}

extension View {
    func artworkLight(_ color: Color) -> some View { modifier(ArtworkLight(color: color)) }

    func frostPanel(_ radius: CGFloat = 23, color: Color = C.card) -> some View {
        modifier(Lens(radius: radius, color: color, kind: .panel))
    }
    func lensWell(_ radius: CGFloat = 18, color: Color = C.paperSoft) -> some View {
        modifier(Lens(radius: radius, color: color, kind: .well))
    }
    func glassButton(_ color: Color = C.card) -> some View {
        modifier(Lens(radius: 64, color: color, kind: .button))
    }
    func actionCapsule(active: Bool = true) -> some View {
        self.foregroundStyle(active ? C.paper : C.muted)
            .liquidGlassSurface(in: Capsule(), tint: active ? C.ink.opacity(0.87) : C.lineSoft, interactive: active)
    }
}

struct BrewCard<Content: View>: View {
    var color: Color = C.card
    var corner: CGFloat = 23
    @ViewBuilder var content: Content
    var body: some View {
        content.frostPanel(corner, color: color)
    }
}

struct HorizontalRule: View {
    var color: Color = C.lineSoft
    var body: some View {
        Rectangle().fill(color).frame(height: 1)
    }
}

struct AdaptivePage<Content: View>: View {
    var maxWidth: CGFloat = 980
    /// 可选地把 ScrollViewProxy 交给页面（仅 Debug 截图时用于自动滚到底部）。
    var onScrollProxy: ((ScrollViewProxy) -> Void)? = nil
    let content: Content

    init(
        maxWidth: CGFloat = 980,
        onScrollProxy: ((ScrollViewProxy) -> Void)? = nil,
        @ViewBuilder content: () -> Content
    ) {
        self.maxWidth = maxWidth
        self.onScrollProxy = onScrollProxy
        self.content = content()
    }

    var body: some View {
        ScrollViewReader { proxy in
            ScrollView(showsIndicators: false) {
                content
                    .frame(maxWidth: maxWidth, alignment: .leading)
                    .frame(maxWidth: .infinity, alignment: .center)
                    .padding(.horizontal, 20)
                    .padding(.bottom, 104)
            }
            .background(PaperBackground())
            .onAppear { onScrollProxy?(proxy) }
        }
    }
}

func haptic(_ style: UIImpactFeedbackGenerator.FeedbackStyle = .light) {
    UIImpactFeedbackGenerator(style: style).impactOccurred()
}

// MARK: - Liquid Glass 与兼容材质
#if compiler(>=6.2)
@available(iOS 26.0, *)
func liquidGlassStyle(tint: Color? = nil, interactive: Bool = false) -> Glass {
    var glass: Glass = .regular
    if let tint {
        glass = glass.tint(tint)
    }
    if interactive {
        glass = glass.interactive()
    }
    return glass
}
#endif

/// 原生玻璃和兼容系统材质共用相同的内容层与裁切范围。
struct LiquidGlassSurface<S: Shape>: ViewModifier {
    let shape: S
    var tint: Color?
    var interactive: Bool
    func body(content: Content) -> some View {
        if #available(iOS 26.0, *) {
            content.glassEffect(liquidGlassStyle(tint: tint, interactive: interactive), in: shape)
        } else {
            content.background(.regularMaterial, in: shape)
                .background(tint ?? .clear, in: shape)
        }
    }
}

extension View {
    func liquidGlassSurface<S: Shape>(in shape: S, tint: Color? = nil, interactive: Bool = false) -> some View {
        modifier(LiquidGlassSurface(shape: shape, tint: tint, interactive: interactive))
    }
}

struct BottomActionBar<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        content.padding(.horizontal, 20).padding(.vertical, 9)
    }
}

// The system supplies Liquid Glass at floating detents and manages the transition
// to an expanded sheet. Painting the page inside a sheet hides that material.
extension View {
    @ViewBuilder
    func brewSheet(_ height: PresentationDetent) -> some View {
        let sheet = floatIn(1, lift: 16).presentationDetents([height, .large])
            .presentationDragIndicator(.visible)
            .presentationContentInteraction(.scrolls)
        if #available(iOS 26, *) {
            sheet.environment(\.insideGlass, true)
        } else {
            sheet.presentationBackground(.regularMaterial)
        }
    }

    @ViewBuilder
    func sheetAnchor(_ id: String, in space: Namespace.ID) -> some View {
        if #available(iOS 26, *) {
            matchedTransitionSource(id: id, in: space)
        } else { self }
    }

    @ViewBuilder
    func sheetZoom(_ id: String, in space: Namespace.ID) -> some View {
        if #available(iOS 26, *) {
            navigationTransition(.zoom(sourceID: id, in: space))
        } else { self }
    }
}
