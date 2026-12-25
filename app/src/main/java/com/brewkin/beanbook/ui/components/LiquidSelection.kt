package com.brewkin.beanbook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawOutline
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
    cell: @Composable BoxScope.(index: Int, active: Boolean, lens: LensGeometry) -> Unit
) {
    if (labels.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val latestSelect by rememberUpdatedState(select)
    val hold by rememberUpdatedState(menu)
    val count = labels.size
    val latestIndex by rememberUpdatedState(selectedIndex)
    val motion = rememberSelectionMotion(count, selectedIndex)
    val active = if (motion.preview >= 0) motion.preview else selectedIndex
    val lift = motion.lift
    val up by lift
    val gestures = Modifier.pointerInput(motion, rtl, menu != null) {
        awaitEachGesture {
            val first = awaitFirstDown()
            val step = size.width.toFloat() / count
            val slot = if (menu == null) step else maxOf(step, minOf(76.dp.toPx(),step*1.18f))
            val stride = if (count > 1) (size.width - slot)/(count-1) else step
            fun position(p: Offset): Float {
                val x = if (rtl) size.width - p.x else p.x
                return ((x - slot/2) / stride.coerceAtLeast(1f)).coerceIn(0f, count - 1f)
            }
            val origin = position(first.position).roundToInt()
            val slop = viewConfiguration.touchSlop
            val holdTime = viewConfiguration.longPressTimeoutMillis
            var dragging = false
            var choosing = false
            var finished = false
            var previous = origin
            var commit = -1
            motion.press(origin, latestIndex >= 0)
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
                        motion.release(latestIndex)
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
                        motion.drag(position, position.roundToInt(), change.uptimeMillis)
                        if (position.roundToInt() != previous) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            previous = position.roundToInt()
                        }
                    }
                    if (!change.pressed) {
                        change.consume()
                        if (change.position.y in -slop..(size.height + slop) &&
                            change.position.x in -slop..(size.width + slop)) commit = previous
                        break
                    }
                }
            } finally {
                if (!choosing) motion.release(if (commit >= 0) commit else latestIndex)
                if (choosing && !finished) hold?.cancel()
            }
            if (commit >= 0) latestSelect(commit)
        }
    }
    BoxWithConstraints(modifier.then(gestures).selectableGroup().then(visual)) {
        val width = maxWidth / count
        val dock = menu != null
        val resting = if (dock) maxOf(width, minOf(76.dp, width*1.18f)) else width
        val stride = if (count > 1) (maxWidth - resting) / (count - 1) else 0.dp
        val growth = if (dock) 20.dp / resting else .10f
        val geometry = remember(motion, stride, resting, maxHeight, rtl) {
            LensGeometry(motion, if (rtl) -stride else stride, resting, maxHeight, growth)
        }
        if (count > 1) {
            val dark = BrewColors.isDark
            val restingTint = when {
                dark -> Color.White.copy(alpha = if (dock) .135f else .32f)
                dock -> Color.Black.copy(alpha = .09f)
                else -> Color.White.copy(alpha = .64f)
            }
            Box(Modifier.width(resting).fillMaxHeight().graphicsLayer {
                    translationX = stride.toPx() * motion.position * (if (rtl) -1 else 1)
                    alpha = if (active < 0) up else 1f
                    val elongation = motion.stretch
                    scaleX = 1f + up * (growth + elongation)
                    scaleY = 1f + up * ((if (dock) .37f else .22f) - elongation * .68f)
                    shadowElevation = 2.dp.toPx() * up
                    shape = GlassCapsule
                }.drawWithCache {
                    val outline = GlassCapsule.createOutline(size, layoutDirection, this)
                    onDrawBehind { drawOutline(outline, restingTint, 1f - up) }
                }) {
                // At rest the selection shares the refracted scene below it.
                // Only the raised thumb needs a second moving optical boundary.
                MovingThumb(Modifier.matchParentSize(), source, dock, lift)
            }
        }
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                Box(Modifier.weight(1f).fillMaxHeight().graphicsLayer {
                    val proximity = (1f - abs(index - motion.position)).coerceAtLeast(0f)
                    val shift = (resting - width) * .5f + (stride - width) * index
                    translationX = shift.toPx() * (if (rtl) -1 else 1)
                    scaleX = 1f + proximity * up * (if (dock) .15f else .055f)
                    scaleY = scaleX
                }.semantics(mergeDescendants = true) {
                    if (hidden) hideFromAccessibility()
                    if (menu != null) contentDescription = label
                    role = if (count == 1) Role.Button else Role.Tab
                    selected = selectedIndex == index
                    onClick { latestSelect(index); true }
                    if (menu != null) onLongClick("快捷操作") { hold?.start(index); true }
                }, contentAlignment = Alignment.Center) { cell(index, index == active, geometry) }
            }
        }
    }
}

@Composable
private fun MovingThumb(
    modifier: Modifier, source: HazeState?, dock: Boolean, lift: State<Float>
) {
    // Retain the lens between gestures. Travel moves its live sampling window;
    // lift crossfades the optics with the resting tint without changing the shader.
    val visible by remember(lift) { derivedStateOf { lift.value > .001f } }
    Box(modifier.graphicsLayer { alpha = lift.value }
        .drawWithCache { onDrawWithContent { if (visible) drawContent() } }
        .glassSurface(source, GlassCapsule, if (dock) GlassBlur.BACKDROP else GlassBlur.TRACK,
            lift = 1f, castShadow = false))
}

@Composable
fun <T> GlassSegments(
    items: List<T>, selected: T, label: (T) -> String,
    modifier: Modifier = Modifier.fillMaxWidth(), onSelected: (T) -> Unit
) {
    val names = items.map(label)
    val height = 36.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    GlassOptionStrip(names, items.indexOf(selected), { onSelected(items[it]) }, modifier, height) { index, active ->
        Text(names[index], color = if (active) BrewColors.Ink else BrewColors.InkSoft,
            fontSize = if (items.size > 4 || names[index].length > 10) 12.sp else 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1, letterSpacing = 0.sp)
    }
}

// Freestanding strips use the dock's own plate. Inside a card or sheet the
// parent is already the plate; only the small movable thumb refracts there.
@Composable
internal fun GlassOptionStrip(
    labels: List<String>, selected: Int, onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(), height: Dp = 48.dp,
    cell: @Composable BoxScope.(Int, Boolean) -> Unit
) {
    val source = LocalBackdropHaze.current
    val inside = LocalInsideSurface.current
    Box(modifier.height(height).padding(vertical = 2.dp)) {
        val track = BrewColors.Ink.copy(alpha = if (BrewColors.isDark) .12f else .07f)
        if (inside) Box(Modifier.matchParentSize().background(track, GlassCapsule))
        else Box(Modifier.matchParentSize().glassSurface(source, GlassCapsule, GlassBlur.BACKDROP, track))
        LiquidSelection(labels, selected, onSelected, Modifier.fillMaxSize().padding(2.dp), source) { i, active, _ ->
            cell(i, active)
        }
    }
}
