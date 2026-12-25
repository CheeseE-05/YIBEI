package com.brewkin.beanbook.ui.components

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.brewkin.beanbook.R
import com.brewkin.beanbook.data.Recipe
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// A selection hands off only geometry. No second bitmap or snapshot of the drink.
internal class CupFlight {
    var departure: Pair<String, Rect>? = null
    fun take(id: String?): Rect? {
        val source = departure
        departure = null
        return source?.takeIf { it.first == id }?.second
    }
}

internal val LocalCupFlight = staticCompositionLocalOf { CupFlight() }
internal val LocalPageEntrance = compositionLocalOf<State<Float>?> { null }
internal val LocalRetainArrival = staticCompositionLocalOf { false }

// All rows move on the first frame. Depth changes travel, not start time.
internal fun arrivalProgress(progress: Float, order: Int): Float =
    progress * (1f - order.coerceIn(0, 6) * .095f * (1f - progress))

private const val SETTLE_MS = 795f

@Composable
internal fun rememberEntrance(visible: Boolean, key: Any? = Unit, initiallySettled: Boolean = false): State<Float> {
    val view = LocalView.current
    val enabled = visible && ValueAnimator.areAnimatorsEnabled()
    val progress = remember(key) { mutableFloatStateOf(if (visible && (!enabled || initiallySettled)) 1f else 0f) }
    if (enabled) {
        LaunchedEffect(visible, progress) {
            if (progress.floatValue == 1f) return@LaunchedEffect
            var elapsed = 0f
            motionFrames(view) { dt ->
                elapsed += dt
                progress.floatValue = if (elapsed < SETTLE_MS) appleSpringValue(elapsed / 1000f, .46f, .13f) else 1f
                elapsed < SETTLE_MS
            }
        }
    } else {
        // Keep the provided State stable. Reset the hidden page's clock
        // without recomposing all its descendants when it comes back.
        SideEffect { progress.floatValue = if (visible) 1f else 0f }
    }
    return progress
}

internal fun Modifier.fromMenu(id: String?, aspect: Float): Modifier = composed {
    val flight = LocalCupFlight.current
    val origin = remember { flight.take(id) }
    if (origin == null || !ValueAnimator.areAnimatorsEnabled()) return@composed floatIn(0, lift = 20f)
    val phase = remember { Animatable(0f) }
    var landing by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(landing != Rect.Zero) {
        if (landing != Rect.Zero) phase.animateTo(1f, spring(.78f, 325f))
    }
    onGloballyPositioned { layout ->
        if (landing == Rect.Zero) landing = Rect(layout.positionInRoot(), layout.size.toSize())
    }.graphicsLayer {
        alpha = if (landing.isEmpty) 0f else 1f
        if (!landing.isEmpty) {
            val left = 1f - phase.value
            val initialHeight = minOf(origin.width / aspect, origin.height)
            val finalHeight = minOf(landing.width / aspect, landing.height).coerceAtLeast(1f)
            scaleX = 1f + (initialHeight / finalHeight - 1f) * left
            scaleY = scaleX
            translationX = (origin.center.x - landing.center.x) * left
            translationY = (origin.center.y - landing.center.y) * left - 32.dp.toPx() * left * (1f - left)
        }
    }
}

// Late items are already at rest. Newly inserted ingredients, sheets and
// non-tab screens retain their own entrance instead of replaying the page.
internal fun Modifier.floatIn(order: Int = 0, side: Float = 0f, lift: Float = 28f, key: Any? = Unit): Modifier = composed {
    if (!ValueAnimator.areAnimatorsEnabled()) return@composed this
    val page = if (key === Unit) LocalPageEntrance.current else null
    val progress = page ?: rememberEntrance(true, key)
    if (LocalRetainArrival.current && page != null) {
        // Transform the recorded drawing, not the coordinates Haze observes.
        // Scrolling and field edits still invalidate the underlying glass.
        return@composed drawWithContent {
            val remaining = 1f - arrivalProgress(progress.value, order)
            if (remaining == 0f) return@drawWithContent drawContent()
            val zoom = 1f - .066f * remaining
            val anchor = Offset(size.width * .5f, size.height)
            val dx = side * 15.dp.toPx() * remaining
            val dy = lift.dp.toPx() * remaining
            withTransform({
                translate(dx, dy)
                if (side != 0f) rotate(side * 2.8f * remaining, anchor)
                scale(zoom, zoom, anchor)
            }) { this@drawWithContent.drawContent() }
        }.graphicsLayer()
    }
    graphicsLayer {
        val remaining = 1f - arrivalProgress(progress.value, order)
        val zoom = 1f - .066f * remaining
        translationX = side * 15.dp.toPx() * remaining
        translationY = lift.dp.toPx() * remaining
        rotationZ = side * 2.8f * remaining
        scaleX = zoom
        scaleY = zoom
        transformOrigin = TransformOrigin(.5f, 1f)
    }
}

internal fun Modifier.cupPulse(key: Any): Modifier = composed {
    val pulse = remember { Animatable(1f) }
    var initial by remember { mutableStateOf(true) }
    LaunchedEffect(key) {
        if (initial) { initial = false; return@LaunchedEffect }
        pulse.animateTo(.97f, tween(80))
        pulse.animateTo(1f, spring(.57f, 570f))
    }
    graphicsLayer { scaleX = pulse.value; scaleY = scaleX; transformOrigin = TransformOrigin(.5f, 1f) }
}

private val ticketShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val notch = h * 303f / 388f
    val r = w * 9f / 286f
    moveTo(0f, 0f)
    repeat(26) { i -> lineTo((i + .5f) * w / 26, r * .45f); lineTo((i + 1) * w / 26, 0f) }
    arcTo(Rect(w-r, notch-r, w+r, notch+r), -90f, -180f, false)
    lineTo(w, h)
    for (i in 25 downTo 0) { lineTo((i + .5f) * w / 26, h - r * .45f); lineTo(i * w / 26, h) }
    arcTo(Rect(-r, notch-r, r, notch+r), 90f, -180f, false)
    close()
}

private val printInk = Color(0xff30251e)
private val stampInk = Color(0xffce4e21)

@Composable
private fun Receipt(cup: Recipe, clock: State<Float>, modifier: Modifier) {
    val time = remember(cup.createdAt) {
        Instant.ofEpochMilli(cup.createdAt).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy.MM.dd   HH:mm", Locale.ROOT))
    }
    // A fixed design grid for this printed keepsake, independent of system font size.
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
        Box(modifier.requiredSize(286.dp, 388.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().shadow(18.dp, ticketShape).clip(ticketShape)
                .background(Color(0xfffff9eb))) {
                Image(painterResource(R.drawable.cotton_stock), null, Modifier.fillMaxSize(),
                    alpha = .15f, contentScale = ContentScale.Crop)
            }
            Row(Modifier.offset(y = (-157).dp).width(242.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.dock_maker), null, Modifier.size(23.dp), colorFilter = ColorFilter.tint(stampInk))
                Spacer(Modifier.width(7.dp))
                Text("忆杯手记", color = printInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("YIBEI   /   BREW", color = printInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
            Canvas(Modifier.fillMaxSize()) {
                drawLine(printInk.copy(alpha = .65f), Offset(22.dp.toPx(),59.dp.toPx()),
                    Offset(size.width - 22.dp.toPx(),59.dp.toPx()), 1.dp.toPx())
                drawLine(printInk.copy(alpha = .48f), Offset(16.dp.toPx(),303.dp.toPx()),
                    Offset(size.width - 16.dp.toPx(),303.dp.toPx()), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),4.dp.toPx())))
            }
            Column(Modifier.offset(y = 68.dp).width(246.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(cup.name, fontSize = if (cup.name.length > 10) 17.sp else 23.sp, color = printInk,
                    fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(cup.beanName.ifBlank { cup.layers.joinToString(" · ") { it.name } }, fontSize = 13.sp,
                    color = printInk.copy(alpha = .72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(Modifier.offset(y = 148.dp).width(240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${cup.totalGrams} g   /   ${cup.layers.size} 层", fontFamily = FontFamily.Monospace,
                    color = printInk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(time, fontFamily = FontFamily.Monospace, color = printInk.copy(alpha = .72f), fontSize = 11.sp)
            }
            Box(Modifier.offset(85.dp,145.dp).size(62.dp).graphicsLayer {
                val seal = settle(clock.value, 635f, 310f)
                rotationZ = -13f
                scaleX = 1.6f - .6f * seal; scaleY = scaleX
                alpha = (seal * 1.6f).coerceIn(0f,1f)
            }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(stampInk, style = Stroke(2.2.dp.toPx()))
                    drawCircle(stampInk, size.minDimension / 2 - 4.dp.toPx(), style = Stroke(.7.dp.toPx()))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CheckIcon(Modifier.size(19.dp), stampInk)
                    Text("已记录", color = stampInk, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

private fun smooth(ms: Float, from: Float, to: Float): Float {
    val v = ((ms - from) / (to - from)).coerceIn(0f,1f)
    return v * v * (3 - 2 * v)
}
private fun settle(ms: Float, from: Float, duration: Float): Float {
    val u = ((ms - from) / duration).coerceIn(0f,1f) - 1
    return 1 + u * u * (2.18f * u + 1.18f)
}
private fun impact(ms: Float) = smooth(ms, 745f, 785f) - smooth(ms, 785f, 940f)

@Composable
internal fun BrewArrival(cup: Recipe, target: Rect, finish: () -> Unit) {
    val time = remember(cup.id) { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    val done by rememberUpdatedState(finish)
    BackHandler { done() }
    LaunchedEffect(cup.id) {
        if (ValueAnimator.areAnimatorsEnabled()) {
            var sealed = false
            time.animateTo(1810f, tween(1810, easing = LinearEasing)) {
                if (!sealed && value >= 777f) {
                    sealed = true
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                }
            }
        }
        done()
    }
    BoxWithConstraints(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null,
        onClickLabel = "查看配方详情", onClick = finish).semantics(mergeDescendants = true) {
            contentDescription = "已记录，${cup.name}"
        }, contentAlignment = Alignment.Center) {
        val fit = minOf(1.1f, (maxWidth - 38.dp) / 286.dp, (maxHeight - 54.dp) / 388.dp).coerceAtLeast(.1f)
        val mid = constraints.maxHeight / 2f
        GlassBackdrop(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - smooth(time.value,1340f,1790f) })
        Receipt(cup, time.asState(), Modifier.graphicsLayer {
            val ms = time.value
            val paper = settle(ms, 0f, 485f)
            val depart = smooth(ms,1340f,1790f)
            rotationZ = -5f * (1 - paper) + 5 * depart
            scaleX = fit * (.83f + .17f * paper - .10f * depart); scaleY = scaleX
            translationY = ((1 - paper) * 116 + depart * 138 + impact(ms) * 3).dp.toPx()
            alpha = smooth(ms,0f,120f) * (1 - smooth(ms,1360f,1660f))
        })
        CupDisplay(cup.layers, cup.stirred, Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(222.dp)
            .graphicsLayer {
                val ms = time.value
                val land = settle(ms,105f,495f)
                val depart = smooth(ms,1340f,1790f)
                val start = fit * (.42f + .32f * land)
                scaleX = start + (1f - start) * depart; scaleY = scaleX
                rotationZ = (1 - land) * 9f
                val y = (-fit * 47 - 87 * (1 - land) + impact(ms) * 3).dp.toPx()
                translationY = y + (target.center.y - mid - y) * depart
                alpha = smooth(ms,105f,255f)
            }, cup.resolvedCapacity, cup.glass, cup.latteArt)
    }
}
