package com.brewkin.beanbook.ui

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import com.brewkin.beanbook.ui.components.CupFlight
import com.brewkin.beanbook.ui.components.LocalCupFlight
import com.brewkin.beanbook.ui.components.LocalPageEntrance
import com.brewkin.beanbook.ui.components.LocalRetainArrival
import com.brewkin.beanbook.ui.components.rememberEntrance
import com.brewkin.beanbook.ui.components.prepareCupTextures
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.core.content.FileProvider
import com.brewkin.beanbook.BuildConfig
import com.brewkin.beanbook.MainViewModel
import com.brewkin.beanbook.MakerDraft
import com.brewkin.beanbook.ui.components.BeanIcon
import com.brewkin.beanbook.ui.components.BookIcon
import com.brewkin.beanbook.ui.components.ChartIcon
import com.brewkin.beanbook.ui.components.CupIcon
import com.brewkin.beanbook.ui.components.HyperTabBar
import com.brewkin.beanbook.ui.components.GlassBackdrop
import com.brewkin.beanbook.ui.components.BackdropField
import com.brewkin.beanbook.ui.components.LocalBackdropField
import com.brewkin.beanbook.ui.components.captureBackdrop
import com.brewkin.beanbook.ui.components.QuickAction
import com.brewkin.beanbook.BrewMode
import com.brewkin.beanbook.ui.screens.HistoryScreen
import com.brewkin.beanbook.ui.screens.StatusListScreen
import com.brewkin.beanbook.ui.screens.ManageScreen
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeInputSharing
import dev.chrisbanes.haze.hazeSource
import com.brewkin.beanbook.ui.components.HyperTabItem
import com.brewkin.beanbook.ui.components.LocalBackdropHaze
import com.brewkin.beanbook.ui.components.LocalActionScene
import com.brewkin.beanbook.ui.components.LocalWindowScene
import com.brewkin.beanbook.ui.components.HomeIcon
import com.brewkin.beanbook.ui.screens.BeanDetailScreen
import com.brewkin.beanbook.ui.screens.BeanEditScreen
import com.brewkin.beanbook.ui.screens.BeansScreen
import com.brewkin.beanbook.ui.screens.BookletScreen
import com.brewkin.beanbook.ui.screens.PromoCardScreen
import com.brewkin.beanbook.ui.screens.SettingsScreen
import com.brewkin.beanbook.ui.screens.HomeScreen
import com.brewkin.beanbook.ui.screens.MakerScreen
import com.brewkin.beanbook.ui.screens.RecipeDetailScreen
import com.brewkin.beanbook.ui.screens.StatsScreen
import com.brewkin.beanbook.ui.theme.BrewColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.first

private val rootTabs = listOf(
    HyperTabItem("home", "今天", com.brewkin.beanbook.R.drawable.dock_home),
    HyperTabItem("beans", "豆仓", com.brewkin.beanbook.R.drawable.dock_beans),
    HyperTabItem("booklet", "菜单", com.brewkin.beanbook.R.drawable.dock_menu),
    HyperTabItem("stats", "统计", com.brewkin.beanbook.R.drawable.dock_stats)
)

// Only the selected page is placed. Keep the editor's saved state, never an
// inactive editor with live dialogs, when another tab is selected.
@Composable
private fun DockPages(
    active: String,
    makerMode: BrewMode,
    routeEntrance: androidx.compose.runtime.State<Float>,
    idleHome: Boolean,
    canPrepare: () -> Boolean,
    content: @Composable (String) -> Unit
) {
    val saved = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    // Release selects the new viewport directly. Moving the outgoing layout
    // would invalidate every glass sample just as the new list is measured.
    val visited = remember { mutableSetOf<String>() }
    var pending by remember { mutableStateOf<String?>(null) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    // Measure one first viewport per idle interval. Don't compete with startup,
    // an open detail page or a moving finger, or prepare the drink editor.
    LaunchedEffect(idleHome) {
        if (!idleHome) return@LaunchedEffect
        delay(1250)
        for (item in rootTabs) {
            if (item.route in visited) continue
            if (!canPrepare() || lifecycle.currentState != androidx.lifecycle.Lifecycle.State.RESUMED) break
            pending = item.route
            androidx.compose.runtime.withFrameNanos { }
            delay(180)
            pending = null
        }
    }
    if (!idleHome && pending != null) androidx.compose.runtime.SideEffect { pending = null }
    val keepChooser = makerMode == BrewMode.CHOOSE && "maker" in visited
    val extra = pending.takeIf { idleHome && it != active }
    val pages = rootTabs.map { it.route }.filter { it == active || it == extra || it in visited } +
        if (active == "maker" || keepChooser) listOf("maker") else emptyList()
    androidx.compose.runtime.SideEffect {
        visited.add(active)
        if (extra != null) visited.add(extra)
    }
    androidx.compose.ui.layout.Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            for (page in pages) androidx.compose.runtime.key(page) {
                // The selected page and lens use the same presentation clock.
                // An unplaced tab has no exit to animate.
                val tabEntrance = rememberEntrance(
                    active == page, if (page == "maker") makerMode else Unit,
                    initiallySettled = visited.isEmpty()
                )
                val entrance = remember(tabEntrance, routeEntrance) {
                    androidx.compose.runtime.derivedStateOf {
                        minOf(tabEntrance.value, routeEntrance.value)
                    }
                }
                saved.SaveableStateProvider(page) {
                    CompositionLocalProvider(
                        LocalPageEntrance provides entrance,
                        LocalRetainArrival provides true
                    ) {
                        Box(Modifier.fillMaxSize()) { content(page) }
                    }
                }
            }
        }
    ) { children, constraints ->
        val page = children[pages.indexOf(active)].measure(constraints)
        if (extra != null) children[pages.indexOf(extra)].measure(constraints)
        layout(page.width, page.height) { page.place(0, 0) }
    }
}

private val NavBackStackEntry.isForm: Boolean
    get() = destination.route?.let { it == "settings" || it.substringBefore('/') == "beanEdit" } == true

@Composable
private fun AnimatedContentScope.NavigationPage(
    entry: NavBackStackEntry,
    content: @Composable () -> Unit
) {
    val entrance = transition.animateFloat(
        transitionSpec = { spring(.87f, 186.57f, .001f) },
        label = "Destination ${entry.destination.route} arrival"
    ) { if (it == EnterExitState.PreEnter) 0f else 1f }
    CompositionLocalProvider(LocalPageEntrance provides entrance, LocalRetainArrival provides true) {
        Box(Modifier.fillMaxSize()) { content() }
    }
}

@OptIn(dev.chrisbanes.haze.ExperimentalHazeApi::class)
@Composable
fun BeanBookApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val context = LocalContext.current
    val backStack by navController.currentBackStackEntryAsState()
    var tab by rememberSaveable { mutableStateOf("home") }
    val showBottomBar = backStack?.destination?.route == "home"
    var freshRecord by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { prepareCupTextures(context.resources) }

    val imageFile: (com.brewkin.beanbook.data.Bean) -> java.io.File? = remember(viewModel) {
        { bean -> viewModel.beanImageFile(bean.imagePath) }
    }

    // 截图/验证用：携带 promoDebug intent extra 启动时直接进入第一杯的卡片编辑器。
    val debugOpenCard = remember {
        BuildConfig.DEBUG && (context as? android.app.Activity)?.intent?.getStringExtra("promoDebug") != null
    }
    LaunchedEffect(state.recipes.size) {
        if (!debugOpenCard) return@LaunchedEffect
        val first = state.recipes.firstOrNull() ?: return@LaunchedEffect
        delay(400)
        val route = navController.currentDestination?.route
        if (route == null || (route == "home" && tab == "home")) {
            navController.navigate("card/${first.id}")
        }
    }

    fun switchTab(target: String) {
        tab = target
        if (navController.currentDestination?.route != "home")
            navController.popBackStack("home", inclusive = false)
    }

    // 背景层单独做玻璃来源：卡片都在它之上，可以拿它做磨砂玻璃（不影响底栏的内容层来源）。
    fun newMenu() {
        viewModel.startCup(BrewMode.MENU)
        navController.navigate("newMenu")
    }
    fun editItem(item: com.brewkin.beanbook.data.Recipe) {
        viewModel.beginEditRecipe(item)
        navController.navigate("editCup")
    }
    @Composable fun workbench(draft: MakerDraft, entry: NavBackStackEntry? = null) {
        val editingRecipe = draft.source.takeIf { draft.mode == BrewMode.EDIT }
        val recording = draft.mode == BrewMode.BREW || draft.mode == BrewMode.BOTH
        fun leave() {
            if (entry != null && navController.currentBackStackEntry !== entry) return
            if (entry != null) navController.popBackStack()
            else viewModel.cancelEditRecipe()
        }
        MakerScreen(
            onLeave = ::leave,
            onArt = viewModel::setArt,
            onDose = viewModel::setDose,
            state = state,
            draft = draft,
            editingRecipe = editingRecipe,
            imageFile = imageFile,
            onPour = { spec, amount -> viewModel.pour(spec, amount) },
            onUndo = viewModel::undo,
            onClear = viewModel::clearCup,
            onStir = viewModel::toggleStir,
            onSelectBean = viewModel::selectBean,
            onCup = viewModel::setCup,
            onAddCustom = viewModel::addCustomIngredient,
            onDeleteCustom = viewModel::deleteCustomIngredient,
            onEditLayer = viewModel::editLayer,
            onRemoveLayer = viewModel::removeLayer,
            onSave = { name, beanId, rating, notes, mouthfeel, sweetness, grams, price, onSaved ->
                if (editingRecipe != null) {
                    // 编辑态：覆盖原配方，不新增一杯。
                    viewModel.saveEditedRecipe(
                        name = name,
                        beanId = beanId,
                        rating = rating,
                        notes = notes,
                        mouthfeel = mouthfeel,
                        sweetness = sweetness,
                        beanGrams = grams,
                        price = price,
                        onSaved = onSaved
                    )
                } else {
                    viewModel.saveRecipe(
                        name = name,
                        beanId = beanId,
                        rating = rating,
                        notes = notes,
                        mouthfeel = mouthfeel,
                        sweetness = sweetness,
                        beanGrams = grams,
                        price = price,
                        onSaved = onSaved
                    )
                }
            },
            onOpenRecipe = { id ->
                if (recording) freshRecord = id
                if (entry != null && navController.currentBackStackEntry === entry) navController.popBackStack()
                if (navController.currentBackStackEntry?.arguments?.getString("recipeId") != id)
                    navController.navigate("recipe/$id")
            }
        )
    }
    @Composable fun editor(entry: NavBackStackEntry, mode: BrewMode) {
        // The outgoing destination stays composed during pop. Its last frame
        // belongs to this recipe, even after the shared draft returns to CHOOSE.
        val initial = remember(entry) { viewModel.draft.value }
        if (initial.mode != mode) {
            LaunchedEffect(entry) {
                if (navController.currentBackStackEntry === entry) navController.popBackStack()
            }
            return
        }
        val edits = remember(entry) {
            viewModel.draft.takeWhile { it.mode == mode && it.source?.id == initial.source?.id }
        }
        val cup by edits.collectAsStateWithLifecycle(initialValue = initial)
        LaunchedEffect(entry) {
            navController.currentBackStackEntryFlow.first { it !== entry }
            val current = viewModel.draft.value
            if (current.mode == mode && current.source?.id == initial.source?.id) {
                viewModel.cancelEditRecipe()
            }
        }
        workbench(cup, entry)
    }
    val forms = remember { FormStage() }
    val cupFlight = remember { CupFlight() }
    val backdropHaze = remember { HazeState() }
    val field = remember { BackdropField(backdropHaze) }
    val actionScene = remember { HazeState() }
    val formActions = remember { HazeState() }
    val primary = remember { PrimaryScene() }
    val contentHaze = remember { HazeState() }

    // Cards see the backdrop; floating actions see it plus the scrolling list.
    // Keep those buttons out of their own input, but include them in dialogs.
    val windowScene = remember { HazeState() }
    CompositionLocalProvider(LocalBackdropField provides field, LocalBackdropHaze provides backdropHaze, LocalActionScene provides actionScene,
        LocalWindowScene provides windowScene, LocalCupFlight provides cupFlight) {
    Box(
        Modifier.fillMaxSize()
            .preferredFrameRate(120f)
            .pointerInput(forms) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        forms.onTouch(event.changes.any { it.pressed })
                    }
                }
            }
            // During a modal transition the window is both displayed and
            // sampled by the moving sheet. Haze frees the layer at zero readers.
            .hazeSource(windowScene, inputSharing = HazeInputSharing.Always)
    ) {
        // The plate, travelling lens and maker button read the same rendered
        // page. Never replay a page full of glass separately for each reader.
        Box(Modifier.fillMaxSize().hazeSource(contentHaze, inputSharing = HazeInputSharing.Auto)) {
            GlassBackdrop(Modifier.fillMaxSize().hazeSource(actionScene).hazeSource(formActions)
                .hazeSource(backdropHaze, inputSharing = HazeInputSharing.Auto).captureBackdrop(field))
            androidx.activity.compose.BackHandler(showBottomBar && tab != "home") { tab = "home" }
            primary.Viewport(interactive = showBottomBar) {
                val maker = viewModel.draft.collectAsStateWithLifecycle()
                val mode by remember(maker) { androidx.compose.runtime.derivedStateOf { maker.value.mode } }
                DockPages(tab, mode, primary.entrance, showBottomBar && tab == "home", forms::isIdle) { page ->
                    when (page) {
                        "home" -> HomeScreen(
                            state = state,
                            imageFile = imageFile,
                            onOpenBean = { navController.navigate("bean/$it") },
                            onOpenRecipe = { navController.navigate("recipe/$it") },
                            onSeeBeans = { switchTab("beans") },
                            onSeeBooklet = { switchTab("booklet") },
                            onHistory = { navController.navigate("logs/coffee") },
                            onAddBean = { navController.navigate("beanEdit") },
                            onMake = { switchTab("maker") },
                            onStats = { switchTab("stats") }
                        )
                        "beans" -> BeansScreen(
                            state = state,
                            imageFile = imageFile,
                            onAddBean = { navController.navigate("beanEdit") },
                            onOpenBean = { navController.navigate("bean/$it") }
                        )
                        "maker" -> {
                            val draft = maker.value
                            when (draft.mode) {
                                BrewMode.CHOOSE -> BookletScreen(state, choosing = true,
                                    onAdd = { viewModel.startCup(BrewMode.BOTH, bean = state.beanById(draft.beanId)) },
                                    onBrew = { viewModel.startCup(BrewMode.BREW, it, state.beanById(draft.beanId)) })
                                BrewMode.BREW, BrewMode.BOTH -> workbench(draft)
                                else -> Unit
                            }
                        }
                        "booklet" -> BookletScreen(state, onAdd = ::newMenu, onManage = { navController.navigate("manage") },
                            onOpenRecipe = { navController.navigate("recipe/$it") },
                            onOpenCard = { navController.navigate("card/$it") },
                            onBrew = { viewModel.loadIntoMaker(it); switchTab("maker") })
                        "stats" -> StatsScreen(
                            state = state,
                            onMake = { switchTab("maker") },
                            onSeeBeans = { switchTab("beans") },
                            onOpenSettings = { navController.navigate("settings") }
                        )
                    }
                }
            }
        }
        // The dock belongs to the primary page. An arriving editor must not
        // feed its glass and text back through the outgoing dock's scene.
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                val fadeCurve = spring<Float>(dampingRatio = .87f, stiffness = 186.57f)
                val slideCurve = spring<IntOffset>(dampingRatio = .87f, stiffness = 186.57f)
                if (targetState.isForm) fadeIn(fadeCurve)
                else fadeIn(fadeCurve) + slideInHorizontally(slideCurve) { it / 14 }
            },
            exitTransition = { fadeOut(tween(140)) },
            popEnterTransition = {
                val fadeCurve = spring<Float>(dampingRatio = .87f, stiffness = 186.57f)
                val slideCurve = spring<IntOffset>(dampingRatio = .87f, stiffness = 186.57f)
                fadeIn(fadeCurve) + slideInHorizontally(slideCurve) { -it / 14 }
            },
            popExitTransition = { fadeOut(tween(140)) },
            predictivePopEnterTransition = { _ ->
                val fadeCurve = spring<Float>(dampingRatio = .87f, stiffness = 186.57f)
                val slideCurve = spring<IntOffset>(dampingRatio = .87f, stiffness = 186.57f)
                fadeIn(fadeCurve) + slideInHorizontally(slideCurve) { -it / 14 }
            },
            predictivePopExitTransition = { _ -> fadeOut(tween(140)) }
        ) {
            composable("home") { primary.Bind(transition) }
            composable("newMenu") { entry -> NavigationPage(entry) { editor(entry, BrewMode.MENU) } }
            composable("editCup") { entry -> NavigationPage(entry) { editor(entry, BrewMode.EDIT) } }
            composable("manage") { entry ->
                NavigationPage(entry) {
                    ManageScreen(state.menu, { navController.popBackStack() }, ::editItem, viewModel::deleteRecipe)
                }
            }
            composable("status") { entry ->
                NavigationPage(entry) {
                    StatusListScreen(state.beans, { navController.popBackStack() }, { viewModel.updateBean(it) })
                }
            }
            composable("logs/{kind}") { entry ->
                NavigationPage(entry) {
                    HistoryScreen(state.recipes, entry.arguments?.getString("kind") == "beans",
                        { navController.popBackStack() }, { navController.navigate("recipe/$it") })
                }
            }
            composable("settings") { entry -> forms.Bind(entry, transition) }
            composable("beanEdit") { entry -> forms.Bind(entry, transition) }
            composable(
                route = "beanEdit/{beanId}",
                arguments = listOf(navArgument("beanId") { type = NavType.StringType })
            ) { entry -> forms.Bind(entry, transition) }
            composable(
                route = "bean/{beanId}",
                arguments = listOf(navArgument("beanId") { type = NavType.StringType })
            ) { entry ->
                NavigationPage(entry) {
                    val bean = state.beanById(entry.arguments?.getString("beanId"))
                    if (bean == null) {
                        MissingScreen(onBack = { navController.popBackStack() })
                    } else {
                        BeanDetailScreen(
                            bean = bean,
                            recipes = state.recipes,
                            onStatus = { viewModel.updateBean(it) },
                            imageFile = imageFile(bean),
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate("beanEdit/${bean.id}") },
                            onMake = {
                                viewModel.previewBeanForMaker(bean)
                                switchTab("maker")
                            },
                            onOpenRecipe = { navController.navigate("recipe/$it") },
                            onDelete = {
                                viewModel.deleteBean(bean.id)
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
            composable(
                route = "recipe/{recipeId}",
                arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
            ) { entry ->
                NavigationPage(entry) {
                    val recipe = state.recipeById(entry.arguments?.getString("recipeId"))
                    if (recipe == null) {
                        MissingScreen(onBack = { navController.popBackStack() })
                    } else {
                        RecipeDetailScreen(
                            recipe = recipe,
                            presenting = freshRecord == recipe.id,
                            endPresentation = { if (freshRecord == recipe.id) freshRecord = null },
                            isMenu = state.menu.any { it.id == recipe.id },
                            bean = state.beanById(recipe.beanId),
                            onBack = { navController.popBackStack() },
                            onEdit = {
                                editItem(recipe)
                            },
                            onMakeCard = { navController.navigate("card/${recipe.id}") },
                            onRepeat = {
                                viewModel.loadIntoMaker(recipe)
                                switchTab("maker")
                            },
                            onOpenBean = { navController.navigate("bean/$it") },
                            onShareFile = {
                                viewModel.createRecipeShareFile(recipe.id) { result ->
                                    result.onSuccess { file ->
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                clipData = ClipData.newRawUri("YIBEI recipe", uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(share, "发送配方文件"))
                                        }.onFailure {
                                            Toast.makeText(context, "发送失败：${it.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }.onFailure {
                                        Toast.makeText(context, it.message ?: "配方导出失败", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onDelete = {
                                viewModel.deleteRecipe(recipe.id)
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
            composable(
                route = "card/{recipeId}",
                arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
            ) { entry ->
                NavigationPage(entry) {
                    val recipe = state.recipeById(entry.arguments?.getString("recipeId"))
                    if (recipe == null) {
                        MissingScreen(onBack = { navController.popBackStack() })
                    } else {
                        val cardBean = state.beanById(recipe.beanId)
                        PromoCardScreen(
                            recipe = recipe,
                            bean = cardBean,
                            beanImageFile = cardBean?.let { imageFile(it) },
                            settings = viewModel.settings,
                            onBack = { navController.popBackStack() },
                            onSaveConfig = { card -> viewModel.updateRecipeCard(recipe.id, card) },
                            onUpdatePrice = { price -> viewModel.updateRecipePrice(recipe.id, price) },
                            onSaveCoverImage = { bitmap, done -> viewModel.saveCardCoverImage(bitmap, done) },
                            onLoadCoverFile = { path -> viewModel.cardCoverImageFile(path) },
                            onOpenSettings = { navController.navigate("settings") }
                        )
                    }
                }
            }
        }
        // The edit form and bean detail coexist during navigation. Each
        // floating bar should see only its own list above the backdrop.
        CompositionLocalProvider(LocalActionScene provides formActions) {
            forms.Viewport(backStack, tab) { page, entry ->
                val owner = androidx.compose.runtime.rememberUpdatedState(entry)
                val close: () -> Unit = remember(navController) {
                    {
                        if (owner.value != null && navController.currentBackStackEntry === owner.value) {
                            navController.popBackStack()
                        }
                    }
                }
                if (page.route == "settings") {
                    SettingsScreen(
                        state = state, settings = viewModel.settings, onBack = close,
                        onExportDatabase = { uri, done -> viewModel.exportDatabase(uri, done) },
                        onImportDatabase = { uri, mode, done -> viewModel.importDatabase(uri, mode, done) },
                        onImportRecipe = { uri, done -> viewModel.importRecipeFile(uri, done) }
                    )
                } else {
                    val bean = state.beanById(page.beanId)
                    if (page.beanId != null && bean == null) MissingScreen(close)
                    else {
                        // Picking a different storage state in the details sheet
                        // invalidates a prepared editor, never a draft in use.
                        val initial = remember(entry) { bean }
                        androidx.compose.runtime.key(initial) {
                            BeanEditScreen(
                                existing = initial, existingImage = initial?.let(imageFile), onBack = close,
                                onSave = { updated, bitmap -> viewModel.saveBean(updated, bitmap) { close() } }
                            )
                        }
                    }
                }
            }
        }

        RetainedDock(visible = showBottomBar) { bar ->
            HyperTabBar(
                tabs = rootTabs,
                barModifier = bar,
                currentRoute = tab,
                onNavigate = { if (it != tab && navController.currentDestination?.route == "home") switchTab(it) },
                onAction = { action ->
                    when (action) {
                        QuickAction.COFFEE_LOG -> navController.navigate("logs/coffee")
                        QuickAction.BEAN_LOG -> navController.navigate("logs/beans")
                        QuickAction.NEW_BEAN -> navController.navigate("beanEdit")
                        QuickAction.STATUS -> navController.navigate("status")
                        QuickAction.NEW_MENU -> newMenu()
                        QuickAction.MANAGE -> navController.navigate("manage")
                        QuickAction.SETTINGS -> navController.navigate("settings")
                    }
                },
                hazeState = contentHaze
            )
        }
    }
    }
}

@Composable
private fun MissingScreen(onBack: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(BrewColors.Paper),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("这一页已经不在手边了", style = MaterialTheme.typography.titleLarge, color = BrewColors.Ink)
            Spacer(Modifier.height(8.dp))
            Text(
                "它可能已经被删除。",
                style = MaterialTheme.typography.bodyMedium,
                color = BrewColors.Muted
            )
            Spacer(Modifier.height(18.dp))
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = BrewColors.Lime
            ) {
                Text(
                    "回到上一页",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = BrewColors.Ink
                )
            }
        }
    }
}
