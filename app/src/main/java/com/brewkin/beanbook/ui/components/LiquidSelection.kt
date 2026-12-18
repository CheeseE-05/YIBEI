package com.brewkin.beanbook.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.brewkin.beanbook.ui.theme.BrewColors
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt

internal class HoldMenu(
    val start: (Int) -> Unit,
    val move: (Offset, Float, Boolean) -> Unit,
    val cancel: () -> Unit
)

/** A tap, a scrub and a held menu share one pointer. Only release commits a page change. */
@Composable
internal fun LiquidSelection(
    labels: List<String>, selectedIndex: Int, select: (Int) -> Unit, modifier: Modifier,
    source: HazeState?, menu: HoldMenu? = null, hidden: Boolean = false, visual: Modifier = Modifier,
    cell: @Composable BoxScope.(index: Int, active: Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val latestSelect by rememberUpdatedState(select)
    val hold by rememberUpdatedState(menu)
    val count = labels.size
    var finger by remember { mutableStateOf<Float?>(null) }
    val target = finger ?: selectedIndex.coerceAtLeast(0).toFloat()
    val active = finger?.roundToInt() ?: selectedIndex
    val lens by animateFloatAsState(target, spring(if (finger == null) .72f else .89f,
        if (finger == null) 490f else 1850f), label = "lens position")
    val lift by animateFloatAsState(if (finger == null) 0f else 1f, spring(.68f, 640f), label = "lens lift")
    val gestures = Modifier.pointerInput(count, rtl, menu != null) {
        awaitEachGesture {
            val first = awaitFirstDown()
            val step = size.width.toFloat() / count
            fun position(p: Offset): Float {
                val x = if (rtl) size.width - p.x else p.x
                return (x / step - .5f).coerceIn(0f, count - 1f)
            }
            val origin = position(first.position).roundToInt()
            val slop = viewConfiguration.touchSlop
            val holdTime = viewConfiguration.longPressTimeoutMillis
            var dragging = false
            var choosing = false
            var finished = false
            var previous = origin
            if (menu != null) finger = origin.toFloat()
            try {
                while (true) {
                    val event = if (dragging || choosing || hold == null) awaitPointerEvent()
                    else withTimeoutOrNull(holdTime) {
                        // Small stationary movements must not restart the hold timer.
                        var next = awaitPointerEvent()
                        while (next.changes.size == 1 && next.changes.first().let {
                            it.pressed && !it.isConsumed && it.uptimeMillis - first.uptimeMillis < holdTime &&
                                (it.position - first.position).getDistance() <= slop
                        }) next = awaitPointerEvent()
                        next
                    }
                    // The UI thread may receive a batch after a slow frame. Honour the
                    // time spent down, even when the up event beats the timer callback.
                    val change = event?.changes?.singleOrNull()
                    if (event != null && (change == null || change.id != first.id || change.isConsumed)) break
                    if (!choosing && !dragging && hold != null &&
                        (change == null || change.uptimeMillis - first.uptimeMillis >= holdTime)) {
                        choosing = true
                        hold?.start(origin)
                    }
                    if (change == null) continue
                    val delta = change.position - first.position
                    if (choosing) {
                        change.consume()
                        hold?.move(Offset(change.position.x, size.height - change.position.y),
                            delta.getDistance(), !change.pressed)
                        if (!change.pressed) {
                            finished = true
                            break
                        }
                        continue
                    }
                    if (!dragging && delta.getDistance() > slop) {
                        if (count == 1 || abs(delta.y) > abs(delta.x)) break
                        dragging = true
                    }
                    if (dragging) {
                        change.consume()
                        val position = position(change.position)
                        finger = position
                        if (position.roundToInt() != previous) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            previous = position.roundToInt()
                        }
                    }
                    if (!change.pressed) {
                        change.consume()
                        if (change.position.y in -slop..(size.height + slop) &&
                            change.position.x in -slop..(size.width + slop)) latestSelect(previous)
                        break
                    }
                }
            } finally {
                finger = null
                if (choosing && !finished) hold?.cancel()
            }
        }
    }
    BoxWithConstraints(modifier.then(gestures).selectableGroup().then(visual)) {
        val width = maxWidth / count
        val displacement = (target - lens).coerceIn(-1f, 1f)
        if (count > 1 && active >= 0) {
            val tone = if (BrewColors.isDark) Color.White else Color(0xFF674D38)
            Box(Modifier.offset { IntOffset((width.toPx() * lens).roundToInt(), 0) }
                .width(width).fillMaxHeight().graphicsLayer {
                    scaleX = 1f + .08f * lift + .16f * abs(displacement)
                    scaleY = 1f + .14f * lift - .06f * abs(displacement)
                }.shadow(5.dp * lift, CircleShape).clip(CircleShape)
                .refractDock(maxHeight.value / 2, displacement + lift * (lens / (count - 1) - .5f))
                .liquidGlass(source, 18)
                .background(tone.copy(alpha = if (BrewColors.isDark) .15f else .105f))
                .background(BrewColors.Lime.copy(alpha = .13f * lift)))
        }
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val proximity = (1f - abs(index - lens)).coerceAtLeast(0f)
                Box(Modifier.weight(1f).fillMaxHeight().graphicsLayer {
                    scaleX = 1f + proximity * lift * .075f
                    scaleY = scaleX
                }.semantics(mergeDescendants = true) {
                    if (hidden) hideFromAccessibility()
                    if (menu != null) contentDescription = label
                    role = if (count == 1) Role.Button else Role.Tab
                    selected = selectedIndex == index
                    onClick { latestSelect(index); true }
                    if (menu != null) onLongClick("快捷操作") { hold?.start(index); true }
                }, contentAlignment = Alignment.Center) { cell(index, index == active) }
            }
        }
    }
}

@Composable
fun <T> GlassSegments(
    items: List<T>, selected: T, label: (T) -> String,
    modifier: Modifier = Modifier.fillMaxWidth(), onSelected: (T) -> Unit
) {
    val names = items.map(label)
    LiquidSelection(names, items.indexOf(selected), { onSelected(items[it]) },
        modifier.height(42.dp).lens(CircleShape, BrewColors.Card).padding(4.dp),
        LocalBackdropHaze.current) { index, active ->
        Text(names[index], color = if (active) BrewColors.Ink else BrewColors.InkSoft,
            fontSize = if (items.size > 4) 12.sp else 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1, letterSpacing = 0.sp)
    }
}
