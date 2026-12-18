package com.brewkin.beanbook.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
    val icon: @Composable (Modifier, Color) -> Unit
)

enum class QuickAction(val title: String) {
    CAPACITY("杯型与容量"), BEANS("选择咖啡豆"), INGREDIENT("自定义原料"), NEW_BEAN("添加咖啡豆"),
    SETTINGS("设置与数据"), RECIPE("查看最近一杯"), CARD("为最近一杯制作随杯卡"), STATS("冲煮统计"),
    SHELF("查看豆仓"), MENU("配方日记")
}

private fun shortcuts(route: String, recipes: Boolean) = when (route) {
    "maker" -> listOf(QuickAction.INGREDIENT,QuickAction.BEANS,QuickAction.CAPACITY)
    "beans" -> listOf(QuickAction.NEW_BEAN,QuickAction.BEANS,QuickAction.SHELF)
    "home" -> listOf(QuickAction.NEW_BEAN,QuickAction.STATS,QuickAction.SETTINGS)
    "booklet" -> if (recipes) listOf(QuickAction.RECIPE,QuickAction.CARD,QuickAction.SETTINGS)
        else listOf(QuickAction.CAPACITY,QuickAction.MENU,QuickAction.SETTINGS)
    else -> listOf(QuickAction.SHELF,QuickAction.MENU,QuickAction.SETTINGS)
}

@Composable
private fun QuickSymbol(action: QuickAction) {
    val modifier = Modifier.size(21.dp)
    val ink = BrewColors.Ink
    when (action) {
        QuickAction.CAPACITY, QuickAction.SETTINGS -> SlidersIcon(modifier,ink)
        QuickAction.SHELF, QuickAction.BEANS -> BeanIcon(modifier,ink)
        QuickAction.NEW_BEAN -> PlusIcon(modifier,ink)
        QuickAction.STATS -> ChartIcon(modifier,ink)
        QuickAction.INGREDIENT -> CupIcon(modifier,ink)
        QuickAction.CARD -> Image(painterResource(R.drawable.tasting_pass),null,modifier)
        else -> BookIcon(modifier,ink)
    }
}

private fun ramp(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
fun HyperTabBar(
    tabs: List<HyperTabItem>, currentRoute: String?, onNavigate: (String) -> Unit,
    hasRecipes: Boolean, onAction: (QuickAction) -> Unit, modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember(currentRoute) { mutableStateOf(false) }
    // Keep the source and rows alive until the reverse spring has finished.
    var origin by remember { mutableStateOf("maker") }
    var hovered by remember { mutableIntStateOf(-1) }
    var lastRow by remember { mutableIntStateOf(2) }
    val actions = shortcuts(origin, hasRecipes)
    val phase by animateFloatAsState(if (expanded) 1f else 0f, spring(.73f, 390f), label = "menu morph")
    val progress = phase.coerceIn(0f, 1f)
    val fromCup = origin == "maker"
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
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        if (expanded) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .13f * progress))
            .clickable(indication = null, interactionSource = null, onClickLabel = "关闭快捷菜单") { close() })
        BoxWithConstraints(Modifier.navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 8.dp)
            .widthIn(max = 470.dp).fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
            val full = maxWidth
            val bar = full - 74.dp
            val cell = (bar - 10.dp) / tabs.size
            val menuWidth = minOf(full, 256.dp)
            val menuHeight = rowHeight * actions.size + 14.dp
            val anchor = if (fromCup) full - 31.dp else
                5.dp + cell * (tabs.indexOfFirst { it.route == origin }.coerceAtLeast(0) + .5f)
            val left = (anchor - menuWidth / 2).coerceIn(0.dp, full - menuWidth)
            val bottom = if (fromCup) 0.dp else 74.dp
            val density = androidx.compose.ui.platform.LocalDensity.current
            fun holdMenu(cup: Boolean) = HoldMenu(
                start = { show(if (cup) "maker" else tabs[it].route) },
                move = { point, travel, released ->
                    // The press stays on the original (stationary) touch plane throughout the morph.
                    val localX = with(density) { point.x.toDp() }
                    val x = if (cup) full - 62.dp + (if (rtl) 62.dp - localX else localX)
                        else if (rtl) bar - 5.dp - localX else 5.dp + localX
                    val y = with(density) { point.y.toDp() } + if (cup) 0.dp else 5.dp
                    val top = bottom + menuHeight - 7.dp
                    val slot = kotlin.math.floor((top - y) / rowHeight).toInt()
                    val moved = travel > with(density) { 12.dp.toPx() }
                    val next = if (moved && x in left..(left + menuWidth) && slot in actions.indices) slot else -1
                    if (next != hovered && next >= 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lastRow = next
                    }
                    hovered = next
                    if (released) {
                        if (next >= 0) pick(actions[next])
                        else if (moved && (y > bottom || y < 0.dp || x !in 0.dp..full)) close()
                    }
                }, cancel = ::close
            )

            val paper = if (BrewColors.isDark) Color(0xFF353539) else BrewColors.Paper
            val orange = Color(0xFFE9682D).copy(alpha = if (currentRoute == "maker") .97f else .9f)
            val veil = paper.copy(alpha = when {
                Build.VERSION.SDK_INT < 31 -> .97f
                BrewColors.isDark -> .34f
                else -> .25f
            })
            val fading = 1f - ramp(progress / .44f)
            val inactive = 1f - progress * .46f
            val navAlpha = if (fromCup) inactive else fading
            val cupAlpha = if (fromCup) fading else inactive
            val moving = expanded || progress > 0f
            if (fromCup || !moving) {
                Box(Modifier.size(bar, 62.dp).shadow(8.dp, CircleShape).clip(CircleShape)
                    .refractDock().liquidGlass(hazeState, 15).background(veil))
            }
            // The source and menu are one refracting surface. Pull its shoulders inward
            // towards the pressed icon before letting the width settle at the menu edge.
            val neck = 4f * progress * (1f - progress)
            val startWidth = if (fromCup) 62.dp else bar
            val startX = if (fromCup) full - 62.dp else 0.dp
            val width = (startWidth + (menuWidth - startWidth) * progress) * (1f - neck * .18f)
            val height = 62.dp + (menuHeight - 62.dp) * phase.coerceAtLeast(0f)
            val center = startX + startWidth / 2
            val x = (center + (left + menuWidth / 2 - center) * progress +
                (anchor - center) * (.19f * neck) - width / 2).coerceIn(0.dp, full - width)
            val rise = bottom * progress
            val shape = RoundedCornerShape(31.dp + 5.dp * neck)
            if (moving) {
                val startColor = if (fromCup) orange else veil
                val finalColor = paper.copy(alpha = if (Build.VERSION.SDK_INT >= 31) .48f else .97f)
                // The expanding cup must occlude the tabs as it passes over them.
                Box(Modifier.zIndex(if (fromCup) 1f else 0f).offset(x, -rise).size(width, height)
                    .shadow(8.dp + 10.dp * progress, shape).clip(shape)
                    .refractDock(31f + 5f * neck, neck * if (fromCup) .92f else -.92f)
                    .liquidGlass(hazeState, 18)
                    .background(androidx.compose.ui.graphics.lerp(startColor, finalColor, ramp(progress / .8f))))
            }
            // Leave the original hit targets fixed even as the visible plate pinches and rises.
            LiquidSelection(tabs.map { it.label }, selected, { onNavigate(tabs[it].route) },
                Modifier.size(bar, 62.dp).padding(5.dp), hazeState, holdMenu(false), expanded,
                visual = Modifier.graphicsLayer {
                    alpha = navAlpha
                    if (!fromCup) {
                        translationY = -rise.toPx()
                        scaleX = 1f - neck * .15f
                        scaleY = scaleX
                    }
                }) { index, active ->
                tabs[index].icon(Modifier.size(24.dp), if (active) BrewColors.LimeDeep else BrewColors.Ink)
            }
            LiquidSelection(listOf("调一杯"), if (currentRoute == "maker") 0 else -1, { onNavigate("maker") },
                Modifier.zIndex(2f).align(Alignment.BottomEnd).size(62.dp), hazeState, holdMenu(true), expanded,
                visual = Modifier.graphicsLayer {
                    alpha = cupAlpha
                    if (fromCup) {
                        translationY = -rise.toPx()
                        translationX = (x + width / 2 - anchor).toPx() * if (rtl) -1 else 1
                    }
                }) { _, _ ->
                if (!fromCup || !moving) {
                    Box(Modifier.fillMaxSize().shadow(7.dp, CircleShape).clip(CircleShape)
                        .refractDock().liquidGlass(hazeState, 15).background(orange))
                }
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
                Box(Modifier.zIndex(4f).offset(x, -rise).size(width, height).clip(shape)
                    .graphicsLayer { alpha = ramp((progress - .24f) / .66f) }) {
                    Box(Modifier.align(Alignment.BottomCenter)
                        .requiredSize(menuWidth, menuHeight).padding(7.dp)) {
                        if (emphasis > 0f) Box(Modifier.offset(y = rowHeight * row)
                            .fillMaxWidth().height(rowHeight).graphicsLayer { alpha = emphasis }
                            .clip(CircleShape).refractDock(rowHeight.value / 2, lastRow - row)
                            .liquidGlass(hazeState, 20).background(BrewColors.Lime.copy(alpha = .23f)))
                        Column {
                            actions.forEachIndexed { i, item ->
                                Row(Modifier.fillMaxWidth().height(rowHeight)
                                    .graphicsLayer { translationY = (1f - progress) * (2 - i) * 12.dp.toPx() }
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
fun HyperBottomActionBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp), content = content)
}
