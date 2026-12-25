@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.brewkin.beanbook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.brewkin.beanbook.ui.theme.BrewColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
private fun GlassThumb(track: HazeState, lift: State<Float>, compact: Boolean = false) {
    val up by lift
    val tint = Color.White.copy(alpha = if (BrewColors.isDark) .13f else .45f)
    Box(Modifier.size(if (compact) 26.dp else 34.dp, 26.dp)
        .graphicsLayer {
            scaleX = 1f + up * .23f
            scaleY = 1f + up * .31f
            shape = GlassCapsule
            shadowElevation = (1f + 2f * up).dp.toPx()
        }
        .glassSurface(track, GlassCapsule, GlassBlur.TRACK, tint, lift = 1f,
            tone = false, clearInput = true)
        .drawWithContent {
            drawContent()
            drawRect(Color.White, alpha = (1f - up) * (.23f / (1f - tint.alpha)))
        })
}

// The same track is drawn once underneath the thumb and sampled by the lens.
// No touch handling is added to the thumb: Slider owns taps, keys and TalkBack.
@Composable
internal fun GlassSlider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0
) {
    val interactions = remember { MutableInteractionSource() }
    val track = remember { HazeState() }
    val motion = rememberSelectionMotion(1, 0)
    LaunchedEffect(enabled, interactions) {
        if (!enabled) {
            motion.release()
            return@LaunchedEffect
        }
        interactions.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press, is DragInteraction.Start -> motion.press()
                is PressInteraction.Release, is PressInteraction.Cancel,
                is DragInteraction.Stop, is DragInteraction.Cancel -> motion.release()
            }
        }
    }
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
        .coerceAtLeast(.0001f)).coerceIn(0f, 1f)
    Slider(value = value, onValueChange = onValueChange, enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp).graphicsLayer { alpha = if (enabled) 1f else .38f },
        steps = steps, valueRange = valueRange, interactionSource = interactions,
        thumb = { GlassThumb(track, motion.lift) },
        track = {
            Box(Modifier.fillMaxWidth().height(28.dp).hazeSource(track), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth().height(6.dp).background(BrewColors.Ink.copy(alpha = .17f), CircleShape))
                Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(BrewColors.Lime, CircleShape))
            }
        })
}

@Composable
internal fun GlassSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val track = remember { HazeState() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val travel = with(LocalDensity.current) { 22.dp.toPx() }
    val end = if (checked) 1 else 0
    val motion = rememberSelectionMotion(2, end)
    val state = rememberDraggableState {
        val x = (motion.position + it / travel).coerceIn(0f, 1f)
        motion.drag(x, if (x >= .5f) 1 else 0)
    }
    val latestEnd by rememberUpdatedState(end)
    LaunchedEffect(interaction) {
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> motion.press(latestEnd)
                is PressInteraction.Cancel, is PressInteraction.Release ->
                    if (motion.preview >= 0) motion.release(latestEnd)
            }
        }
    }
    val idle = BrewColors.Ink.copy(alpha = .18f)
    val active = BrewColors.Lime
    Box(Modifier.size(54.dp, 48.dp).toggleable(checked, interaction, null, role = Role.Switch,
        onValueChange = {
            motion.press(1 - end, true)
            motion.release(1 - end)
            onCheckedChange(it)
        }).draggable(state, Orientation.Horizontal,
        interactionSource = interaction, reverseDirection = rtl, onDragStarted = { motion.press(end, true) },
        onDragStopped = {
            val next = if (motion.position >= .5f) 1 else 0
            motion.release(next)
            if (next != end) onCheckedChange(next == 1)
        }),
        contentAlignment = Alignment.CenterStart) {
        Box(Modifier.size(54.dp, 32.dp).hazeSource(track).drawBehind {
            drawRoundRect(androidx.compose.ui.graphics.lerp(idle, active, motion.position),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
        })
        Box(Modifier.graphicsLayer {
            translationX = (3.dp.toPx() + travel * motion.position) * (if (rtl) -1 else 1)
        }) {
            GlassThumb(track, motion.lift, compact = true)
        }
    }
}
