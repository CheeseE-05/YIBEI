import Foundation
import SwiftUI

private enum BeanFilter: String, CaseIterable, Identifiable, Equatable {
    case all, active, resting, frozen

    var id: String { rawValue }

    var label: String {
        switch self {
        case .all: return "全部"
        case .active: return "冲煮中"
        case .resting: return "养豆中"
        case .frozen: return "冷冻"
        }
    }
}

struct BeansView: View {
    @EnvironmentObject private var store: AppStore
    let onAddBean: () -> Void
    let onOpenBean: (String) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var filter: BeanFilter = .all

    private var filtered: [Bean] {
        store.recentBeans.filter { bean in
            switch filter {
            case .all: return true
            case .active: return bean.status == .active
            case .resting: return bean.status == .resting
            case .frozen: return bean.status == .frozen
            }
        }
    }

    var body: some View {
        AdaptivePage(maxWidth: 690) {
            VStack(alignment: .leading, spacing: 15) {
                header.floatIn(0, lift: 12)
                chips.floatIn(1)
                if store.data.beans.isEmpty {
                    EmptyState(
                        title: "收下第一支豆子",
                        message: "拍一张豆袋照片，自动把背景去掉。豆名、烘焙度、风味和克重，都可以慢慢补。",
                        actionTitle: "添加豆子",
                        action: onAddBean
                    )
                    .frostPanel(27)
                } else if filtered.isEmpty {
                    EmptyState(
                        title: "这里暂时没有豆子",
                        message: "换一个筛选条件，或者再收一支新豆。",
                        actionTitle: "添加豆子",
                        action: onAddBean
                    )
                    .frostPanel(27)
                } else {
                    LazyVStack(spacing: 15) {
                        ForEach(Array(filtered.enumerated()), id: \.element.id) { index, bean in
                            Button {
                                onOpenBean(bean.id)
                            } label: {
                                BeanShelfCard(bean: bean)
                            }
                            .buttonStyle(.plain).floatIn(2 + index, from: 0.35, lift: 34)
                                .transition(.opacity.combined(with: .scale(scale: 0.94)))
                        }
                    }
                    note.floatIn(5)
                }
            }
            .padding(.top, 12).animation(reduceMotion ? nil : .spring(duration: 0.36, bounce: 0.08), value: filter)
        }
    }

    private var header: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 5) {
                Text("豆仓")
                    .font(.display(30))
                    .foregroundStyle(C.ink)
                inventoryLine
            }
            Spacer()
            Button(action: onAddBean) {
                Label("添加", systemImage: "plus").font(.system(size: 14, weight: .semibold))
                    .padding(.horizontal, 16).frame(height: 41).actionCapsule()
            }
            .buttonStyle(.plain)
            .accessibilityLabel("添加豆子")
        }
    }

    private var inventoryLine: some View {
        Text("共 \(store.data.beans.count) 支咖啡豆  ·  剩余 \(formatGrams(store.data.totalRemaining))")
            .font(.system(size: 14)).foregroundStyle(C.inkSoft)
    }

    private var chips: some View {
        Picker("咖啡豆状态", selection: $filter) {
            ForEach(BeanFilter.allCases) { item in
                Text(item.label).tag(item)
            }
        }.pickerStyle(.segmented)
    }

    private var note: some View {
        HStack(spacing: 9) {
            Circle().fill(C.lime).frame(width: 6, height: 6)
            Text("照片会自动抠图。轻点咖啡豆，调整余量、切换状态和查看记录。")
                .font(.system(size: 11.5))
                .foregroundStyle(C.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 13)
        .frame(maxWidth: .infinity, alignment: .leading)
        .frostPanel(18)
    }
}

private struct BeanShelfCard: View {
    let bean: Bean

    var body: some View {
        HStack(spacing: 14) {
            BeanArtwork(bean: bean, showStatus: false, bare: true)
                .frame(width: 92,height: 135).rotationEffect(.degrees(-7))
                .shadow(color: .black.opacity(0.11), radius: 8, x:3,y:7)
            VStack(alignment: .leading,spacing: 6) {
                HStack {
                    StatusPill(status:bean.status)
                    Spacer(minLength:2)
                    Text("第 \(bean.ageDays) 天").font(.mono(11))
                }
                Text(bean.name).font(.display(18)).tracking(-0.4).foregroundStyle(C.ink).lineLimit(2)
                Text("\(originFlag(bean.origin)) \(bean.displayOrigin) · \(bean.roast.label)")
                Text("\(bean.roaster.isEmpty ? "未记录烘焙商" : bean.roaster) · \(bean.process)")
                HStack(alignment:.lastTextBaseline,spacing:4) {
                    Text(formatGrams(bean.remainingGrams)).font(.mono(19, weight:.semibold)).foregroundStyle(C.ink)
                    Text("/ \(formatGrams(bean.totalGrams))")
                    Spacer(minLength:0)
                    Image(systemName:"arrow.up.right").font(.system(size:12,weight:.medium))
                }.lineLimit(1).minimumScaleFactor(0.65)
                ProgressBar(value:bean.remainingRatio,tint:C.limeDeep,height:5)
            }.font(.system(size:12)).foregroundStyle(C.inkSoft)
        }.padding(17).frostPanel(27,color:bean.roast.paperTone).contentShape(Rectangle())
    }
}

struct StockGauge: View {
    let ratio: Double
    var body: some View {
        Canvas { context, size in
            let step = size.width / 30
            for i in 0..<30 {
                let height = size.height * (i % 5 == 0 ? 1 : 0.64)
                let rect = CGRect(x: CGFloat(i)*step, y: (size.height-height)/2, width: step*0.56, height: height)
                context.fill(Path(roundedRect: rect, cornerRadius: step/3), with: .color(Double(i) < ratio * 30 ? C.lime : C.ink.opacity(0.15)))
            }
        }.frame(height: 18)
    }
}
