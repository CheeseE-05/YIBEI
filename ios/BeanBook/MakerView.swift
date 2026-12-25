import Foundation
import SwiftUI

struct MakerView: View {
    @Namespace private var sheetMotion
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss

    @State private var artOpen = false
    @State private var doseOpen = false
    @State private var doseText = ""
    var flight: Namespace.ID? = nil
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    let onOpenRecipe: (String) -> Void
    let onEditSaved: (String) -> Void
    let onEditCancelled: () -> Void

    @State private var showBeanPicker = false
    @State private var showCustom = false
    @State private var showSave = false
    @State private var savedCup: String?
    @State private var showClear = false
    @State private var showCapacity = false
    @State private var editingLayer: LayerIndex?
    @State private var pourTimer: Timer?
    @State private var pouringID: String?
    @State private var departingCup: MakerDraft?

    // Keep the outgoing view independent of the next tab's empty draft.
    private var displayedCup: MakerDraft { departingCup ?? store.draft }
    private var selectedBean: Bean? { store.bean(displayedCup.beanId) }
    private var isEditingRecipe: Bool { displayedCup.mode == .edit }

    private func leaveWorkbench() {
        guard departingCup == nil else { return }
        stopPouring()
        if store.draft.mode == .menu || store.draft.mode == .edit {
            departingCup = store.draft
            onEditCancelled()
            store.cancelEditingRecipe()
        } else {
            withAnimation(reduceMotion ? nil : .spring(duration: 0.36, bounce: 0.06)) {
                store.startCup(.choose)
            }
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            topBar.floatIn(0, lift: 12)
            GeometryReader { space in
                let compact = space.size.height < 510
                VStack(spacing: compact ? 5 : 10) {
                    bench
                    layerStrip.floatIn(2)
                    beanRow.floatIn(3)
                    ingredientTray.floatIn(4, lift: 37)
                }.frame(width: space.size.width, height: space.size.height)
            }
        }
        .padding(.bottom, displayedCup.mode == .menu ? 10 : 79)
        .background(PaperBackground())
        .alert("每杯用豆量 · g", isPresented: $doseOpen) {
            TextField("克数", text: $doseText).keyboardType(.numberPad)
            Button("取消", role: .cancel) {}
            Button("确定") { if let n = Int(doseText) { store.draft.dose = n } }
                .disabled(!(1...999).contains(Int(doseText) ?? 0))
        } message: {
            if let bean = selectedBean {
                Text(bean.status == .frozen ? "每袋 \(bean.bagSize) g，制作时按整袋扣库。" : "可填写 1 至 999 克。")
            }
        }
        .sheet(isPresented: $artOpen) {
            LatteStudio(initial: store.draft.artwork, original: store.draft.source?.latteArt,
                        canRestore: store.draft.source != nil) { store.draft.latteArt = $0 }
                .brewSheet(.fraction(0.86)).sheetZoom("art", in: sheetMotion)
        }
        .onDisappear { stopPouring() }
        .sheet(isPresented: $showCapacity) {
            CapacitySheet(draft: store.draft, editing: isEditingRecipe) { grams, glass in
                store.setCup(grams, glass: glass)
                showCapacity = false
            }.brewSheet(.height(528)).sheetZoom("cup", in: sheetMotion)
        }
        .sheet(isPresented: $showBeanPicker) {
            BeanPickerSheet(selected: store.draft.beanId) { id in
                store.selectBean(id)
                showBeanPicker = false
            }
            .environmentObject(store)
            .brewSheet(.medium).sheetZoom("bean", in: sheetMotion)
        }
        .sheet(isPresented: $showCustom) {
            CustomIngredientSheet()
                .environmentObject(store)
                .brewSheet(.fraction(0.76)).sheetZoom("custom", in: sheetMotion)
        }
        .sheet(isPresented: $showSave, onDismiss: {
            guard let id = savedCup else { return }
            savedCup = nil
            store.startCup(.choose)
            onOpenRecipe(id)
        }) {
            SaveCupSheet(
                editingRecipe: store.editingRecipe, source: store.draft.source, dose: store.draft.dose,
                suggestedName: store.suggestedRecipeName(),
                initialBeanId: store.draft.beanId,
                totalGrams: store.draft.totalGrams,
                layerCount: store.draft.layers.count
            ) { id, wasEditing in
                showSave = false
                if wasEditing {
                    store.editingRecipeID = nil
                    onEditSaved(id)
                } else if store.draft.mode == .brew || store.draft.mode == .both {
                    savedCup = id
                } else {
                    onOpenRecipe(id)
                }
            }
            .environmentObject(store)
            .brewSheet(.fraction(0.83)).sheetZoom("save", in: sheetMotion)
        }
        .sheet(item: $editingLayer) { item in
            let index = item.id
            if store.draft.layers.indices.contains(index) {
                let layer = store.draft.layers[index]
                LayerEditSheet(
                    layer: layer,
                    maxGrams: layer.grams + store.draft.remaining
                ) { grams in
                    store.editLayer(index: index, grams: grams)
                    editingLayer = nil
                } onRemove: {
                    store.removeLayer(index: index)
                    editingLayer = nil
                }
                .brewSheet(.medium).sheetZoom("layer-\(index)", in: sheetMotion)
            }
        }
        .alert("倒掉这一杯？", isPresented: $showClear) {
            Button("倒掉", role: .destructive) { store.clearCup() }
            Button("再留一下", role: .cancel) {}
        } message: {
            Text(
                isEditingRecipe
                    ? "只清空正在编辑的这一杯；原配方要等「保存修改」后才会变。"
                    : "杯里的层次会清空，豆子和材料不会受影响。"
            )
        }
        .toolbar(.hidden, for: .navigationBar)
        .task { await CupPreviews.prepare() }
        .onAppear {
            departingCup = nil
            runDebugEditActionsIfNeeded()
        }
    }

    /// 截图脚本用：编辑态下自动打开「保存修改」弹窗或自动点「取消编辑」，
    /// 走的都是真实按钮对应的代码路径，便于在模拟器里稳定截图验证。只在 Debug 构建生效。
    private func runDebugEditActionsIfNeeded() {
        #if DEBUG
        let arguments = ProcessInfo.processInfo.arguments
        if let index = arguments.firstIndex(of: "-uiTestCapacityGrams"), arguments.indices.contains(index + 1),
           let size = Int(arguments[index + 1]) {
            let glass = arguments.compactMap(GlassStyle.init(rawValue:)).first ?? store.draft.glass
            store.setCup(size, glass: glass)
        }
        if arguments.contains("-uiTestCupSize") { showCapacity = true }
        guard isEditingRecipe else { return }
        if DebugEditFlow.shouldShowSaveSheet {
            Task { @MainActor in
                try? await Task.sleep(nanoseconds: 1_200_000_000)
                if store.isEditingRecipe && !showSave { showSave = true }
            }
        }
        if let delay = DebugEditFlow.autoCancelAfter {
            Task { @MainActor in
                try? await Task.sleep(nanoseconds: UInt64(delay * 1_000_000_000))
                guard store.editingRecipeID != nil else { return }
                leaveWorkbench()
            }
        }
        #endif
    }

    private var topBar: some View {
        let draft = displayedCup
        let adding = draft.mode == .menu
        let editing = isEditingRecipe
        let ready = !draft.layers.isEmpty
        let note = adding ? "仅存配方，不扣库存" :
            draft.mode == .both ? "记录并加入菜单" : (draft.source?.name ?? "")
        return VStack(spacing: 14) {
            HStack(spacing: 14) {
                Text(adding ? "新增菜单" : editing ? "编辑配方" : "调一杯")
                    .font(.display(26)).layoutPriority(1)
                Spacer(minLength: 0)
                Text(note).font(.system(size: 13)).foregroundStyle(C.inkSoft).truncationMode(.middle)
            }.lineLimit(1)
            GeometryReader { geo in
                let edge = (geo.size.width - 24) / 3.65
                HStack(spacing: 12) {
                    Button(action: leaveWorkbench) {
                        Text(adding || editing ? "取消" : "重选").frame(width: edge, height: 48).glassButton()
                    }
                    Button {
                        stopPouring()
                        showCapacity = true
                    } label: {
                        HStack(spacing: 5) {
                            Text("\(draft.glass.title) \(String(draft.capacity))g").font(.system(size: 13, weight: .medium))
                            Image(systemName: "chevron.down").font(.system(size: 9, weight: .bold))
                        }.frame(maxWidth: .infinity).frame(height: 48).glassButton()
                    }.sheetAnchor("cup", in: sheetMotion).accessibilityHint("选择杯型与容量")
                    Button { stopPouring(); showSave = true } label: {
                        Text(adding || editing ? "保存" : "记录").frame(width: edge, height: 48).actionCapsule(active: ready)
                    }.sheetAnchor("save", in: sheetMotion).disabled(!ready)
                }.buttonStyle(.plain).font(.system(size: 14, weight: .semibold)).lineLimit(1).minimumScaleFactor(0.75)
            }.frame(height: 48)
        }.padding(.horizontal, 20).padding(.vertical, 12).foregroundStyle(C.ink)
    }

    private var beanRow: some View {
        HStack(spacing: 12) {
            Button { showBeanPicker = true } label: {
                HStack(spacing: 8) {
                    if let bean = selectedBean {
                        BeanArtwork(bean: bean, showStatus: false, corner: 5, bare: true).frame(width: 34,height: 40)
                    } else { Image(decorative: "beans_2").resizable().scaledToFit().frame(width: 34,height: 40) }
                    VStack(alignment: .leading, spacing: 1) {
                        Text(selectedBean?.name ?? "选择咖啡豆").font(.system(size: 14, weight: .medium)).lineLimit(1)
                        if let bean = selectedBean {
                            Text("余 \(formatGrams(bean.remainingGrams))" + (bean.status == .frozen ? " · \(bean.bagSize)g / 袋" : ""))
                                .font(.caption2).foregroundStyle(C.muted)
                        }
                    }
                    Spacer(minLength: 2)
                    Image(systemName: "chevron.down").font(.caption)
                }.padding(.horizontal, 13).frame(height: 48).glassButton()
            }.sheetAnchor("bean", in: sheetMotion).accessibilityLabel("选择咖啡豆")
            if selectedBean != nil {
                Button { doseText = String(store.draft.dose); doseOpen = true } label: {
                    Text("\(displayedCup.dose) g  ✎").font(.mono(14)).frame(width: 94, height: 48).glassButton()
                }.accessibilityLabel("每杯用豆量").accessibilityValue("\(displayedCup.dose) 克")
            }
        }.buttonStyle(.plain).foregroundStyle(C.ink).padding(.horizontal, 20)
    }

    private var bench: some View {
        GeometryReader { geo in
            let w = geo.size.width
            let h = geo.size.height
            let compact = h < 227
            let draft = displayedCup
            ZStack {
                CupCanvasView(layers: draft.layers, mixed: draft.stirred, capacity: draft.capacity, glass: draft.glass, art: draft.artwork)
                    .cupFlight(draft.source?.id, namespace: flight, source: false)
                    .cupPulse(trigger: draft.glass.rawValue + String(draft.stirred) + String(draft.layers.count))
                    .frame(width: max(0,w - (draft.glass == .latte ? 192 : 168)), height: min(330,h))
                    .shadow(color: .black.opacity(0.15),radius: 10,y: 10).offset(x:14)
                    .accessibilityHidden(true)
                HStack {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("净重 / g").font(.system(size: 12)).foregroundStyle(C.inkSoft)
                        Text(String(draft.totalGrams)).font(.mono(40,weight:.semibold))
                            .contentTransition(.numericText()).animation(reduceMotion ? nil : .easeOut(duration: 0.16), value: draft.totalGrams).lineLimit(1).minimumScaleFactor(0.55)
                        ProgressBar(value: Double(draft.totalGrams)/Double(max(draft.capacity,1)),tint:C.limeDeep,height:5)
                        Text(draft.remaining == 0 ? "已满" : "可加 \(String(draft.remaining))g")
                            .font(.mono(11)).foregroundStyle(C.inkSoft).lineLimit(1).minimumScaleFactor(0.7)
                    }.frame(width: min(86,w*0.216),alignment:.leading)
                    Spacer()
                    VStack(spacing: compact ? 0 : 10) {
                        tool("arrow.uturn.backward", "撤销", compact) { store.undoLayer() }
                        tool("arrow.triangle.2.circlepath", draft.stirred ? "分层" : "搅拌", compact) { store.toggleStir() }
                        tool("trash", "清空", compact) { if !draft.layers.isEmpty { showClear = true } }.disabled(draft.layers.isEmpty)
                    }.padding(5).liquidGlassSurface(in: Capsule(), interactive: true).floatIn(2, from: 1)
                }.padding(.horizontal,20)
            }.frame(width:w,height:h).foregroundStyle(C.ink)
        }
    }

    private var layerStrip: some View {
        let layers = displayedCup.layers
        return HStack(spacing: 12) {
            Text("\(layers.count) 层").font(.mono(13,weight:.semibold)).foregroundStyle(C.ink)
            if layers.isEmpty {
                Text("按住原料倒入，轻点分层可调克重").font(.system(size:12)).foregroundStyle(C.inkSoft)
                Spacer(minLength: 0)
            } else {
                ScrollView(.horizontal,showsIndicators:false) {
                    HStack(spacing: 8) {
                        ForEach(Array(layers.indices).reversed(), id: \.self) { index in
                            let layer = layers[index]
                            Button { editingLayer = LayerIndex(id: index) } label: {
                                HStack(spacing: 6) {
                                    Circle().fill(Color(hex: layer.colorHex)).frame(width:10,height:10)
                                    Text(layer.name).font(.system(size:13))
                                    Text("\(layer.grams)g").font(.mono(12,weight:.semibold))
                                }.foregroundStyle(C.ink).padding(.horizontal,12).frame(height:38)
                                    .liquidGlassSurface(in: Capsule(),interactive:true)
                            }.buttonStyle(.plain).sheetAnchor("layer-\(index)", in: sheetMotion).accessibilityHint("调整克重或删除这层")
                        }
                    }
                }.scrollClipDisabled()
            }
        }.frame(height:44).padding(.horizontal,20)
    }

    private func tool(_ icon: String, _ title: String, _ compact: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing:4) {
                Image(systemName:icon).font(.system(size:16,weight:.medium))
                if !compact { Text(title).font(.system(size:10)) }
            }.frame(width:44,height:compact ? 42 : 51).contentShape(Capsule())
        }.buttonStyle(.plain).foregroundStyle(C.ink).accessibilityLabel(title)
    }

    private var ingredientTray: some View {
        VStack(spacing: 8) {
            HStack(spacing: 9) {
                Text("原料").font(.display(20)).foregroundStyle(C.ink)
                if displayedCup.canDraw {
                    Spacer(minLength: 0)
                    Button { stopPouring(); artOpen = true } label: {
                        Text("手动拉花").frame(width: 94, height: 40).glassButton()
                    }.buttonStyle(.plain).sheetAnchor("art", in: sheetMotion)
                } else {
                    Text("按住倒入，松手即停").font(.system(size: 11)).foregroundStyle(C.muted).lineLimit(1)
                    Spacer(minLength: 0)
                }
                Button { showCustom = true } label: {
                    Text("＋ 自定义").frame(width: 94, height: 40).glassButton()
                }.buttonStyle(.plain).sheetAnchor("custom", in: sheetMotion)
            }.font(.system(size: 14, weight: .medium)).foregroundStyle(C.ink).padding(.horizontal, 20)
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHGrid(rows: Array(repeating: GridItem(.fixed(94), spacing: 7), count: 1), spacing: 8) {
                    ForEach(store.allIngredients) { spec in
                        IngredientCard(spec: spec, onStart: { startPouring(spec) }, onEnd: { stopPouring() })
                    }
                    Button { showCustom = true } label: {
                        Text("＋ 新原料").font(.system(size: 12)).frame(width: 80,height: 94).foregroundStyle(C.forest)
                            .frostPanel(20, color: C.limeSoft)
                    }.buttonStyle(.plain)
                }.padding(.horizontal, 20)
            }.frame(height: 94).scrollClipDisabled()
        }.padding(.vertical, 6)
    }

    private func startPouring(_ spec: IngredientSpec) {
        stopPouring()
        haptic()
        pouringID = spec.id
        _ = store.pour(spec, requested: max(spec.rate / 2, 8))
        let timer = Timer.scheduledTimer(withTimeInterval: 0.12, repeats: true) { _ in
            Task { @MainActor in
                guard pouringID == spec.id else { return }
                if store.pour(spec, requested: max(spec.rate / 12, 2)) == 0 {
                    stopPouring()
                }
            }
        }
        RunLoop.main.add(timer, forMode: .common)
        pourTimer = timer
    }

    private func stopPouring() {
        pourTimer?.invalidate()
        pourTimer = nil
        pouringID = nil
    }
}

private struct IngredientCard: View {
    let spec: IngredientSpec
    let onStart: () -> Void
    let onEnd: () -> Void

    @State private var pressing = false
    @State private var pouring = false

    var body: some View {
        VStack(spacing: 2) {
            if spec.isCustom {
                Image(systemName: "drop.fill").font(.system(size: 29)).foregroundStyle(Color(hex: spec.colorHex).gradient).frame(height: 48)
            } else {
                Image(decorative: "pour_\(spec.id)").resizable().scaledToFit().frame(width: 48, height: 48)
            }
            Text(spec.name).font(.system(size: 13,weight: .medium)).foregroundStyle(C.ink).lineLimit(1)
            Text(spec.isCustom ? "自定义" : "约\(spec.rate)g/s").font(.mono(10)).foregroundStyle(C.muted)
        }
        .frame(width: 80,height: 94)
        .frostPanel(20, color: pressing ? C.limeSoft : C.card)
        .contentShape(RoundedRectangle(cornerRadius: 19))
        .scaleEffect(pressing ? 0.94 : 1)
        .animation(.easeOut(duration: 0.12), value: pressing)
        // 注意：之前「长按 + DragGesture(minimumDistance: 0)」会把横向滑动手势吃掉，
        // 导致原料托盘无法左右滚动。这里改为纯长按手势：
        //  - 长按成功后开始倒入；松手（或手势失败）即停止；
        //  - 手指移动超过 maximumDistance 时长按失败，ScrollView 可以正常接管横向滑动。
        .onLongPressGesture(minimumDuration: 0.18, maximumDistance: 22) {
            pouring = true
            onStart()
        } onPressingChanged: { isPressing in
            if isPressing {
                pressing = true
            } else {
                pressing = false
                if pouring {
                    pouring = false
                    onEnd()
                }
            }
        }
        .accessibilityLabel("按住倒入\(spec.name)")
    }
}

private struct BeanPickerSheet: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    let selected: String?
    let onSelect: (String?) -> Void

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("这杯用了什么豆？")
                        .font(.system(size: 22, weight: .semibold))
                    Text("保存菜单不会扣豆，确认制作记录时才会扣减库存。")
                        .font(.system(size: 12))
                        .foregroundStyle(C.muted)

                    SmallChoiceButton(title: "不记豆子", selected: selected == nil) {
                        onSelect(nil)
                        dismiss()
                    }

                    ForEach(store.recentBeans) { bean in
                        Button {
                            onSelect(bean.id)
                            dismiss()
                        } label: {
                            HStack(spacing: 11) {
                                BeanArtwork(bean: bean, showStatus: false)
                                    .frame(width: 58, height: 58)
                                VStack(alignment: .leading, spacing: 3) {
                                    Text(bean.name)
                                        .font(.system(size: 14, weight: .medium))
                                        .foregroundStyle(C.ink)
                                    Text("\(bean.origin) · \(bean.roast.label) · 第\(bean.ageDays)天")
                                        .font(.system(size: 10.5))
                                        .foregroundStyle(C.muted)
                                }
                                Spacer()
                                Text(formatGrams(bean.remainingGrams))
                                    .font(.system(size: 11.5, weight: .medium))
                                    .foregroundStyle(C.forest)
                                if selected == bean.id {
                                    Image(systemName: "checkmark")
                                        .font(.system(size: 12, weight: .semibold))
                                        .foregroundStyle(C.forest)
                                }
                            }
                            .padding(9)
                            .frostPanel(19, color: selected == bean.id ? C.limeSoft : C.card)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(20)
            }
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("关闭") { dismiss() }
                        .foregroundStyle(C.ink)
                }
            }
        }
    }
}

private struct CustomIngredientSheet: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var color = palette[0]
    @State private var kind: IngredientKind = .liquid

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Text("自定义原料")
                        .font(.system(size: 24, weight: .semibold))
                    Text("给它一个名字和颜色。倒法、克数调整、保存方式，都和托盘里的材料一样。")
                        .font(.system(size: 12))
                        .foregroundStyle(C.muted)
                    HStack(spacing: 12) {
                        ZStack {
                            Circle().fill(Color(hex: color)).frame(width: 54, height: 54)
                            Image(systemName: "drop")
                                .font(.system(size: 18))
                                .foregroundStyle(.white.opacity(0.45))
                        }
                        BrewTextField(label: "材料名", placeholder: "如 海盐奶盖 / 自制桂花蜜", text: $name, limit: 14)
                    }
                    Overline(text: "选择成品色")
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 8), spacing: 9) {
                        ForEach(palette, id: \.self) { hex in
                            Button {
                                color = hex
                            } label: {
                                ZStack {
                                    Circle().fill(Color(hex: hex)).frame(width: 36, height: 36)
                                    if color == hex {
                                        Image(systemName: "checkmark")
                                            .font(.system(size: 12, weight: .bold))
                                            .foregroundStyle(.white)
                                    }
                                }
                                .overlay(Circle().stroke(color == hex ? C.ink : C.lineSoft, lineWidth: color == hex ? 2 : 1))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    Overline(text: "质地")
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 64), spacing: 7)], alignment: .leading, spacing: 7) {
                        ForEach(IngredientKind.allCases) { item in
                            SmallChoiceButton(title: item.label, selected: kind == item) {
                                kind = item
                            }
                        }
                    }
                    if !store.data.customIngredients.isEmpty {
                        Overline(text: "已有的自定义材料")
                        ForEach(store.data.customIngredients) { item in
                            HStack {
                                Circle().fill(Color(hex: item.colorHex)).frame(width: 14, height: 14)
                                Text(item.name).font(.system(size: 13)).foregroundStyle(C.inkSoft)
                                Spacer()
                                Button {
                                    store.deleteCustomIngredient(item.id)
                                } label: {
                                    Image(systemName: "xmark")
                                        .font(.system(size: 10, weight: .semibold))
                                        .foregroundStyle(C.muted)
                                        .frame(width: 30, height: 30)
                                        .background(C.paperSoft)
                                        .clipShape(Circle())
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                    PrimaryActionButton(title: "加入托盘", enabled: !name.trimmingCharacters(in: .whitespaces).isEmpty) {
                        store.addCustomIngredient(name: name, colorHex: color, kind: kind)
                        dismiss()
                    }
                    .padding(.top, 6)
                }
                .padding(20)
                .padding(.bottom, 30)
            }
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("关闭") { dismiss() }.foregroundStyle(C.ink)
                }
            }
        }
    }
}

private struct SaveCupSheet: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss

    let editingRecipe: Recipe?
    let suggestedName: String
    let initialBeanId: String?
    let totalGrams: Int
    let layerCount: Int
    let onSaved: (String, Bool) -> Void

    @State private var name: String
    @State private var beanId: String?
    @State private var rating: Int
    @State private var mouthfeel: String
    @State private var sweetness: String
    @State private var gramsText: String
    @State private var priceText: String
    @State private var notes: String
    @State private var saving = false
    @State private var error: String?

    init(
        editingRecipe: Recipe?, source: Recipe?, dose: Int,
        suggestedName: String,
        initialBeanId: String?,
        totalGrams: Int,
        layerCount: Int,
        onSaved: @escaping (String, Bool) -> Void
    ) {
        self.editingRecipe = editingRecipe
        self.suggestedName = suggestedName
        self.initialBeanId = initialBeanId
        self.totalGrams = totalGrams
        self.layerCount = layerCount
        self.onSaved = onSaved
        _name = State(initialValue: source?.name ?? suggestedName)
        _beanId = State(initialValue: initialBeanId)
        _rating = State(initialValue: source?.rating ?? 4)
        _mouthfeel = State(initialValue: source?.mouthfeel ?? "均衡")
        _sweetness = State(initialValue: source?.sweetness ?? "甜感适中")
        _gramsText = State(initialValue: String(dose))
        _priceText = State(initialValue: source?.price.map { "\($0)" } ?? "")
        _notes = State(initialValue: source?.notes ?? "")
    }

    private var selectedBean: Bean? { store.bean(beanId) }
    private var isEditing: Bool { editingRecipe != nil }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                RoundIconButton(systemName: "xmark", accessibilityLabel: "取消", size: 44) { dismiss() }
                Spacer()
                Button { save() } label: {
                    Text(saving ? "正在保存…" : (isEditing ? "保存修改" :
                        store.draft.mode == .menu ? "存入菜单" : store.draft.mode == .both ? "记录并加入菜单" : "确认记录"))
                        .font(.system(size: 14, weight: .semibold))
                        .padding(.horizontal, 18).frame(height: 44)
                        .actionCapsule(active: canSave)
                }.buttonStyle(.plain).disabled(!canSave)
            }.padding(.horizontal, 20).padding(.top, 16).padding(.bottom, 4)
            if let doseError { Text(doseError).font(.caption).foregroundStyle(C.roseDeep).padding(.horizontal, 16) }
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    HStack {
                        VStack(alignment: .leading, spacing: 3) {
                            Text("\(totalGrams) g  ·  \(layerCount) 层").font(.mono(12)).foregroundStyle(C.inkSoft)
                            Text(isEditing ? "编辑配方" : store.draft.mode == .menu ? "菜单配方" : "记录这一杯")
                                .font(.system(size: 22, weight: .semibold))
                        }
                        Spacer()
                        MiniCupView(layers: store.draft.layers, mixed: store.draft.stirred, capacity: store.draft.capacity, glass: store.draft.glass, art: store.draft.artwork)
                            .padding(8)
                            .frame(width: 76, height: 76)
                    }.padding(.horizontal, 4).padding(.vertical, 6)
                    if isEditing, let editingRecipe {
                        Text("保存后会更新「\(editingRecipe.name)」，杯数和库存不变。")
                            .font(.system(size: 11))
                            .foregroundStyle(C.muted)
                            .lineSpacing(2)
                    }
                    VStack(alignment: .leading, spacing: 10) {
                    BrewTextField(label: "配方名称", placeholder: "给这一杯起个名字", text: $name, limit: 30)
                    Menu {
                        Button("不记豆子") { beanId = nil }
                        ForEach(store.data.beans) { bean in
                            Button(bean.name) {
                                beanId = bean.id
                                if (Int(gramsText) ?? 0) <= 0 { gramsText = "15" }
                            }
                        }
                    } label: {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("用豆").font(.mono(9)).foregroundStyle(C.muted)
                                Text(selectedBean?.name ?? "不记豆子")
                                    .font(.system(size: 14))
                                    .foregroundStyle(C.ink)
                            }
                            Spacer()
                            Image(systemName: "chevron.right").font(.system(size: 11)).foregroundStyle(C.muted)
                        }
                        .padding(14)
                        .lensWell(17, color: C.paperSoft)
                    }
                    }.padding(12).frostPanel(25)

                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("给这杯打个分").font(.system(size: 13, weight: .medium)).foregroundStyle(C.inkSoft)
                            Text(ratingText).font(.system(size: 10.5)).foregroundStyle(C.muted)
                        }
                        Spacer()
                        HStack(spacing: 7) {
                            ForEach(1...5, id: \.self) { value in
                                Button {
                                    rating = value
                                } label: {
                                    Image(systemName: value <= rating ? "leaf.fill" : "leaf")
                                        .font(.system(size: 15))
                                        .foregroundStyle(value <= rating ? C.ink : C.line)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                    Text("口感").font(.system(size: 13, weight: .medium)).foregroundStyle(C.inkSoft)
                    Picker("口感", selection: $mouthfeel) {
                        ForEach(["清爽", "均衡", "浓郁"], id: \.self) { Text($0).tag($0) }
                    }.pickerStyle(.segmented)
                    Text("甜度").font(.system(size: 13, weight: .medium)).foregroundStyle(C.inkSoft)
                    Picker("甜度", selection: $sweetness) {
                        ForEach(["微甜", "甜感适中", "明显偏甜"], id: \.self) { Text($0).tag($0) }
                    }.pickerStyle(.segmented)
                    if let selectedBean {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("用豆克数").font(.system(size: 13, weight: .medium)).foregroundStyle(C.inkSoft)
                                Text(doseNote(selectedBean))
                                .font(.system(size: 10.5)).foregroundStyle(C.muted)
                            }
                            Spacer()
                            TextField("15", text: $gramsText)
                                .keyboardType(.numberPad)
                                .multilineTextAlignment(.trailing)
                                .font(.mono(16))
                                .frame(width: 68, height: 40)
                                .padding(.horizontal, 10)
                                .lensWell(12, color: C.paperSoft)
                        }
                    }
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("单杯价格").font(.system(size: 13, weight: .medium)).foregroundStyle(C.inkSoft)
                            Text(store.draft.mode == .brew ? "仅记在这一杯，不改菜单价格" : "可留空，用于配方和随杯卡")
                                .font(.system(size: 10.5)).foregroundStyle(C.muted)
                        }
                        Spacer()
                        HStack(spacing: 3) {
                            Text("¥").font(.mono(13)).foregroundStyle(C.muted)
                            TextField("未设置", text: $priceText)
                                .keyboardType(.numberPad)
                                .multilineTextAlignment(.trailing)
                                .font(.mono(15))
                        }
                        .frame(width: 96, height: 40)
                        .padding(.horizontal, 10)
                        .lensWell(12, color: C.paperSoft)
                    }
                    BrewTextEditor(label: "品鉴笔记", placeholder: "这一杯的香气、口感和下次想改的地方。", text: $notes)
                    if let error {
                        Text(error).font(.system(size: 11.5)).foregroundStyle(Color(hex: "B45B4A"))
                    }
                    HStack {
                        Text("\(totalGrams)g · \(layerCount) 层").font(.mono(9)).foregroundStyle(C.muted)
                        Spacer()
                        Text("配方存在本机").font(.mono(8)).foregroundStyle(C.mutedLight)
                    }
                }
                .padding(20)
                .padding(.bottom, 30)
            }
            .scrollDismissesKeyboard(.interactively)
        }
        .onAppear { runDebugAutoSaveIfNeeded() }
    }

    private var consumes: Bool { store.draft.mode == .both || store.draft.mode == .brew }
    private var doseError: String? {
        guard beanId != nil else { return nil }
        guard let bean = selectedBean else { return "这支豆子已移除，请重新选豆或选择不记豆子。" }
        guard let grams = Int(gramsText), (1...999).contains(grams) else { return "每杯用豆量请填写 1 至 999 克。" }
        return consumes && Double(grams) > bean.remainingGrams ? "豆子余量不足，请调整用量或换一支豆。" : nil
    }
    private func doseNote(_ bean: Bean) -> String {
        if !consumes { return "只保存配方参数，不扣库存" }
        let cost = bean.stockCost(Int(gramsText) ?? 0)
        return "剩余 \(formatGrams(bean.remainingGrams)) · " +
            (bean.status == .frozen ? "\(bean.bagSize)g / 袋 · " : "") + "扣库 \(formatGrams(cost))"
    }
    private var canSave: Bool { !saving && doseError == nil && !name.trimmingCharacters(in: .whitespaces).isEmpty }

    /// 截图脚本用：弹窗出现后自动改名字/笔记并调用与「保存修改」按钮相同的 save()。
    /// 只在 Debug 构建生效。
    private func runDebugAutoSaveIfNeeded() {
        #if DEBUG
        guard DebugEditFlow.autoSave, isEditing, let editingRecipe else { return }
        Task { @MainActor in
            try? await Task.sleep(nanoseconds: 1_000_000_000)
            guard !saving else { return }
            if let soda = store.allIngredients.first(where: { $0.id == "soda" }) {
                _ = store.pour(soda, requested: 10)
            }
            name = "\(editingRecipe.name) · 加满气泡"
            notes = editingRecipe.notes + " 编辑验证：再补 10g 气泡水，气泡感更足。"
            gramsText = "\(max(editingRecipe.beanGrams, 0))"
            save()
        }
        #endif
    }

    private var ratingText: String {
        switch rating {
        case 5: return "惊艳"
        case 4: return "很好喝"
        case 3: return "还不错"
        case 2: return "一般"
        default: return "再试试"
        }
    }

    private func save() {
        guard !saving else { return }
        let grams = selectedBean == nil ? 0 : Int(gramsText) ?? 0
        let price = Int(priceText)
        saving = true
        let saved: Recipe?
        if let editingRecipe {
            saved = store.updateRecipe(
                id: editingRecipe.id,
                name: name,
                beanId: beanId,
                rating: rating,
                notes: notes,
                mouthfeel: mouthfeel,
                sweetness: sweetness,
                beanGrams: grams,
                price: price
            )
        } else {
            saved = store.saveRecipe(
                name: name,
                beanId: beanId,
                rating: rating,
                notes: notes,
                mouthfeel: mouthfeel,
                sweetness: sweetness,
                beanGrams: grams,
                price: price,
                keepDraftUntilDismissal: consumes
            )
        }
        if let saved {
            onSaved(saved.id, isEditing)
            dismiss()
        } else {
            saving = false
            error = "保存失败，请检查配方、库存及存储空间后重试。"
        }
    }
}

private struct LayerEditSheet: View {
    @Environment(\.dismiss) private var dismiss
    let layer: RecipeLayer
    let maxGrams: Int
    let onApply: (Int) -> Void
    let onRemove: () -> Void
    @State private var grams: Double

    init(layer: RecipeLayer, maxGrams: Int, onApply: @escaping (Int) -> Void, onRemove: @escaping () -> Void) {
        self.layer = layer
        self.maxGrams = maxGrams
        self.onApply = onApply
        self.onRemove = onRemove
        _grams = State(initialValue: Double(min(max(layer.grams, 1), max(maxGrams, 1))))
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack {
                Circle().fill(Color(hex: layer.colorHex)).frame(width: 12, height: 12)
                Text(layer.name).font(.system(size: 22, weight: .semibold))
                Spacer()
                Text("\(Int(grams)) g").font(.mono(20))
            }
            Text("这层原料最多可用 \(maxGrams)g。")
                .font(.system(size: 11.5))
                .foregroundStyle(C.muted)
            if maxGrams > 1 {
                Slider(value: $grams, in: 1...Double(maxGrams), step: 1)
                    .tint(C.lime)
                HStack {
                    Text("1g").font(.mono(9)).foregroundStyle(C.muted)
                    Spacer()
                    Text("\(maxGrams)g").font(.mono(9)).foregroundStyle(C.muted)
                }
            }
            HStack(spacing: 8) {
                Button {
                    onRemove()
                    dismiss()
                } label: {
                    HStack(spacing: 6) {
                        Image(systemName: "trash").font(.system(size: 12))
                        Text("删除").font(.system(size: 13, weight: .medium))
                    }
                    .foregroundStyle(C.brown)
                    .padding(.horizontal, 15)
                    .frame(height: 48)
                    .liquidGlassSurface(in: Capsule(), interactive: true)
                }
                .buttonStyle(.plain)
                PrimaryActionButton(title: "完成") {
                    onApply(Int(grams))
                    dismiss()
                }
            }
        }
        .padding(20)
    }
}


private struct LayerIndex: Identifiable {
    let id: Int
}

private struct CapacitySheet: View {
    @Environment(\.dismiss) private var dismiss
    @State private var input: String
    @State private var glass: GlassStyle
    let draft: MakerDraft
    let editing: Bool
    let apply: (Int, GlassStyle) -> Void
    var filled: Int { draft.totalGrams }

    init(draft: MakerDraft, editing: Bool, apply: @escaping (Int, GlassStyle) -> Void) {
        _input = State(initialValue: String(draft.capacity))
        _glass = State(initialValue: draft.glass)
        self.draft = draft
        self.editing = editing
        self.apply = apply
    }

    private func option(_ style: GlassStyle, capacity: Int) -> some View {
        let selected = style == glass
        return Button { glass = style } label: {
            VStack(spacing: 3) {
                CupCanvasView(layers: draft.layers, mixed: draft.stirred, capacity: capacity, glass: style, isPreview: true)
                    .frame(height: 80)
                Text(style.title).font(.system(size: 13, weight: selected ? .semibold : .regular))
            }.padding(.vertical, 10).frame(maxWidth: .infinity)
            .frostPanel(19, color: selected ? C.limeSoft : C.card)
            .overlay(alignment: .topTrailing) {
                if selected {
                    Image(systemName: "checkmark.circle.fill").symbolRenderingMode(.palette)
                        .foregroundStyle(.white, C.limeDeep).font(.system(size: 18)).padding(5)
                }
            }
        }.buttonStyle(.plain).accessibilityAddTraits(selected ? .isSelected : [])
    }

    var body: some View {
        let grams = Int(input) ?? 0
        let valid = cupRange.contains(grams) && grams >= filled
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    Text("杯型与容量").font(.display(23))
                    Spacer()
                    RoundIconButton(systemName: "xmark", accessibilityLabel: "取消", size: 36) { dismiss() }
                }
                HStack(spacing: 8) {
                    ForEach(GlassStyle.allCases, id: \.self) { style in
                        option(style, capacity: valid ? grams : draft.capacity)
                    }
                }
                LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 3), spacing: 8) {
                    ForEach([180, 250, 350, 420, 500, 600], id: \.self) { value in
                        Button { input = String(value) } label: {
                            Text("\(value) g").font(.mono(16, weight: .semibold))
                                .frame(maxWidth: .infinity).frame(height: 43)
                                .foregroundStyle(value == grams ? C.paper : C.ink)
                                .liquidGlassSurface(in: Capsule(), tint: value == grams ? C.ink.opacity(0.9) : nil, interactive: true)
                        }.buttonStyle(.plain).disabled(value < filled).opacity(value < filled ? 0.32 : 1)
                    }
                }
                HStack {
                    Text("自定义").font(.system(size: 15))
                    TextField("30–2000", text: $input).keyboardType(.numberPad).multilineTextAlignment(.trailing)
                        .font(.mono(19, weight: .semibold)).onChange(of: input) { _, newValue in
                            input = String(newValue.filter { $0.isASCII && $0.isNumber }.prefix(5))
                        }
                    Text("g").foregroundStyle(C.muted)
                }.padding(.horizontal, 17).frame(height: 54).frostPanel(17)
                Text(!cupRange.contains(grams) ? "请输入 30 至 2000 克之间的整数。" : grams < filled ? "杯中已有 \(filled)g，请先减少原料。" : "杯中已有 \(filled)g，还可加 \(grams-filled)g。" + (editing ? "保存后仅更新此配方。" : "下次调配沿用此杯。"))
                    .font(.system(size: 12)).foregroundStyle(valid ? C.inkSoft : C.limeDeep).fixedSize(horizontal: false, vertical: true)
                PrimaryActionButton(title: "确定", enabled: valid) { if valid { apply(grams, glass) } }
            }.foregroundStyle(C.ink).padding(22)
        }
    }
}
