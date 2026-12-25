package com.brewkin.beanbook.ui

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import com.brewkin.beanbook.ui.components.LocalPageEntrance
import com.brewkin.beanbook.ui.components.LocalRetainArrival
import java.time.LocalDate
import kotlinx.coroutines.delay

/** Navigation owns back progress (including a cancelled gesture), while the activity
 * owns the tab layouts. Popping no longer recreates each lazy item and its shaders. */
@Stable
internal class PrimaryScene(private val direction: Float = -1f) {
    private var arrival by mutableStateOf<State<Float>?>(null)
    private var opacity by mutableStateOf<State<Float>?>(null)
    val entrance = derivedStateOf { arrival?.value ?: 1f }

    @Composable
    fun Bind(transition: Transition<EnterExitState>) {
        val progress = transition.animateFloat(
            transitionSpec = { spring(.87f, 186.57f, .001f) }, label = "Primary page return"
        ) { if (it == EnterExitState.PreEnter) 0f else 1f }
        val fade = transition.animateFloat(
            transitionSpec = {
                if (targetState == EnterExitState.PostExit) tween(140)
                else spring(.87f, 186.57f)
            }, label = "Primary page visibility"
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        DisposableEffect(transition) {
            arrival = progress
            opacity = fade
            onDispose {
                if (arrival === progress) {
                    arrival = null
                    opacity = null
                }
            }
        }
    }

    @Composable
    fun Viewport(interactive: Boolean, content: @Composable () -> Unit) {
        RetainedLayer(
            placed = { arrival != null }, interactive = interactive,
            transform = Modifier.graphicsLayer { alpha = (opacity?.value ?: 0f).coerceIn(0f, 1f) }
                .drawWithContent {
                    translate(left = direction * size.width / 14f * (1f - entrance.value)) {
                        this@drawWithContent.drawContent()
                    }
                }.graphicsLayer(), content = content
        )
    }
}

internal data class FormPage(val route: String, val beanId: String? = null)

/** One measured but unplaced form at most. Only warm a direct next step, never
 * history, dialogs or the editor's draft. Drop the whole edit session on pop. */
@Stable
internal class FormStage {
    private val scene = PrimaryScene(direction = 1f)
    private var active by mutableStateOf<NavBackStackEntry?>(null)
    private var prepared by mutableStateOf<FormPage?>(null)
    private var lastTouch = 0L
    private var held = false

    fun onTouch(down: Boolean) {
        held = down
        lastTouch = android.os.SystemClock.uptimeMillis()
    }

    fun isIdle() = !held && android.os.SystemClock.uptimeMillis() - lastTouch >= 800

    @Composable
    fun Bind(entry: NavBackStackEntry, transition: Transition<EnterExitState>) {
        scene.Bind(transition)
        DisposableEffect(entry) {
            active = entry
            prepared = null
            onDispose { if (active === entry) active = null }
        }
    }

    @Composable
    fun Viewport(
        top: NavBackStackEntry?, tab: String,
        content: @Composable (FormPage, NavBackStackEntry?) -> Unit
    ) {
        val route = top?.destination?.route
        val upcoming = when {
            route == "home" && tab == "stats" -> FormPage("settings")
            route == "home" && (tab == "beans" || tab == "home") -> FormPage("beanEdit")
            route == "bean/{beanId}" -> FormPage("beanEdit/{beanId}", top.arguments?.getString("beanId"))
            else -> null
        }
        val entry = active
        LaunchedEffect(upcoming, entry, top) {
            if (entry != null || route == "settings" || route?.substringBefore('/') == "beanEdit") return@LaunchedEffect
            if (upcoming == prepared) return@LaunchedEffect
            // Wait for the entrance and any active drag to finish. Don't evict an
            // unused form in the same frame as the next tab's first paint.
            do {
                delay(850)
            } while (!isIdle())
            prepared = upcoming
        }
        val page = if (entry != null) FormPage(
            requireNotNull(entry.destination.route), entry.arguments?.getString("beanId")
        ) else prepared ?: return
        // A form prepared before midnight must use the date it is opened.
        val date = remember(entry, page) { LocalDate.now() }
        key(page.route, page.beanId, date) {
            scene.Viewport(interactive = entry != null && entry === top) {
                CompositionLocalProvider(LocalPageEntrance provides scene.entrance, LocalRetainArrival provides true) {
                    content(page, entry)
                }
            }
        }
    }
}

@Composable
internal fun RetainedDock(visible: Boolean, content: @Composable (Modifier) -> Unit) {
    val transition = updateTransition(visible, label = "Dock")
    val opacity = transition.animateFloat(
        transitionSpec = { tween(if (targetState) 160 else 120) }, label = "Dock opacity"
    ) { if (it) 1f else 0f }
    val offset = transition.animateFloat(
        transitionSpec = { spring(.87f, 186.57f, .001f) }, label = "Dock offset"
    ) { if (it) 0f else 1f }
    val drawn = remember(transition) { derivedStateOf { transition.targetState || opacity.value > 0f } }
    // Keep the outside-tap target out of the fading layer. Only the bar and
    // its shadow margins need an offscreen surface when alpha is fractional.
    val bar = Modifier.guardWhileExiting(visible).graphicsLayer {
        alpha = opacity.value
        translationY = 16.dp.toPx() * offset.value
    }
    RetainedLayer(placed = { drawn.value }, interactive = true, transform = Modifier) {
        content(bar)
    }
}

private fun Modifier.guardWhileExiting(interactive: Boolean): Modifier =
    if (interactive) this else clearAndSetSemantics { }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        .changes.forEach { it.consume() }
                }
            }
        }

@Composable
private fun RetainedLayer(
    placed: () -> Boolean,
    interactive: Boolean,
    transform: Modifier,
    content: @Composable () -> Unit
) {
    // Unplaced nodes aren't drawn, hit tested or exposed to accessibility. During
    // fade-out stop a second tap from navigating on the page behind the new one.
    Layout(
        content = { Box(Modifier.fillMaxSize().guardWhileExiting(interactive).then(transform)) { content() } },
        modifier = Modifier.fillMaxSize()
    ) { children, constraints ->
        val page = children.single().measure(constraints)
        layout(page.width, page.height) {
            if (placed()) page.place(0, 0)
        }
    }
}
