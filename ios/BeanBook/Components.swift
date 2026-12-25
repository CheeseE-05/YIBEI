import Foundation
import SwiftUI
import UIKit

struct Overline: View {
    let text: String
    var color: Color = C.muted

    var body: some View {
        Text(text.uppercased())
            .font(.mono(10, weight: .medium))
            .tracking(0.7)
            .foregroundStyle(color)
            .lineLimit(1)
    }
}

struct RoundIconButton: View {
    let systemName: String
    let accessibilityLabel: String
    var background: Color = C.card
    var foreground: Color = C.ink
    var size: CGFloat = 44
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: systemName)
                .font(.system(size: 17, weight: .medium))
                .foregroundStyle(foreground)
                .frame(width: size, height: size)
                .liquidGlassSurface(in: Circle(), tint: background == C.card ? nil : background.opacity(0.85), interactive: true)
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(accessibilityLabel)
    }
}

struct PrimaryActionButton: View {
    let title: String
    var icon: String? = nil
    var enabled: Bool = true
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if let icon {
                    Image(systemName: icon).font(.system(size: 14, weight: .semibold))
                }
                Text(title).font(.system(size: 15, weight: .semibold))
            }
            .frame(maxWidth: .infinity)
            .frame(height: 51)
            .actionCapsule(active: enabled)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct OutlineActionButton: View {
    let title: String
    var enabled: Bool = true
    var height: CGFloat = 49
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(enabled ? C.ink : C.muted)
                .frame(maxWidth: .infinity)
                .frame(height: height)
                .glassButton()
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct SmallChoiceButton: View {
    let title: String
    let selected: Bool
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 12, weight: selected ? .medium : .regular))
                .foregroundStyle(selected ? C.forest : C.inkSoft)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .liquidGlassSurface(in: Capsule(), tint: selected ? C.limeSoft.opacity(0.66) : nil, interactive: true)
        }
        .buttonStyle(.plain)
    }
}

struct TagPill: View {
    let title: String
    var background: Color = C.paperSoft
    var foreground: Color = C.inkSoft
    var dot: Color? = nil

    var body: some View {
        HStack(spacing: 5) {
            if let dot {
                Circle().fill(dot).frame(width: 5, height: 5)
            }
            Text(title).font(.system(size: 11.5, weight: .medium))
        }
        .foregroundStyle(foreground)
        .padding(.horizontal, 10)
        .padding(.vertical, 6)
        .lensWell(22, color: background)
    }
}

struct StatusPill: View {
    let status: BeanStatus

    var body: some View {
        HStack(spacing: 5) {
            Circle()
                .fill(Color(hex: status.inkHex).opacity(0.75))
                .frame(width: 4, height: 4)
            Text(status.label)
                .font(.system(size: 10, weight: .medium))
                .foregroundStyle(Color(hex: status.inkHex))
        }
        .padding(.horizontal, 9)
        .padding(.vertical, 5)
        .background(Color(hex: status.bgHex), in: Capsule())
        .liquidGlassSurface(in: Capsule())
    }
}

struct SectionHeading: View {
    let title: String
    var overline: String? = nil
    var actionTitle: String? = nil
    var action: (() -> Void)? = nil

    var body: some View {
        HStack(alignment: .bottom) {
            VStack(alignment: .leading, spacing: 4) {
                if let overline { Overline(text: overline) }
                Text(title)
                    .font(.system(size: 19, weight: .semibold))
                    .foregroundStyle(C.ink)
            }
            Spacer()
            if let actionTitle, let action {
                Button(action: action) {
                    HStack(spacing: 2) {
                        Text(actionTitle).font(.system(size: 12.5, weight: .medium))
                        Image(systemName: "chevron.right").font(.system(size: 10, weight: .semibold))
                    }
                    .foregroundStyle(C.muted)
                }
                .buttonStyle(.plain)
            }
        }
    }
}

extension Roast {
    var paperTone: Color {
        switch self {
        case .light: return C.sky
        case .mediumLight: return C.limeSoft
        case .medium: return C.butter
        case .mediumDark: return C.rose
        case .dark: return C.peach
        }
    }
}

struct BeanArtwork: View {
    @EnvironmentObject private var store: AppStore
    let bean: Bean
    var showStatus: Bool = true
    var corner: CGFloat = 17
    var bare = false

    var body: some View {
        GeometryReader { geo in
            ZStack {
                if !bare { LinearGradient(colors: [Color(hex: bean.status.bgHex).opacity(0.83), C.card.opacity(0.42), C.peach.opacity(0.56)], startPoint: .topLeading, endPoint: .bottomTrailing) }
                if let image = store.uiImage(for: bean) {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFit()
                        .padding(geo.size.width * 0.06)
                } else {
                    BeanPlaceholder(bean: bean)
                        .padding(bare ? 0 : 12)
                }

                if showStatus {
                    VStack {
                        HStack {
                            StatusPill(status: bean.status)
                            Spacer()
                        }
                        Spacer()
                        HStack {
                            Spacer()
                            Text("第\(bean.ageDays)天")
                                .font(.system(size: 9.5, weight: .medium))
                                .foregroundStyle(C.inkSoft)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(C.card.opacity(0.84))
                                .clipShape(Capsule())
                        }
                    }
                    .padding(10)
                }
            }
            .frame(width: geo.size.width, height: geo.size.height)
        }
        .clipShape(RoundedRectangle(cornerRadius: corner, style: .continuous))
    }
}

struct BeanPlaceholder: View {
    let bean: Bean
    var body: some View {
        Image(decorative: "beans_\(Roast.allCases.firstIndex(of: bean.roast) ?? 2)")
            .resizable().scaledToFit()
    }
}

struct BeanCrease: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: rect.minX + rect.width * 0.38, y: rect.minY))
        path.addCurve(
            to: CGPoint(x: rect.minX + rect.width * 0.50, y: rect.maxY),
            control1: CGPoint(x: rect.maxX, y: rect.minY + rect.height * 0.36),
            control2: CGPoint(x: rect.minX, y: rect.minY + rect.height * 0.68)
        )
        return path
    }
}

struct BeanRating: View {
    let rating: Int
    var filled: Color = C.ink
    var size: CGFloat = 15

    var body: some View {
        HStack(spacing: 2) {
            ForEach(1...5, id: \.self) { index in
                ZStack {
                    Ellipse()
                        .fill(index <= rating ? filled : C.line)
                        .frame(width: size * 0.68, height: size)
                        .rotationEffect(.degrees(-24))
                    if index <= rating {
                        Capsule()
                            .fill(Color.white.opacity(0.7))
                            .frame(width: 1.2, height: size * 0.55)
                            .rotationEffect(.degrees(-10))
                    }
                }
                .frame(width: size, height: size)
            }
        }
    }
}

// Interior radii sampled at equal heights, from the bottom to the fill line.
private struct GlassProfile {
    let aspect, top, bottom: CGFloat
    let radii: [CGFloat]

    static func profile(for glass: GlassStyle) -> GlassProfile {
        switch glass {
        case .highball: return GlassProfile(aspect: 0.71, top: 0.129, bottom: 0.860, radii: [
            0.3651, 0.3685, 0.3693, 0.3695, 0.3708, 0.3724, 0.3740, 0.3756, 0.3772, 0.3787, 0.3802, 0.3817, 0.3831, 0.3845, 0.3859, 0.3873, 0.3886, 0.3899, 0.3912, 0.3925, 0.3938, 0.3950, 0.3962, 0.3973, 0.3985, 0.3996, 0.4006, 0.4016, 0.4025, 0.4034, 0.4042, 0.4051, 0.4059
        ])
        case .tulip: return GlassProfile(aspect: 0.775, top: 0.132, bottom: 0.870, radii: [
            0.2741, 0.3135, 0.3389, 0.3565, 0.3719, 0.3853, 0.3958, 0.4042, 0.4113, 0.4177, 0.4231, 0.4271, 0.4297, 0.4309, 0.4307, 0.4294, 0.4271, 0.4239, 0.4200, 0.4155, 0.4104, 0.4047, 0.3978, 0.3901, 0.3817, 0.3731, 0.3644, 0.3559, 0.3479, 0.3408, 0.3347, 0.3301, 0.3270
        ])
        case .latte: return GlassProfile(aspect: 1.2, top: 0, bottom: 1, radii: [])
        }
    }

    // Integrate the cross sections so a flared bowl fills faster at its narrow base.
    func level(_ fraction: CGFloat) -> CGFloat {
        let areas = radii.map { $0 * $0 }
        let sections = zip(areas, areas.dropFirst()).map { $0 + $1 }
        var target = min(max(fraction, 0), 1) * sections.reduce(0, +)
        for (i, area) in sections.enumerated() {
            if target <= area { return CGFloat(i) + target / area }
            target -= area
        }
        return CGFloat(sections.count)
    }
}

// Capacity previews are only 80 pt tall. Keep full-size assets for the main
// cup and exported artwork; the sheet can reuse its own decoded thumbnails.
enum CupPreviews {
    private static let cache = NSCache<NSString, UIImage>()

    static func prepare() async {
        await Task.detached(priority: .utility) {
            for name in GlassStyle.allCases.map({ "crystal_" + $0.rawValue }) + ["rosetta"] {
                let key = name as NSString
                guard cache.object(forKey: key) == nil else { continue }
                if let preview = UIImage(named: name)?.preparingThumbnail(of: CGSize(width: 288, height: 240)) {
                    cache.setObject(preview, forKey: key)
                }
            }
        }.value
    }

    static func image(_ name: String) -> Image {
        if let preview = cache.object(forKey: name as NSString) { return Image(uiImage: preview) }
        return Image(decorative: name)
    }
}

struct CupCanvasView: View {
    let layers: [RecipeLayer]
    let mixed: Bool
    var capacity: Int = CUP_CAPACITY
    var glass: GlassStyle = .tulip
    var art: String? = nil
    var isPreview = false

    private func asset(_ name: String) -> Image {
        isPreview ? CupPreviews.image(name) : Image(decorative: name)
    }

    var body: some View {
        let profile = GlassProfile.profile(for: glass)
        GeometryReader { geo in
            let height = min(geo.size.height, geo.size.width / profile.aspect)
            Canvas { context, size in
                if glass == .latte {
                    drawLatte(in: &context, size: size)
                } else {
                    drawDrink(in: &context, size: size, profile: profile)
                    context.draw(asset("crystal_" + glass.rawValue), in: CGRect(origin: .zero, size: size))
                }
            }
            .frame(width: height * profile.aspect, height: height)
            .position(x: geo.size.width / 2, y: geo.size.height / 2)
        }
    }

    private func drawLatte(in context: inout GraphicsContext, size: CGSize) {
        context.draw(asset("crystal_latte"), in: CGRect(origin: .zero, size: size))
        guard let last = layers.last else { return }
        let ratio = min(1, CGFloat(layers.reduce(0) { $0 + $1.grams }) / CGFloat(max(1, capacity)))
        guard ratio > 0 else { return }
        let w = size.width, h = size.height
        let opening = CGRect(x: 0.135*w, y: 0.092*h, width: 0.656*w, height: 0.436*h)
        let scale = 0.62 + 0.38 * sqrt(ratio)
        let liquid = opening.insetBy(dx: opening.width * (1-scale)/2, dy: opening.height * (1-scale)/2)
            .offsetBy(dx: 0, dy: 0.23*h*(1-ratio))
        let ids = Set(layers.map(\.ingredientId))
        let latte = !ids.isDisjoint(with: ["espresso", "coldbrew"]) && !ids.isDisjoint(with: ["milk", "oat", "soy", "foam"])
        context.clip(to: Path(ellipseIn: opening))
        let surface = Path(ellipseIn: liquid)
        context.clip(to: surface)
        if let image = FoamSurface.decode(art) {
            context.draw(Image(uiImage: image), in: liquid)
        } else if latte {
            context.draw(asset("rosetta"), in: liquid)
        } else {
            let color = mixed ? mixedColor() : Color(hex: last.colorHex)
            context.fill(surface, with: .color(color.opacity(last.alpha)))
            context.fill(surface, with: .linearGradient(Gradient(colors: [.black.opacity(0.22), .white.opacity(0.12)]),
                startPoint: CGPoint(x: liquid.midX, y: liquid.minY), endPoint: CGPoint(x: liquid.midX, y: liquid.maxY)))
            context.stroke(surface, with: .color(.white.opacity(0.35)), lineWidth: 0.012*w)
        }
    }

    private func drawDrink(in context: inout GraphicsContext, size: CGSize, profile: GlassProfile) {
        guard !layers.isEmpty, size.width > 0, size.height > 0 else { return }
        let w = size.width, h = size.height, cx = w / 2
        let last = profile.radii.count - 1
        func section(_ step: CGFloat) -> (radius: CGFloat, y: CGFloat, depth: CGFloat) {
            let index = min(Int(step), last - 1)
            let r = profile.radii[index] + (profile.radii[index + 1] - profile.radii[index]) * (step - CGFloat(index))
            let y = h * (profile.bottom - (profile.bottom - profile.top) * step / CGFloat(last))
            return (r * w, y, r * w * 0.14)
        }
        var grams = 0
        var lower: CGFloat = 0
        for (i, ingredient) in layers.enumerated() {
            grams += ingredient.grams
            if mixed && i != layers.count - 1 { continue }
            let upper = profile.level(CGFloat(grams) / CGFloat(max(capacity, 1)))
            if upper <= lower { continue }
            let a = section(lower), b = section(upper)
            // Each boundary is the front half of an ellipse. Only the topmost surface is visible.
            var body = Path()
            body.move(to: CGPoint(x: cx - a.radius, y: a.y))
            body.addCurve(to: CGPoint(x: cx + a.radius, y: a.y),
                control1: CGPoint(x: cx - a.radius, y: a.y + a.depth * 4 / 3),
                control2: CGPoint(x: cx + a.radius, y: a.y + a.depth * 4 / 3))
            let steps = Int(ceil(upper - lower))
            for j in 1...steps {
                let p = section(lower + (upper - lower) * CGFloat(j) / CGFloat(steps))
                body.addLine(to: CGPoint(x: cx + p.radius, y: p.y))
            }
            body.addCurve(to: CGPoint(x: cx - b.radius, y: b.y),
                control1: CGPoint(x: cx + b.radius, y: b.y + b.depth * 4 / 3),
                control2: CGPoint(x: cx - b.radius, y: b.y + b.depth * 4 / 3))
            for j in 1...steps {
                let p = section(max(0, upper - (upper - lower) * CGFloat(j) / CGFloat(steps)))
                body.addLine(to: CGPoint(x: cx - p.radius, y: p.y))
            }
            body.closeSubpath()
            let color = mixed ? mixedColor() : Color(hex: ingredient.colorHex)
            let alpha = mixed ? 0.95 : ingredient.alpha
            context.fill(body, with: .color(color.opacity(alpha)))
            context.drawLayer { layer in
                layer.clip(to: body)
                layer.fill(body, with: .linearGradient(Gradient(colors: [
                    .black.opacity(0.18 * alpha), .white.opacity(0.10 * alpha),
                    .clear, .black.opacity(0.16 * alpha), .white.opacity(0.1 * alpha)
                ]), startPoint: CGPoint(x: 0, y: a.y), endPoint: CGPoint(x: w, y: a.y)))
                if !mixed {
                    let rect = CGRect(x: 0, y: b.y + b.depth, width: w, height: a.y - b.y)
                    drawTexture(layerContext: &layer, layer: ingredient, rect: rect, w: w)
                }
            }
            if i == layers.count - 1 {
                let face = Path(ellipseIn: CGRect(x: cx - b.radius, y: b.y - b.depth, width: 2 * b.radius, height: 2 * b.depth))
                context.fill(face, with: .color(color.opacity(alpha)))
                context.fill(face, with: .linearGradient(Gradient(colors: [.white.opacity(0.28), .white.opacity(0.04)]),
                    startPoint: CGPoint(x: cx - b.radius, y: b.y), endPoint: CGPoint(x: cx + b.radius, y: b.y)))
                context.stroke(face, with: .color(.white.opacity(0.4)), lineWidth: w * 0.004)
            }
            lower = upper
        }
    }

    private func drawTexture(
        layerContext: inout GraphicsContext,
        layer: RecipeLayer,
        rect: CGRect,
        w: CGFloat
    ) {
        let color = Color(hex: layer.colorHex)
        switch layer.kind {
        case .ice:
            let cube = min(rect.height * 0.45, w * 0.06)
            layerContext.fill(
                Path(roundedRect: CGRect(x: rect.midX - cube, y: rect.midY - cube * 0.5, width: cube, height: cube), cornerRadius: cube * 0.2),
                with: .color(Color.white.opacity(0.22))
            )
        case .sparkling:
            for index in 0..<5 {
                let x = rect.minX + rect.width * CGFloat(0.3 + Double(index) * 0.08)
                let y = rect.midY + rect.height * (index % 2 == 0 ? CGFloat(0.05) : CGFloat(-0.05))
                layerContext.fill(
                    Path(ellipseIn: CGRect(x: x, y: y, width: 2.4, height: 2.4)),
                    with: .color(Color.white.opacity(0.4))
                )
            }
        case .foam, .syrup:
            for index in 0..<3 {
                let x = rect.minX + rect.width * CGFloat(0.34 + Double(index) * 0.10)
                layerContext.fill(
                    Path(ellipseIn: CGRect(x: x, y: rect.midY - 2, width: 7, height: 4)),
                    with: .color(Color.white.opacity(0.18))
                )
            }
        case .chunk, .puree:
            for index in 0..<3 {
                let x = rect.minX + rect.width * CGFloat(0.32 + Double(index) * 0.1)
                layerContext.fill(
                    Path(ellipseIn: CGRect(x: x, y: rect.midY - 3, width: 6, height: 5)),
                    with: .color(color.opacity(0.65))
                )
            }
        case .liquid:
            break
        }
    }

    private func mixedColor() -> Color {
        Color.blend(layers.map {
            (Color(hex: $0.colorHex), Double($0.grams) * (0.55 + 0.45 * $0.alpha))
        })
    }
}

struct MiniCupView: View {
    let layers: [RecipeLayer]
    var mixed: Bool = false
    let capacity: Int
    let glass: GlassStyle
    var art: String? = nil

    var body: some View {
        CupCanvasView(layers: layers, mixed: mixed, capacity: capacity, glass: glass, art: art)
            .artworkLight(layers.isEmpty ? .clear : Color.blend(layers.map { (Color(hex: $0.colorHex), Double($0.grams)) }))
    }
}

struct EmptyState: View {
    let title: String
    let message: String
    var actionTitle: String? = nil
    var action: (() -> Void)? = nil

    var body: some View {
        VStack(spacing: 12) {
            ZStack {
                Image(decorative: "beans_1").resizable().scaledToFit().frame(width: 106, height: 68)
            }
            Text(title)
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(C.ink)
                .multilineTextAlignment(.center)
            Text(message)
                .font(.system(size: 13))
                .foregroundStyle(C.muted)
                .multilineTextAlignment(.center)
                .lineSpacing(3)
                .fixedSize(horizontal: false, vertical: true)
            if let actionTitle, let action {
                Button(action: action) {
                    Text(actionTitle)
                        .font(.system(size: 14, weight: .semibold))
                        .padding(.horizontal, 22)
                        .frame(height: 44)
                        .actionCapsule()
                }
                .buttonStyle(.plain)
                .padding(.top, 4)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 28)
        .padding(.horizontal, 20)
    }
}

struct FieldShell<Content: View>: View {
    let label: String
    let content: Content

    init(label: String, @ViewBuilder content: () -> Content) {
        self.label = label
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label.uppercased())
                .font(.system(size: 11, weight: .medium))
                .foregroundStyle(C.muted)
            content
        }
        .padding(.horizontal, 15)
        .padding(.vertical, 11)
        .lensWell()
    }
}

struct BrewTextField: View {
    let label: String
    let placeholder: String
    @Binding var text: String
    var keyboard: UIKeyboardType = .default
    var limit: Int = 120

    var body: some View {
        FieldShell(label: label) {
            TextField(placeholder, text: Binding(
                get: { text },
                set: { text = String($0.prefix(limit)) }
            ))
            .font(.system(size: 15))
            .foregroundStyle(C.ink)
            .keyboardType(keyboard)
            .textInputAutocapitalization(.never)
            .autocorrectionDisabled()
        }
    }
}

struct BrewTextEditor: View {
    let label: String
    let placeholder: String
    @Binding var text: String
    var height: CGFloat = 78

    var body: some View {
        FieldShell(label: label) {
            ZStack(alignment: .topLeading) {
                if text.isEmpty {
                    Text(placeholder)
                        .font(.system(size: 14))
                        .foregroundStyle(C.mutedLight)
                        .padding(.top, 4)
                }
                TextEditor(text: $text)
                    .font(.system(size: 14))
                    .foregroundStyle(C.ink)
                    .scrollContentBackground(.hidden)
                    .frame(height: height, alignment: .topLeading)
            }
        }
    }
}

struct MetaDot: View {
    var color: Color = C.mutedLight
    var body: some View { Circle().fill(color).frame(width: 3, height: 3) }
}

struct RecipeStat: View {
    let value: String
    let label: String

    var body: some View {
        VStack(spacing: 2) {
            Text(value)
                .font(.mono(17, weight: .medium))
                .foregroundStyle(C.ink)
            Text(label)
                .font(.mono(9))
                .foregroundStyle(C.muted)
        }
        .frame(maxWidth: .infinity)
    }
}
