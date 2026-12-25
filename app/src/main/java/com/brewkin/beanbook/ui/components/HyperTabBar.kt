package com.brewkin.beanbook.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.brewkin.beanbook.R
import com.brewkin.beanbook.ui.theme.BrewColors
import dev.chrisbanes.haze.HazeState

/** 底部导航胶囊内的单个入口。 */
data class HyperTabItem(
    val route: String,
    val label: String,
    @androidx.annotation.DrawableRes val icon: Int
)

enum class QuickAction(val title: String) {
    COFFEE_LOG("查看咖啡记录"), BEAN_LOG("查看豆子记录"), NEW_BEAN("新增豆子"), STATUS("切换豆子状态"),
    NEW_MENU("新增菜单"), MANAGE("管理菜单"), SETTINGS("设置")
}

private fun shortcuts(route: String) = when (route) {
    "home" -> listOf(QuickAction.COFFEE_LOG, QuickAction.BEAN_LOG)
    "beans" -> listOf(QuickAction.NEW_BEAN, QuickAction.STATUS)
    "booklet" -> listOf(QuickAction.NEW_MENU, QuickAction.MANAGE)
    else -> listOf(QuickAction.SETTINGS)
}

@Composable
private fun QuickSymbol(action: QuickAction) {
    val size = Modifier.size(21.dp)
    AppSymbol(when (action) {
        QuickAction.COFFEE_LOG -> Symbol.Calendar
        QuickAction.BEAN_LOG -> Symbol.Leaf
        QuickAction.NEW_BEAN, QuickAction.NEW_MENU -> Symbol.Plus
        QuickAction.MANAGE -> Symbol.ListBullets
        QuickAction.STATUS -> Symbol.Cycle
        QuickAction.SETTINGS -> Symbol.Gear
    }, size)
}

private fun ramp(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
fun HyperTabBar(
    tabs: List<HyperTabItem>, currentRoute: String?, onNavigate: (String) -> Unit,
    onAction: (QuickAction) -> Unit, modifier: Modifier = Modifier,
    hazeState: HazeState? = null, barModifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember(currentRoute) { mutableStateOf(false) }
    // Keep the source and rows alive until the reverse morph has finished.
    var origin by remember { mutableStateOf("home") }
    var hovered by remember { mutableIntStateOf(-1) }
    var lastRow by remember { mutableIntStateOf(0) }
    val actions = remember(origin) { shortcuts(origin) }
    val labels = remember(tabs) { tabs.map { it.label } }
    val phase = remember { Animatable(0f) }
    LaunchedEffect(expanded) {
        val end = if (expanded) 1f else 0f
        phase.animateTo(end, spring(dampingRatio = .89f, stiffness = 179.2f))
    }
    val phaseValue = phase.value.coerceIn(0f, 1f)
    val wide = phaseValue
    val progress = (phaseValue * 1.14f).coerceIn(0f, 1f)
    val selected = tabs.indexOfFirst { it.route == currentRoute }
    val rowHeight = 48.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    fun close() { hovered = -1; expanded = false }
    fun show(route: String) {
        origin = route
        hovered = -1
        expanded = true
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    fun pick(action: QuickAction) { close(); onAction(action) }
    BackHandler(expanded) { close() }
    Box(
        modifier
            .fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (expanded) Box(Modifier.fillMaxSize()
            .clickable(indication = null, interactionSource = null, onClickLabel = "关闭快捷菜单") { close() })
        BoxWithConstraints(barModifier.navigationBarsPadding().padding(start = 20.dp, end = 18.dp, bottom = 10.dp)
            .widthIn(max = 470.dp).fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
            val full = maxWidth
            val bar = full - 74.dp
            val menuWidth = bar
            val menuHeight = rowHeight * actions.size + 16.dp
            val density = androidx.compose.ui.platform.LocalDensity.current
            fun holdMenu() = HoldMenu(
                start = { show(tabs[it].route) },
                move = { point, travel, released ->
                    // The press stays on the original (stationary) touch plane throughout the morph.
                    val localX = with(density) { point.x.toDp() }
                    val x = if (rtl) bar - 4.dp - localX else 4.dp + localX
                    val y = with(density) { point.y.toDp() } + 4.dp
                    val top = menuHeight - 8.dp
                    val slot = kotlin.math.floor((top - y) / rowHeight).toInt()
                    val moved = travel > with(density) { 12.dp.toPx() }
                    val next = if (moved && x in 0.dp..menuWidth && slot in actions.indices) slot else -1
                    if (next != hovered && next >= 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lastRow = next
                    }
                    hovered = next
                    if (released) {
                        if (next >= 0) pick(actions[next])
                        else if (moved) close()
                    }
                }, cancel = ::close
            )

            val dark = BrewColors.isDark
            val orange = Color(0xFFE9682D).copy(alpha = if (currentRoute == "maker") .96f else .86f)
            val moving = expanded || phase.isRunning || phase.value > .001f
            val neck = 4f * progress * (1f - progress)
            val width = bar * (1f - .16f * neck)
            val height = 62.dp + (menuHeight - 62.dp) * progress
            val x = (bar - width) / 2
            val radius = 31.dp - 2.dp * wide
            val shape = GlassShape(radius)
            DockPlate(Modifier.offset(x).size(width, height), shape, hazeState, moving, progress, neck)
            // Leave the original hit targets fixed even as the visible plate pinches and rises.
            LiquidSelection(labels, selected, { onNavigate(tabs[it].route) },
                Modifier.size(bar, 62.dp).padding(4.dp), hazeState, holdMenu(), expanded,
                visual = Modifier.graphicsLayer {
                    alpha = 1f - ramp(progress / .60f)
                    scaleX = 1f - neck * .15f
                    scaleY = scaleX
                    val blur = 7.dp.toPx() * progress
                    renderEffect = if (Build.VERSION.SDK_INT >= 31 && alpha > 0f && blur >= 1f)
                        BlurEffect(blur, blur, TileMode.Decal) else null
                }) { index, active, lens ->
                DockGlyph(tabs[index].icon, if (active) BrewColors.LimeDeep else BrewColors.Ink, index, lens)
            }
            Box(Modifier.align(Alignment.BottomEnd).size(62.dp)
                .shadow(3.dp, CircleShape).clip(CircleShape)
                .clickable(enabled = !expanded, role = Role.Button) { onNavigate("maker") }
                .semantics { contentDescription = "调一杯"; this.selected = currentRoute == "maker" },
                contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().glassSurface(hazeState, CircleShape, GlassBlur.ACTION, orange, tone = false))
                Image(painterResource(R.drawable.dock_maker), null, Modifier.size(34.dp))
            }
            if (expanded) Box(Modifier.zIndex(3f).fillMaxWidth().height(62.dp)
                .clickable(indication = null, interactionSource = null) { close() }
                .clearAndSetSemantics { })
            if (moving) {
                val row by animateFloatAsState(lastRow.toFloat(), spring(.82f, 1150f), label = "shortcut lens")
                val emphasis by animateFloatAsState(if (hovered >= 0) 1f else 0f,
                    spring(.87f, 950f), label = "shortcut selection")
                // Keep text at its normal aspect ratio; expose the rows through the growing shell.
                Box(Modifier.zIndex(4f).offset(x).size(width, height).clip(shape)
                    .graphicsLayer { alpha = ramp((progress - .2f) / .8f)
                        val blur = (7.dp.toPx() * (1f - progress))
                        renderEffect = if (Build.VERSION.SDK_INT >= 31 && alpha > 0f && blur >= 1f)
                            BlurEffect(blur, blur, TileMode.Decal) else null }) {
                    Box(Modifier.align(Alignment.BottomCenter)
                        .requiredSize(menuWidth, menuHeight).graphicsLayer {
                            scaleX = 1f + .10f * (1f - wide)
                            scaleY = scaleX
                        }.padding(8.dp)) {
                        Box(Modifier.fillMaxWidth().height(rowHeight).graphicsLayer {
                                alpha = emphasis.coerceIn(0f, 1f)
                                translationY = rowHeight.toPx() * row.coerceIn(0f, actions.lastIndex.toFloat())
                            }
                            .glassSurface(hazeState, CircleShape, GlassBlur.ACTION,
                                Color.White.copy(alpha = if (dark) .14f else .57f),
                                lift = .38f, tone = false))
                        Column {
                            actions.forEachIndexed { i, item ->
                                Row(Modifier.fillMaxWidth().height(rowHeight)
                                    .graphicsLayer { translationY = (1f - progress) * (actions.lastIndex - i) * 12.dp.toPx() }
                                    .clip(CircleShape).clickable(enabled = expanded) { pick(item) }
                                    .padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    QuickSymbol(item)
                                    Text(item.title, color = BrewColors.Ink, fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockPlate(
    modifier: Modifier, shape: GlassShape, scene: HazeState?, moving: Boolean,
    progress: Float, neck: Float
) {
    // Only a menu morph resizes the plate. Tapping a slot moves the lens
    // independently, while scrolling content remains live under the whole bar.
    Box(modifier
        .shadow(if (Build.VERSION.SDK_INT >= 33) 4.dp * progress else 3.dp + 6.dp * progress, shape, clip = false)
        .glassSurface(scene, shape, if (moving) GlassBlur.POPUP else GlassBlur.DOCK,
            deflection = -neck * .92f))
}

@Composable
fun HyperBottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    CompositionLocalProvider(LocalFloatingAction provides true) {
        Row(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp), content = content)
    }
}
