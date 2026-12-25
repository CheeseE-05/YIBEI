@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.brewkin.beanbook.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.brewkin.beanbook.ui.theme.BrewColors
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputSharing
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

// Separate the presenting window from the surface it presents. A nested picker
// samples the sheet, never itself or the standalone wallpaper.
internal val LocalWindowScene = compositionLocalOf<HazeState?> { null }
internal val LocalGlassPlate = compositionLocalOf<HazeState?> { null }

// Observe visibility here so opening a sheet doesn't recompose its presenter.
@Composable
internal fun SheetHost(visible: State<Boolean>, content: @Composable () -> Unit) {
    if (visible.value) content()
}

@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun GlassPanel(radius: Float, content: @Composable ColumnScope.() -> Unit) {
    val scene = LocalWindowScene.current
    val presented = remember { HazeState() }
    val shape = GlassShape(radius.dp)
    val plate = remember { HazeState() }
    CompositionLocalProvider(LocalInsideSurface provides true,
        LocalWindowScene provides presented, LocalBackdropHaze provides plate,
        LocalGlassPlate provides plate, LocalPageEntrance provides null) {
        Box(Modifier.clip(shape).hazeSource(presented)) {
            // Only the clipped plate is shared. Controls sample the same live
            // refraction without replaying the entire window for every button.
            Box(Modifier.matchParentSize().hazeSource(plate, inputSharing = HazeInputSharing.Auto)
                .glassSurface(scene, shape, GlassBlur.SHEET))
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
internal fun GlassSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest, sheetState = sheetState,
        containerColor = Color.Transparent, contentColor = BrewColors.Ink,
        scrimColor = Color.Black.copy(alpha = .21f), dragHandle = null,
        shape = GlassShape(32.dp), tonalElevation = 0.dp,
        modifier = Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        GlassPanel(32f) {
            val moving by remember(sheetState) {
                derivedStateOf { sheetState.currentValue != sheetState.targetValue }
            }
            val lift by animateFloatAsState(if (moving) 1f else 0f, spring(.66f, 640f), label = "sheet grip")
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp)
                .size(40.dp, 5.dp).graphicsLayer { scaleX = 1f + .21f * lift; scaleY = 1f + .34f * lift }
                .glassSurface(LocalBackdropHaze.current, CircleShape, 1f,
                    BrewColors.Ink.copy(alpha = .39f), tone = false))
            content()
        }
    }
}

@Composable
internal fun GlassDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismissRequest) {
        CompositionLocalProvider(LocalPageEntrance provides null) {
            Box(Modifier.fillMaxWidth()) { GlassPanel(28f) { content() } }
        }
    }
}

// Keep Material's sizing, focus, IME, back handling and accessibility. Only the
// background is replaced. The optics pass must never distort text or input fields.
@Composable
private fun floatingSurface(radius: Int): Modifier = Modifier
    .glassPlate(GlassShape(radius.dp), BrewColors.Card, window = true)

@Composable
internal fun GlassAlert(
    onDismissRequest: () -> Unit, title: @Composable () -> Unit, text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit, dismissButton: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalInsideSurface provides true) {
        AlertDialog(
            onDismissRequest = onDismissRequest, title = title, text = text,
            confirmButton = confirmButton, dismissButton = dismissButton,
            modifier = floatingSurface(28), containerColor = Color.Transparent,
            titleContentColor = BrewColors.Ink, textContentColor = BrewColors.InkSoft,
            shape = GlassShape(28.dp), tonalElevation = 0.dp
        )
    }
}

@Composable
internal fun GlassMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalInsideSurface provides true) {
        DropdownMenu(
            expanded = expanded, onDismissRequest = onDismissRequest, content = content,
            modifier = floatingSurface(22), shape = GlassShape(22.dp),
            containerColor = Color.Transparent, tonalElevation = 0.dp, shadowElevation = 8.dp
        )
    }
}

@Composable
internal fun GlassDateDialog(
    state: DatePickerState, onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit, dismissButton: @Composable () -> Unit
) {
    val colors = DatePickerDefaults.colors(containerColor = Color.Transparent)
    CompositionLocalProvider(LocalInsideSurface provides true) {
        DatePickerDialog(
            onDismissRequest = onDismissRequest, confirmButton = confirmButton, dismissButton = dismissButton,
            modifier = floatingSurface(28), colors = colors, tonalElevation = 0.dp, shape = GlassShape(28.dp)
        ) { DatePicker(state = state, colors = colors) }
    }
}

@Composable
internal fun GlassTextButton(
    onClick: () -> Unit, enabled: Boolean = true, content: @Composable RowScope.() -> Unit
) {
    TextButton(onClick = onClick, enabled = enabled, content = content,
        modifier = Modifier.padding(horizontal = 3.dp).lens(CircleShape, control = true))
}
