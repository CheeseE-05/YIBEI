import SwiftUI

// All distances below are in a 286 × 388 pt ticket. Only transforms change
// during playback; the detail view supplies the cup's final measured frame.
private struct TicketPaper: Shape {
    func path(in rect: CGRect) -> Path {
        let w = rect.width, h = rect.height, notch = h - 85
        var p = Path()
        p.move(to: .zero)
        for n in 0..<26 {
            p.addLine(to: CGPoint(x: (CGFloat(n) + 0.5) * w / 26, y: 4))
            p.addLine(to: CGPoint(x: CGFloat(n + 1) * w / 26, y: 0))
        }
        p.addLine(to: CGPoint(x: w, y: notch - 9))
        p.addArc(center: CGPoint(x: w, y: notch), radius: 9, startAngle: .degrees(-90), endAngle: .degrees(-270), clockwise: true)
        p.addLine(to: CGPoint(x: w, y: h))
        for n in (0..<26).reversed() {
            p.addLine(to: CGPoint(x: (CGFloat(n) + 0.5) * w / 26, y: h - 4))
            p.addLine(to: CGPoint(x: CGFloat(n) * w / 26, y: h))
        }
        p.addLine(to: CGPoint(x: 0, y: notch + 9))
        p.addArc(center: CGPoint(x: 0, y: notch), radius: 9, startAngle: .degrees(90), endAngle: .degrees(-90), clockwise: true)
        p.closeSubpath()
        return p
    }
}

private struct BrewTicket: View {
    let cup: Recipe
    let stamp: Double
    private let ink = Color(hex: "30251E")
    private let orange = Color(hex: "CE4E21")
    private var time: String {
        let c = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: cup.createdAt.date)
        return String(format: "%04d.%02d.%02d   %02d:%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0, c.hour ?? 0, c.minute ?? 0)
    }
    var body: some View {
        ZStack {
            Color(hex: "FFF9EB").frame(width: 286, height: 388)
                .overlay { Image(decorative: "cotton_stock").resizable().scaledToFill().opacity(0.15) }
                .clipShape(TicketPaper()).shadow(color: .black.opacity(0.19), radius: 19, y: 13)
            HStack {
                Image(decorative: "dock_maker").renderingMode(.template).resizable().scaledToFit().frame(width: 23, height: 23).foregroundStyle(orange)
                Text("忆杯手记").font(.system(size: 14, weight: .bold))
                Spacer()
                Text("YIBEI   /   BREW").font(.mono(10))
            }.padding(.horizontal, 22).offset(y: -157)
            Rectangle().fill(ink.opacity(0.65)).frame(width: 242, height: 1).offset(y: -135)
            VStack(spacing: 6) {
                Text(cup.name).font(.system(size: 23, weight: .bold)).minimumScaleFactor(0.65)
                Text(cup.beanName.isEmpty ? cup.layers.map(\.name).joined(separator: " · ") : cup.beanName)
                    .font(.system(size: 13)).foregroundStyle(ink.opacity(0.7))
            }.lineLimit(1).frame(width: 246).offset(y: 68)
            Path { p in p.move(to: CGPoint(x: 16, y: 303)); p.addLine(to: CGPoint(x: 270, y: 303)) }
                .stroke(ink.opacity(0.48), style: StrokeStyle(lineWidth: 1, dash: [4, 4]))
            VStack(alignment: .leading, spacing: 6) {
                Text("\(cup.totalGrams) g   /   \(cup.layers.count) 层").font(.mono(16, weight: .bold))
                Text(time).font(.mono(11)).foregroundStyle(ink.opacity(0.72))
            }.frame(width: 240, alignment: .leading).offset(y: 148)
            ZStack {
                Circle().stroke(orange, lineWidth: 2.2)
                Circle().inset(by: 4).stroke(orange, lineWidth: 0.7)
                VStack(spacing: 2) {
                    Image(systemName: "checkmark").font(.system(size: 17, weight: .bold))
                    Text("已记录").font(.system(size: 12, weight: .heavy))
                }.foregroundStyle(orange)
            }.frame(width: 62, height: 62).rotationEffect(.degrees(-13))
                .scaleEffect(1.6 - 0.6 * stamp).opacity(min(1, stamp * 1.6)).offset(x: 85, y: 145)
        }.frame(width: 286, height: 388).foregroundStyle(ink).environment(\.dynamicTypeSize, .medium)
    }
}

struct BrewArrival: View {
    let cup: Recipe
    let target: CGRect
    let finish: () -> Void
    @Environment(\.accessibilityReduceMotion) private var reduce
    @State private var started = Date()
    @State private var sealed = false

    private func paper(_ t: TicketTime, fit: Double) -> some View {
        let scale = fit * (0.83 + 0.17 * t.paper - 0.10 * t.depart)
        let tilt = -5.0 * (1 - t.paper) + 5 * t.depart
        let y = (1 - t.paper) * 116 + t.depart * 138 + t.hit * 3
        return BrewTicket(cup: cup, stamp: t.seal)
            .scaleEffect(CGFloat(scale)).rotationEffect(.degrees(tilt)).offset(y: CGFloat(y))
            .opacity(t.smooth(0, 120) * (1 - t.smooth(1360, 1660)))
    }

    var body: some View {
        GeometryReader { space in
            let fit = min(1.1, (space.size.width - 38) / 286, (space.size.height - 54) / 388)
            TimelineView(.animation) { clock in
                let ms = max(0, clock.date.timeIntervalSince(started) * 1000)
                let t = TicketTime(ms: ms)
                ZStack {
                    PaperBackground().opacity(1 - t.depart)
                    paper(t, fit: Double(fit))
                    CupCanvasView(layers: cup.layers, mixed: cup.stirred, capacity: cup.resolvedCapacity,
                                  glass: cup.glass, art: cup.latteArt)
                        .frame(width: target.width, height: target.height)
                        .shadow(color: .black.opacity(0.14), radius: 10, x: 4, y: 8)
                        .scaleEffect(t.scale(fit: fit))
                        .rotationEffect(.degrees((1 - t.landing) * 9))
                        .position(x: space.size.width / 2 + (target.midX - space.size.width / 2) * t.depart,
                                  y: t.cupY(mid: space.size.height / 2, target: target.midY, fit: fit))
                        .opacity(t.smooth(105, 255))
                }.frame(width: space.size.width, height: space.size.height)
            }
        }
        .contentShape(Rectangle()).onTapGesture(perform: finish)
        .accessibilityElement(children: .ignore).accessibilityLabel("已记录，\(cup.name)")
        .accessibilityAddTraits(.isButton).accessibilityHint("查看配方详情").accessibilityAction { finish() }
        .sensoryFeedback(.impact(weight: .medium), trigger: sealed) { _, new in new }
        .task {
            guard !reduce else { finish(); return }
            started = Date()
            do {
                try await Task.sleep(for: .milliseconds(777))
                sealed = true
                try await Task.sleep(for: .milliseconds(1033))
                finish()
            } catch { /* Leaving or skipping cancels both cues. */ }
        }
    }
}

private struct TicketTime {
    let ms: Double
    func smooth(_ from: Double, _ to: Double) -> Double {
        let v = min(1, max(0, (ms - from) / (to - from)))
        return v * v * (3 - 2 * v)
    }
    func settle(_ start: Double, _ duration: Double) -> Double {
        let u = min(1, max(0, (ms - start) / duration)) - 1
        return 1 + u * u * (2.18 * u + 1.18)
    }
    var paper: Double { settle(0, 485) }
    var landing: Double { settle(105, 495) }
    var seal: Double { settle(635, 310) }
    var hit: Double { smooth(745, 785) - smooth(785, 940) }
    var depart: Double { smooth(1340, 1790) }
    func scale(fit: Double) -> Double {
        let s = fit * (0.42 + 0.32 * landing)
        return s + (1 - s) * depart
    }
    func cupY(mid: CGFloat, target: CGFloat, fit: Double) -> CGFloat {
        let y = mid - fit * 47 - 87 * (1 - landing) + hit * 3
        return y + (target - y) * depart
    }
}

private struct ActivePage: EnvironmentKey { static let defaultValue = true }
private extension EnvironmentValues {
    var isPageActive: Bool {
        get { self[ActivePage.self] }
        set { self[ActivePage.self] = newValue }
    }
}

private struct PageArrival: ViewModifier {
    let active: Bool

    func body(content: Content) -> some View {
        content
            .environment(\.isPageActive, active)
    }
}

// Each piece keeps its own spring. Tab selection retriggers the first rows
// without recreating the NavigationStack, losing scroll position or focus.
private struct FloatIn: ViewModifier {
    @Environment(\.isPageActive) private var active
    @Environment(\.accessibilityReduceMotion) private var reduce
    @State private var progress = 0.0
    let order: Int
    let side: CGFloat
    let lift: CGFloat
    func body(content: Content) -> some View {
        let depth = CGFloat(min(6, order)) * 0.095
        let clamped = reduce ? 1 : CGFloat(progress)
        let arrival = clamped * (1 - depth * (1 - clamped))
        let remaining = 1 - arrival
        return AnyView(content
            .scaleEffect(1 - 0.066 * remaining, anchor: .bottom)
            .rotationEffect(.degrees(side * 2.8 * remaining), anchor: .bottom)
            .offset(x: side * 15 * remaining, y: lift * remaining)
            .onChange(of: active, initial: true) { _, here in
                if here {
                    withAnimation(reduce ? nil : .spring(duration: 0.46, bounce: 0.13)) { progress = 1 }
                } else { progress = 0 }
            })
    }
}

private struct CupLift: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduce
    let trigger: String
    func body(content: Content) -> some View {
        let simplified = reduce
        return content.keyframeAnimator(initialValue: 1.0, trigger: trigger) { view, k in
            view.scaleEffect(simplified ? 1 : k, anchor: .bottom)
        } keyframes: { _ in
            CubicKeyframe(0.97, duration: 0.08)
            SpringKeyframe(1, duration: 0.31, spring: .bouncy)
        }
    }
}

extension View {
    func pageArrival(active: Bool) -> some View { modifier(PageArrival(active: active)) }
    func floatIn(_ order: Int = 0, from side: CGFloat = 0, lift: CGFloat = 28) -> some View {
        modifier(FloatIn(order: order, side: side, lift: lift))
    }
    func cupPulse(trigger: String) -> some View { modifier(CupLift(trigger: trigger)) }
    @ViewBuilder func cupFlight(_ key: String?, namespace: Namespace.ID?, source: Bool) -> some View {
        if let key, let namespace, !UIAccessibility.isReduceMotionEnabled {
            matchedGeometryEffect(id: key, in: namespace, properties: .frame, isSource: source)
        } else { self }
    }
}
