import Foundation
import SwiftUI
import UIKit

enum AppTab: String, CaseIterable, Identifiable, Equatable {
    case home, beans, maker, menu, stats

    var id: String { rawValue }

    var label: String {
        switch self {
        case .home: return "今天"
        case .beans: return "豆仓"
        case .maker: return "调一杯"
        case .menu: return "菜单"
        case .stats: return "统计"
        }
    }

    var symbol: String {
        switch self {
        case .home: return "house"
        case .beans: return "leaf"
        case .maker: return "cup.and.saucer"
        case .menu: return "book.closed"
        case .stats: return "chart.bar.xaxis"
        }
    }

}

enum Route: Hashable {
    case bean(String)
    case newBean
    case editBean(String)
    case recipe(String)
    case promoCard(String)
    case settings
    case history(Bool), beanStatus, manage, newMenu
}

extension AppTab {
    /// CI / 截图脚本专用：启动参数直达某一页，例如 `-uiTestTab beans`。
    /// 只在 Debug 构建中读取，Release 包行为不受影响。
    static var launchArgumentSelection: AppTab? {
        #if DEBUG
        let arguments = ProcessInfo.processInfo.arguments
        if let index = arguments.firstIndex(of: "-uiTestTab"), arguments.indices.contains(index + 1) {
            return AppTab(rawValue: arguments[index + 1].lowercased())
        }
        if let value = ProcessInfo.processInfo.environment["UI_TEST_TAB"] {
            return AppTab(rawValue: value.lowercased())
        }
        #endif
        return nil
    }

    /// CI / 截图脚本专用：自动轮流切换五个 tab（秒/次），用于录制导航栏切换动画验证视频。
    /// 例如 `-uiTestAutoCycle 1.6`。只在 Debug 构建中读取。
    static var launchArgumentAutoCycleInterval: Double? {
        #if DEBUG
        let arguments = ProcessInfo.processInfo.arguments
        if let index = arguments.firstIndex(of: "-uiTestAutoCycle"),
           arguments.indices.contains(index + 1),
           let value = Double(arguments[index + 1]),
           value > 0 {
            return value
        }
        #endif
        return nil
    }
}

extension Route {
    /// CI / 截图脚本专用：启动后自动打开某个二级页面，便于对详情页做 UI 冒烟截图。
    /// 例如 `-uiTestTab beans -uiTestRoute bean`（豆子详情页）。只在 Debug 构建中读取。
    static var launchArgumentValue: String? {
        #if DEBUG
        let arguments = ProcessInfo.processInfo.arguments
        if let index = arguments.firstIndex(of: "-uiTestRoute"), arguments.indices.contains(index + 1) {
            return arguments[index + 1].lowercased()
        }
        if let value = ProcessInfo.processInfo.environment["UI_TEST_ROUTE"] {
            return value.lowercased()
        }
        #endif
        return nil
    }
}

/// CI / 截图脚本专用：进入「编辑配方」流程，便于在模拟器里稳定截到编辑态与保存/取消后的页面。
/// 只在 Debug 构建中读取：
///   -uiTestEditRecipe                   启动后把最近一杯载入编辑态，并切到「调一杯」；
///   -uiTestEditShowSaveSheet            编辑态自动打开「保存修改」弹窗（验证预填与按钮文案）；
///   -uiTestEditAutoSave                 弹窗里自动改名字/笔记并调用与保存按钮相同的保存逻辑；
///   -uiTestEditCancelAfter 2            编辑态等待 2 秒后点「取消编辑」（验证原配方不受影响）。
enum DebugEditFlow {
    static var shouldBegin: Bool { hasFlag("-uiTestEditRecipe") }
    static var shouldShowSaveSheet: Bool { hasFlag("-uiTestEditShowSaveSheet") }
    static var autoSave: Bool { hasFlag("-uiTestEditAutoSave") }

    static func seconds(_ flag: String) -> Double? {
        #if DEBUG
        let arguments = ProcessInfo.processInfo.arguments
        if let index = arguments.firstIndex(of: flag), arguments.indices.contains(index + 1),
           let value = Double(arguments[index + 1]), value >= 0 {
            return value
        }
        #endif
        return nil
    }

    static var autoCancelAfter: Double? { seconds("-uiTestEditCancelAfter") }

    private static func hasFlag(_ flag: String) -> Bool {
        #if DEBUG
        return ProcessInfo.processInfo.arguments.contains(flag)
        #else
        return false
        #endif
    }
}

private enum DockAction: String, Hashable {
    case coffeeLog = "查看咖啡记录", beanLog = "查看豆子记录", newBean = "新增豆子"
    case beanStatus = "切换豆子状态", newMenu = "新增菜单", manage = "管理菜单", settings = "设置"
    var title: String { rawValue }
    var symbol: String {
        switch self {
        case .coffeeLog: return "calendar"
        case .beanLog: return "leaf"
        case .newBean, .newMenu: return "plus"
        case .settings: return "gearshape"
        case .beanStatus: return "arrow.triangle.2.circlepath"
        case .manage: return "list.bullet"
        }
    }
    static func entries(for page: AppTab) -> [DockAction] {
        switch page {
        case .home: return [.coffeeLog, .beanLog]
        case .beans: return [.newBean, .beanStatus]
        case .menu: return [.newMenu, .manage]
        case .stats: return [.settings]
        case .maker: return []
        }
    }
}

// Keep UIKit's built-in tracking and selection lens. No overlay intercepts the bar's touches.
private struct BrowseBar: UIViewRepresentable {
    static let pages: [AppTab] = [.home, .beans, .menu, .stats]
    @Binding var tab: AppTab
    let perform: (DockAction) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> UITabBar {
        let bar = UITabBar()
        bar.itemPositioning = .fill
        bar.tintColor = UIColor(C.limeDeep)
        bar.items = Self.pages.enumerated().map { index, page in
            let source = UIImage(named: "dock_\(page.rawValue)")
            let image = source?.preparingThumbnail(of: CGSize(width: 72, height: 72))
            let icon = image?.cgImage.map { UIImage(cgImage: $0, scale: 3, orientation: .up).withRenderingMode(.alwaysTemplate) }
            let item = UITabBarItem(title: nil, image: icon ?? UIImage(systemName: page.symbol), tag: index)
            item.accessibilityLabel = page.label
            item.accessibilityIdentifier = "dock.\(page.rawValue)"
            item.accessibilityHint = "长按展开快捷操作"
            return item
        }
        bar.delegate = context.coordinator
        bar.addInteraction(UIContextMenuInteraction(delegate: context.coordinator))
        return bar
    }

    func updateUIView(_ bar: UITabBar, context: Context) {
        let coordinator = context.coordinator
        coordinator.parent = self
        for item in bar.items ?? [] where item.accessibilityCustomActions == nil {
            let page = Self.pages[item.tag]
            item.accessibilityCustomActions = DockAction.entries(for: page).map { action in
                UIAccessibilityCustomAction(name: action.title) { [weak coordinator] _ in
                    coordinator?.parent.perform(action)
                    return true
                }
            }
        }
        let item = Self.pages.firstIndex(of: tab).flatMap { bar.items?[$0] }
        if bar.selectedItem !== item { bar.selectedItem = item }
    }

    final class Coordinator: NSObject, UITabBarDelegate, UIContextMenuInteractionDelegate {
        var parent: BrowseBar
        init(_ parent: BrowseBar) { self.parent = parent }

        func tabBar(_ tabBar: UITabBar, didSelect item: UITabBarItem) {
            guard BrowseBar.pages.indices.contains(item.tag) else { return }
            parent.tab = BrowseBar.pages[item.tag]
        }

        func contextMenuInteraction(_ interaction: UIContextMenuInteraction,
                                    configurationForMenuAtLocation location: CGPoint) -> UIContextMenuConfiguration? {
            guard let bar = interaction.view as? UITabBar, let items = bar.items, !items.isEmpty else { return nil }
            // Use the public accessibility frames when available, including UIKit's floating insets.
            let screenPoint = UIAccessibility.convertToScreenCoordinates(
                CGRect(origin: location, size: .zero), in: bar).origin
            let visual = Int(location.x * CGFloat(items.count) / max(bar.bounds.width, 1))
            let fallback = bar.effectiveUserInterfaceLayoutDirection == .rightToLeft ? items.count - 1 - visual : visual
            let index = items.firstIndex { $0.accessibilityFrame.contains(screenPoint) } ?? fallback
            guard BrowseBar.pages.indices.contains(index) else { return nil }
            let actions = DockAction.entries(for: BrowseBar.pages[index])
            return UIContextMenuConfiguration(identifier: NSNumber(value: index), previewProvider: nil) { [weak self] _ in
                UIMenu(children: actions.map { action in
                    UIAction(title: action.title, image: UIImage(systemName: action.symbol)) { [weak self] _ in
                        self?.parent.perform(action)
                    }
                })
            }
        }
    }
}

private struct CupButton: UIViewRepresentable {
    @Binding var tab: AppTab

    func makeUIView(context: Context) -> UIButton {
        var config: UIButton.Configuration
        if #available(iOS 26.0, *) {
            config = .prominentGlass()
        } else {
            config = .filled()
        }
        config.cornerStyle = .capsule
        config.contentInsets = .zero
        config.baseForegroundColor = .white
        let source = UIImage(named: "dock_maker")?.preparingThumbnail(of: CGSize(width: 102, height: 102))
        config.image = source?.cgImage.map { UIImage(cgImage: $0, scale: 3, orientation: .up).withRenderingMode(.alwaysTemplate) }
        let button = UIButton(configuration: config, primaryAction: UIAction { _ in tab = .maker })
        button.accessibilityLabel = AppTab.maker.label
        button.accessibilityIdentifier = "dock.maker"
        return button
    }

    func updateUIView(_ button: UIButton, context: Context) {
        let orange = UIColor(Color(hex: "E9682D").opacity(tab == .maker ? 1 : 0.92))
        button.tintColor = orange
        button.configuration?.baseBackgroundColor = orange
        button.accessibilityTraits = tab == .maker ? [.button, .selected] : .button
    }
}

private struct CoffeeDock: View {
    @Binding var tab: AppTab
    let perform: (DockAction) -> Void

    var body: some View {
        let bar = BrowseBar(tab: $tab, perform: perform)
        HStack(spacing: 10) {
            if #available(iOS 26.0, *) {
                // The floating system bar already includes its own margins.
                bar.frame(height: 84).padding(.horizontal, -18).offset(y: 10)
            } else {
                bar.frame(height: 52).clipShape(Capsule())
            }
            CupButton(tab: $tab).frame(width: 62, height: 62)
        }
        .frame(maxWidth: 470).padding(.horizontal, 18)
    }
}

struct RootView: View {
    @EnvironmentObject private var store: AppStore

    /// 外观偏好（跟随系统 / 浅色 / 深色），设置页写入、这里全局生效。
    @AppStorage(AppAppearance.storageKey) private var appearanceRaw = AppAppearance.system.rawValue

    @State private var tab: AppTab = AppTab.launchArgumentSelection ?? .home
    /// 每个 Tab 各自维护自己的导航栈，切换 Tab 时保留各自页面状态。
    @State private var paths: [AppTab: [Route]] = [:]
    @State private var didOpenLaunchRoute = false
    @State private var autoCycleTask: Task<Void, Never>?
    /// 从哪个 Tab 的配方详情进入「编辑配方」；保存 / 取消编辑后回到那里。
    @State private var editingReturnTab: AppTab?
    /// 进入编辑的那杯配方 id：如果编辑是从「调一杯」Tab 自己的详情页进入的，
    /// 取消编辑后需要把这杯详情推回去，恢复编辑前的页面状态。
    @State private var editingReturnRecipeID: String?
    @State private var didStartDebugEditFlow = false
    @State private var freshRecord: String?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Namespace private var cupFlight

    var body: some View {
        tabViewContent
            .preferredColorScheme(AppAppearance(rawValue: appearanceRaw)?.colorScheme)
    }

    private var tabViewContent: some View {
        TabView(selection: $tab) {
            tabRoot(.home, path: pathBinding(.home)) { homeRoot }
            tabRoot(.beans, path: pathBinding(.beans)) { beansRoot }
            tabRoot(.maker, path: pathBinding(.maker)) { makerRoot }
            tabRoot(.menu, path: pathBinding(.menu)) { menuRoot }
            tabRoot(.stats, path: pathBinding(.stats)) { statsRoot }
        }
        .overlay(alignment: .bottom) {
            if paths[tab, default: []].isEmpty {
                CoffeeDock(tab: $tab, perform: quickAction)
                    .transition(reduceMotion ? .opacity : .offset(y: 25).combined(with: .opacity))
            }
        }
        .tint(C.ink)
        .background(PaperBackground())
        .onAppear {
            openLaunchRouteIfNeeded()
            startDebugEditFlowIfNeeded()
            startAutoCycleIfNeeded()
        }
        .onDisappear {
            autoCycleTask?.cancel()
            autoCycleTask = nil
        }
    }

    // MARK: - 每个 Tab 的 NavigationStack

    private func pathBinding(_ tab: AppTab) -> Binding<[Route]> {
        Binding(
            get: { paths[tab] ?? [] },
            set: { paths[tab] = $0 }
        )
    }

    @ViewBuilder
    private func tabRoot<Content: View>(
        _ tab: AppTab,
        path: Binding<[Route]>,
        @ViewBuilder content: () -> Content
    ) -> some View {
        NavigationStack(path: path) {
            content()
                .pageArrival(active: self.tab == tab)
                .navigationDestination(for: Route.self) { route in
                    destination(route, in: tab)
                        .toolbar(.hidden, for: .navigationBar, .tabBar)
                }
                .toolbar(.hidden, for: .navigationBar, .tabBar)
        }
        .tabItem { Label(tab.label, systemImage: tab.symbol) }
        .tag(tab)
    }

    // MARK: - 各 Tab 首页

    private var homeRoot: some View {
        HomeView(
            onOpenBean: { push(.bean($0), in: .home) },
            onOpenRecipe: { push(.recipe($0), in: .home) },
            onSeeBeans: { switchTab(.beans) },
            onSeeMenu: { switchTab(.menu) },
            onHistory: { quickAction(.coffeeLog) },
            onAddBean: { push(.newBean, in: .home) },
            onMake: { switchTab(.maker) },
            onStats: { switchTab(.stats) }
        )
    }

    private var beansRoot: some View {
        BeansView(
            onAddBean: { push(.newBean, in: tab) },
            onOpenBean: { push(.bean($0), in: .beans) }
        )
    }

    private func quickAction(_ action: DockAction) {
        switch action {
        case .coffeeLog: push(.history(false), in: tab)
        case .beanLog: push(.history(true), in: tab)
        case .newBean: push(.newBean, in: tab)
        case .beanStatus: push(.beanStatus, in: tab)
        case .settings: push(.settings, in: tab)
        case .newMenu:
            store.startCup(.menu)
            push(.newMenu, in: tab)
        case .manage: push(.manage, in: tab)
        }
    }

    private func make(_ recipe: Recipe?) {
        let bean = store.draft.mode == .choose && tab == .maker ? store.bean(store.draft.beanId) : nil
        withAnimation(reduceMotion ? nil : .spring(duration: 0.47, bounce: 0.11)) {
            store.startCup(recipe == nil ? .both : .brew, from: recipe, bean: bean)
        }
        paths[.maker] = []
        switchTab(.maker)
    }

    @ViewBuilder private var makerRoot: some View {
        if store.draft.mode == .choose || store.draft.mode == .menu {
            MenuView(choosing: true, flight: cupFlight,
                     onOpenRecipe: { if let recipe = store.recipe($0) { make(recipe) } },
                     onOpenPromoCard: { _ in }, onAdd: { make(nil) }, onManage: {}, onBrew: make)
                .transition(reduceMotion ? .opacity : .scale(scale: 0.94).combined(with: .opacity))
        } else {
            MakerView(
                flight: cupFlight, onOpenRecipe: { id in
                    freshRecord = reduceMotion ? nil : id
                    var transaction = Transaction()
                    transaction.disablesAnimations = !reduceMotion
                    withTransaction(transaction) { push(.recipe(id), in: .maker) }
                },
            onEditSaved: { id in
                let target = editingReturnTab ?? .menu
                editingReturnTab = nil
                editingReturnRecipeID = nil
                if target == .maker {
                    // 编辑前 Maker 栈里那杯详情已被收起：保存后放回更新后的详情。
                    paths[.maker] = [.recipe(id)]
                }
                switchTab(target)
            },
            onEditCancelled: {
                let target = editingReturnTab ?? .menu
                let restored = editingReturnRecipeID
                editingReturnTab = nil
                editingReturnRecipeID = nil
                if target == .maker, let restored {
                    // 恢复编辑前的页面状态：这杯详情还在，原配方未被改动。
                    paths[.maker] = [.recipe(restored)]
                }
                switchTab(target)
            }
            ).transition(reduceMotion ? .opacity : .opacity.combined(with: .offset(y: 18)))
        }
    }

    private var menuRoot: some View {
        MenuView(onOpenRecipe: { push(.recipe($0), in: .menu) },
                 onOpenPromoCard: { push(.promoCard($0), in: .menu) },
                 onAdd: { quickAction(.newMenu) }, onManage: { quickAction(.manage) }, onBrew: make)
    }

    private var statsRoot: some View {
        StatsView(
            onMake: { switchTab(.maker) },
            onSeeBeans: { switchTab(.beans) },
            onOpenSettings: { push(.settings, in: .stats) }
        )
    }

    // MARK: - 路由

    @ViewBuilder
    private func destination(_ route: Route, in owner: AppTab) -> some View {
        switch route {
        case .bean(let id):
            if let bean = store.bean(id) {
                BeanDetailView(
                    bean: bean,
                    onEdit: { push(.editBean(id), in: owner) },
                    onMake: {
                        store.startCup(.choose, bean: bean)
                        paths[.maker] = []
                        switchTab(.maker)
                    },
                    onOpenRecipe: { push(.recipe($0), in: owner) }
                )
            } else {
                MissingView()
            }
        case .newBean:
            BeanEditorView(bean: nil)
        case .editBean(let id):
            if let bean = store.bean(id) {
                BeanEditorView(bean: bean)
            } else {
                MissingView()
            }
        case .recipe(let id):
            if let recipe = store.recipe(id) {
                RecipeDetailView(
                    initialRecipe: recipe,
                    presenting: owner == .maker && freshRecord == id,
                    endPresentation: { if freshRecord == id { freshRecord = nil } },
                    onRepeat: {
                        store.loadRecipeIntoDraft(recipe)
                        editingReturnTab = nil
                        editingReturnRecipeID = nil
                        paths[.maker] = []
                        switchTab(.maker)
                    },
                    onOpenBean: { push(.bean($0), in: owner) },
                    onPromoCard: { push(.promoCard(recipe.id), in: owner) },
                    onEdit: {
                        store.beginEditingRecipe(recipe)
                        editingReturnTab = owner
                        editingReturnRecipeID = recipe.id
                        // 收起 Maker 栈里可能压着的旧详情，保证切过去能看到编辑态。
                        paths[.maker] = []
                        switchTab(.maker)
                    },
                    onDelete: {
                        store.deleteRecipe(recipe)
                        if !store.isEditingRecipe {
                            editingReturnTab = nil
                            editingReturnRecipeID = nil
                        }
                        if !(paths[tab] ?? []).isEmpty {
                            paths[tab]?.removeLast()
                        }
                    }
                )
            } else {
                MissingView()
            }
        case .promoCard(let id):
            if let recipe = store.recipe(id) {
                PromoCardEditorView(
                    recipe: recipe,
                    bean: store.bean(recipe.beanId),
                    onOpenSettings: { push(.settings, in: owner) }
                )
            } else {
                MissingView()
            }
        case .history(let beans):
            HistoryView(beans: beans) { push(.recipe($0), in: owner) }
        case .beanStatus: BeanStatusList()
        case .newMenu:
            MakerView(onOpenRecipe: { id in
                if paths[owner]?.last == .newMenu { paths[owner]?.removeLast() }
                push(.recipe(id), in: owner)
            }, onEditSaved: { _ in }, onEditCancelled: { paths[owner]?.removeLast() })
        case .manage:
            ManageMenu { recipe in
                store.beginEditingRecipe(recipe)
                editingReturnTab = owner
                paths[.maker] = []
                switchTab(.maker)
            }
        case .settings:
            SettingsView()
        }
    }

    private func push(_ route: Route, in tab: AppTab) {
        paths[tab, default: []].append(route)
    }

    private func switchTab(_ value: AppTab) {
        tab = value
    }

    // MARK: - Debug：截图 / 录屏辅助

    private func openLaunchRouteIfNeeded() {
        #if DEBUG
        guard !didOpenLaunchRoute else { return }
        didOpenLaunchRoute = true
        guard let value = Route.launchArgumentValue else { return }
        switch value {
        case "history": push(.history(false), in: tab)
        case "beanlog": push(.history(true), in: tab)
        case "manage": push(.manage, in: tab)
        case "status": push(.beanStatus, in: tab)
        case "bean":
            if let id = store.recentBeans.first?.id {
                push(.bean(id), in: tab)
            }
        case "recipe":
            if let id = store.recentRecipes.first?.id {
                push(.recipe(id), in: tab)
            }
        case "settings":
            push(.settings, in: tab)
        case "promocard", "promo-card", "card":
            if let id = store.recentRecipes.first?.id {
                push(.promoCard(id), in: tab)
            }
        case "data":
            // 旧截图脚本仍传 data：1.2 功能升级后数据管理已迁入设置页。
            push(.settings, in: tab)
        case "newbean", "new-bean", "beaneditor":
            push(.newBean, in: tab)
        default:
            break
        }
        #endif
    }

    /// 截图脚本用「编辑配方」流程：把最近一杯载入编辑态并切到调一杯页。
    /// 后续的「打开保存弹窗 / 自动保存 / 取消编辑」由 MakerView 内部按启动参数驱动，
    /// 走的都是真实按钮对应的代码路径（保存 = SaveCupSheet.save → Store.updateRecipe）。
    private func startDebugEditFlowIfNeeded() {
        #if DEBUG
        guard !didStartDebugEditFlow else { return }
        guard DebugEditFlow.shouldBegin else { return }
        didStartDebugEditFlow = true
        guard let recipe = store.recentRecipes.first else { return }
        store.beginEditingRecipe(recipe)
        editingReturnTab = .menu
        tab = .maker
        #endif
    }

    private func startAutoCycleIfNeeded() {
        #if DEBUG
        guard autoCycleTask == nil, let interval = AppTab.launchArgumentAutoCycleInterval else { return }
        autoCycleTask = Task { @MainActor in
            try? await Task.sleep(nanoseconds: 1_200_000_000)
            while !Task.isCancelled {
                for value in AppTab.allCases {
                    guard !Task.isCancelled else { return }
                    withAnimation {
                        tab = value
                    }
                    try? await Task.sleep(nanoseconds: UInt64(interval * 1_000_000_000))
                }
            }
        }
        #endif
    }
}

private struct MissingView: View {
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        VStack(spacing: 16) {
            Image(systemName: "questionmark.folder")
                .font(.system(size: 34))
                .foregroundStyle(C.muted)
            Text("这一页已经不在手边了").font(.system(size: 19, weight: .semibold))
            Text("它可能已经被删除。").font(.system(size: 13)).foregroundStyle(C.muted)
            Button("回到上一页") { dismiss() }
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(C.ink)
                .padding(.horizontal, 20)
                .frame(height: 44)
                .background(C.lime)
                .clipShape(Capsule())
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(PaperBackground())
    }
}
