import SwiftUI
import UIKit
import Combine

// Work in the cup's own coordinate system. Only the liquid texture is saved,
// so the very same pour fits a thumbnail, the bench and a printed recipe card.
enum FoamSurface {
    static let side = 320
    static let crema: [UInt32] = {
        var pixels = [UInt32](repeating: 0, count: side * side)
        for y in 0..<side {
            for x in 0..<side {
                let dx = Float(x - 160) / 160, dy = Float(y - 160) / 160
                let r = sqrt(dx * dx + dy * dy)
                let grain = Float((x * 479 + y * 733 + x * y * 7) % 43) / 43
                let light = Int(25 * r + 32 * exp(-abs(r - 0.95) * 45) - 14 * dy + grain * 6)
                pixels[y * side + x] = UInt32(0xff000000 | ((39 + light / 2) << 16) | ((78 + light) << 8) | (148 + light))
            }
        }
        return pixels
    }()
    static func image(_ pixels: [UInt32]) -> UIImage {
        let data = pixels.withUnsafeBytes { Data($0) }
        let provider = CGDataProvider(data: data as CFData)!
        let cg = CGImage(width: side, height: side, bitsPerComponent: 8, bitsPerPixel: 32, bytesPerRow: 4 * side,
                         space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.premultipliedLast.rawValue),
                         provider: provider, decode: nil, shouldInterpolate: true, intent: .defaultIntent)!
        return UIImage(cgImage: cg)
    }
    static func decode(_ value: String?) -> UIImage? {
        guard let value, let data = Data(base64Encoded: value), let image = UIImage(data: data),
              image.size.width == CGFloat(side), image.size.height == CGFloat(side) else { return nil }
        return image
    }
    static func pixels(_ value: String?) -> [UInt32] {
        guard let image = decode(value)?.cgImage else { return crema }
        var result = crema
        result.withUnsafeMutableBytes { bytes in
            CGContext(data: bytes.baseAddress, width: side, height: side, bitsPerComponent: 8, bytesPerRow: side * 4,
                      space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)?
                .draw(image, in: CGRect(x: 0, y: 0, width: side, height: side))
        }
        return result
    }
    private static func blend(_ a: UInt32, _ b: UInt32, _ t: Float) -> UInt32 {
        let k = UInt32(min(256, max(0, t * 256))), j = 256 - k
        let rb = ((a & 0xff00ff) * j + (b & 0xff00ff) * k) >> 8
        let g = ((a & 0xff00) * j + (b & 0xff00) * k) >> 8
        return 0xff000000 | (rb & 0xff00ff) | (g & 0xff00)
    }
    // Backtrace the surface under a radial inflow or a moving needle. Sampling
    // from a snapshot keeps the result independent of the direction of traversal.
    static func pour(_ pixels: inout [UInt32], from a: CGPoint, to b: CGPoint, tool: Int, flow: Float) {
        let dx = Float(b.x - a.x), dy = Float(b.y - a.y)
        let steps = min(55, max(1, Int(ceil(hypot(dx, dy) / 4))))
        let vx = dx / Float(steps), vy = dy / Float(steps)
        let speed = min(1, hypot(vx, vy) / 4)
        let radius: Float = tool == 2 ? 17 : tool == 1 ? 24 * flow : 53 * flow
        let core: Float = 7.3 * flow * (1 - 0.35 * speed)
        for i in 1...steps {
            let x = Float(a.x) + Float(i) * vx, y = Float(a.y) + Float(i) * vy
            let prior = pixels
            let x0 = max(0, Int(x - radius)), x1 = min(side, Int(x + radius) + 1)
            let y0 = max(0, Int(y - radius)), y1 = min(side, Int(y + radius) + 1)
            for py in y0..<y1 {
                for px in x0..<x1 {
                    let u = Float(px) - x, v = Float(py) - y
                    let d = sqrt(u * u + v * v)
                    if d >= radius { continue }
                    let w = (1 - d/radius) * (1 - d/radius)
                    let k = (tool == 2 ? 0 : tool == 0 ? 0.23 : -0.018) * w * (1 - 0.4 * speed)
                    let drag = w * (tool == 2 ? 1.3 : tool == 1 ? 1.08 : 0.28)
                    let spread: Float = tool == 0 ? 1.4 * flow * w : 0
                    let sx = min(318.99, max(0, Float(px) - u*k - vx*drag))
                    let sy = min(318.99, max(0, Float(py) - v*k - vy*drag + spread))
                    let j = Int(sy) * side + Int(sx), tx = sx - floor(sx)
                    let color = blend(blend(prior[j], prior[j+1], tx), blend(prior[j+side], prior[j+side+1], tx), sy - floor(sy))
                    let milk: Float = tool == 0 ? min(1, max(0, (core + 1 - d) / 2)) * 0.91 : 0
                    pixels[py * side + px] = blend(color, 0xffe9f8ff, milk)
                }
            }
        }
    }
}

struct LatteStudio: View {
    @Environment(\.dismiss) private var dismiss
    let original: String?
    let canRestore: Bool
    let apply: (String?) -> Void
    @State private var pixels: [UInt32]
    @State private var undo: [[UInt32]] = []
    @State private var point: CGPoint?
    @State private var playing = false
    @State private var heldHigh = false
    @State private var tick = 0
    private var activeTool: Int { heldHigh ? 1 : tool }
    private func demo() {
        snapshot()
        pixels = FoamSurface.crema
        playing = true
        tick = 0
        point = CGPoint(x: 160, y: 103)
    }
    private func advance() {
        for _ in 0..<2 {
            guard let start = point, tick < 196 else { point = nil; playing = false; return }
            tick += 1
            let f = Double(tick)/140
            let x = 160 + (79 - 73*f) * sin(f * Double.pi * 12)
            let next = tick <= 140 ? CGPoint(x: x, y: 103 + f*161) : CGPoint(x: 160, y: 264 - (tick-140)*4)
            FoamSurface.pour(&pixels, from: start, to: next, tool: tick <= 140 ? 0 : 1, flow: 1)
            point = next
        }
    }
    @State private var tool = 0
    @State private var flow: Float = 1
    @State private var lastPour = Date.distantPast
    init(initial: String?, original: String?, canRestore: Bool, apply: @escaping (String?) -> Void) {
        self.original = original
        self.canRestore = canRestore
        self.apply = apply
        _pixels = State(initialValue: FoamSurface.pixels(initial))
    }
    private func snapshot() {
        if undo.count >= 12 { undo.removeFirst() }
        undo.append(pixels)
    }
    private func paint(_ p: CGPoint) {
        if point == nil { snapshot() }
        FoamSurface.pour(&pixels, from: point ?? p, to: p, tool: activeTool, flow: flow)
        point = p
        lastPour = Date()
    }
    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                HStack {
                    JournalHeader(title: "手动拉花", back: { dismiss() })
                    Button("完成") {
                        apply(FoamSurface.image(pixels).pngData()?.base64EncodedString())
                        dismiss()
                    }.padding(.horizontal, 20).frame(height: 44).actionCapsule()
                }
                HStack {
                    Text(playing ? (tick <= 140 ? "左右摆动，逐渐收窄" : "抬高收尾，穿过叶心") : "贴近铺白，抬高切纹")
                        .font(.subheadline).foregroundStyle(C.inkSoft)
                    Spacer()
                    Button(playing ? "停止示范" : "叶形示范") {
                        if playing { playing = false; point = nil } else { demo() }
                    }.font(.subheadline).foregroundStyle(C.limeDeep)
                }
                GeometryReader { geo in
                    let side = geo.size.width
                    Image(uiImage: FoamSurface.image(pixels)).resizable().clipShape(Circle())
                        .contentShape(Circle()).accessibilityLabel("拉花杯面")
                        .highPriorityGesture(DragGesture(minimumDistance: 0).onChanged { drag in
                            guard !playing else { return }
                            let p = CGPoint(x: drag.location.x * 320/side, y: drag.location.y * 320/side - 12)
                            guard hypot(p.x - 160, p.y - 160) <= 160 else { point = nil; return }
                            paint(p)
                        }.onEnded { _ in if !playing { point = nil } })
                        .overlay {
                            if let point {
                                Circle().stroke(.white, lineWidth: 1.5).frame(width: 19, height: 19)
                                    .position(x: point.x * side/320, y: point.y * side/320).allowsHitTesting(false)
                            }
                        }
                }.aspectRatio(1, contentMode: .fit).padding(12)
                    .background(Color(hex: "FFF9EF"), in: Circle()).shadow(color: .black.opacity(0.2), radius: 13, y: 10)
                    .frame(maxWidth: 390).padding(.horizontal, 9)
                VStack(spacing: 17) {
                    Picker("注奶工具", selection: $tool) {
                        Text("低位铺奶").tag(0); Text("高位切纹").tag(1); Text("拉花针").tag(2)
                    }.pickerStyle(.segmented)
                    HStack {
                        Text("流量")
                        Slider(value: $flow, in: 0.55...1.65).tint(C.limeDeep).disabled(tool == 2)
                        Text("\(Int(flow * 100))%").font(.mono(13))
                    }
                    Text("按住抬高 · 另一只手继续倒奶")
                        .font(.subheadline).frame(maxWidth: .infinity).frame(height: 46)
                        .glassButton(heldHigh ? C.lime : C.card)
                        .gesture(DragGesture(minimumDistance: 0).onChanged { _ in heldHigh = true }
                            .onEnded { _ in heldHigh = false })
                        .accessibilityAddTraits(.isButton)
                    HStack {
                        Button("撤销") { if let prev = undo.popLast() { pixels = prev } }.disabled(undo.isEmpty)
                        Spacer()
                        Button("重新拉花") { snapshot(); pixels = FoamSurface.crema }
                        Spacer()
                        Button(canRestore ? "用默认拉花" : "自动拉花") { apply(original); dismiss() }
                    }.font(.subheadline)
                }.padding(18).frostPanel(25).disabled(playing)
            }.padding(20).foregroundStyle(C.ink)
        }.scrollDisabled(point != nil || heldHigh)
            .onReceive(Timer.publish(every: 0.055, on: .main, in: .common).autoconnect()) { now in
                if playing { advance() } else if let point, activeTool == 0, now.timeIntervalSince(lastPour) >= 0.05 { paint(point) }
            }
    }
}
