package com.brewkin.beanbook.ui.components

import android.view.View
import androidx.compose.runtime.*
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

// A busy first traversal can move the app's vsync timestamp by three ticks
// even when the compositor presents adjacent buffers one tick apart. Spread
// that one-off jump over the next few ticks without losing elapsed time.
internal suspend fun motionFrames(view: View, advance: (Float) -> Boolean) {
    val scale = coroutineContext[MotionDurationScale]
    val period = 1000f / (view.display?.refreshRate ?: 60f).coerceIn(30f, 240f)
    var last = System.nanoTime()
    var carry = 0f
    var longTicks = 0
    do {
        val more = withFrameNanos { now ->
            val factor = scale?.scaleFactor ?: 1f
            if (factor <= 0f) {
                advance(Float.POSITIVE_INFINITY)
                return@withFrameNanos false
            }
            val delta = (now - last).coerceAtLeast(0L) / 1_000_000f
            last = maxOf(now, last)
            longTicks = if (delta > period * 1.5f) longTicks + 1 else 0
            // A sustained rate change or a resumed app follows real time.
            val elapsed = delta + carry
            val step = if (longTicks >= 2 || elapsed >= 80f) elapsed
                else minOf(elapsed, period * 1.25f, delta + period * .18f)
            carry = elapsed - step
            advance(step / factor)
        }
    } while (more)
}

internal fun smoothProgress(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

internal fun appleSpringValue(
    seconds: Float,
    response: Float,
    bounce: Float,
    initialVelocity: Float = 0f
): Float {
    val w0 = (2.0 * Math.PI / response.coerceAtLeast(.001f)).toFloat()
    val damping = (1f - bounce).coerceIn(.01f, .999f)
    val wd = w0 * sqrt(1f - damping * damping)
    val decay = damping * w0
    val t = seconds.coerceAtLeast(0f)
    val sine = (decay - initialVelocity) / wd
    return 1f - exp(-decay * t) * (cos(wd * t) + sine * sin(wd * t))
}

internal fun appleSpringVelocity(
    seconds: Float,
    response: Float,
    bounce: Float,
    initialVelocity: Float = 0f
): Float {
    val w0 = (2.0 * Math.PI / response.coerceAtLeast(.001f)).toFloat()
    val damping = (1f - bounce).coerceIn(.01f, .999f)
    val wd = w0 * sqrt(1f - damping * damping)
    val decay = damping * w0
    val t = seconds.coerceAtLeast(0f)
    val sine = (decay - initialVelocity) / wd
    val envelope = exp(-decay * t)
    return envelope * ((decay - wd * sine) * cos(wd * t) +
        (decay * sine + wd) * sin(wd * t))
}

/** One frame loop owns travel, contact and release. Input retargets the
 * running path instead of starting competing coroutines or restarting time. */
@Stable
internal class SelectionMotion(private val scope: CoroutineScope, private val view: View, initial: Int = 0) {
    var position by mutableFloatStateOf(initial.coerceAtLeast(0).toFloat())
        private set
    var preview by mutableIntStateOf(-1)
        private set
    var stretch by mutableFloatStateOf(0f)
        private set
    private val height = mutableFloatStateOf(0f)
    val lift: State<Float> get() = height
    private var clock: Job? = null
    private var selected = initial
    private var origin = position
    private var target = position
    private var initialStretch = 0f
    private var travelSeconds = 1f
    private var response = .34f
    private var initialVelocity = 0f
    private var positionVelocity = 0f
    private var lastPointerTime = Long.MIN_VALUE
    private var contact = 0f
    private var rising = false

    private fun run() {
        if (clock?.isActive != true) clock = scope.launch { motionFrames(view, ::advance) }
    }

    private fun aim(index: Int) {
        if (index < 0 || target == index.toFloat()) return
        origin = position
        initialStretch = stretch
        target = index.toFloat()
        response = .46f
        initialVelocity = if (abs(target - origin) > .001f) {
            (positionVelocity / (target - origin)).coerceIn(-12f, 12f)
        } else 0f
        travelSeconds = 0f
    }

    fun press(index: Int = 0, hasSelection: Boolean = true) {
        lastPointerTime = Long.MIN_VALUE
        preview = index
        if (!hasSelection && contact == 0f) follow(index.toFloat()) else aim(index)
        rising = true
        run()
    }

    private fun follow(value: Float) {
        position = value
        target = value
        travelSeconds = 1f
        stretch = 0f
    }

    fun drag(value: Float, index: Int, uptimeMillis: Long? = null) {
        preview = index
        if (uptimeMillis != null) {
            val elapsed = uptimeMillis - lastPointerTime
            if (lastPointerTime != Long.MIN_VALUE && elapsed in 1..80) {
                positionVelocity = ((value - position) * 1000f / elapsed).coerceIn(-8f, 8f)
            }
            lastPointerTime = uptimeMillis
        }
        follow(value)
    }

    fun release(index: Int = 0) {
        preview = -1
        aim(index)
        run()
    }

    fun sync(index: Int) {
        if (selected == index) return
        selected = index
        if (preview >= 0 || index < 0 || target == index.toFloat()) return
        aim(index)
        run()
    }

    private fun advance(dt: Float): Boolean {
        if (!dt.isFinite()) {
            follow(target)
            rising = false
            contact = if (preview < 0) 0f else 1f
        }
        if (travelSeconds < 1f) {
            val frameStart = position
            val distance = target - origin
            travelSeconds += dt / 1000f
            val t = appleSpringValue(travelSeconds, response, .11f, initialVelocity)
            val velocity = appleSpringVelocity(travelSeconds, response, .11f, initialVelocity)
            position = if (travelSeconds >= response) target else origin + distance * t
            positionVelocity = if (travelSeconds >= response) 0f else distance * velocity
            val progress = t.coerceIn(0f, 1f)
            stretch = (1f - progress) * (initialStretch + .38f * progress * abs(distance).coerceAtMost(1f))
            if (travelSeconds >= response || (abs(target - position) < .006f && abs(positionVelocity) < .03f)) {
                position = target
                positionVelocity = 0f
                travelSeconds = 1f
                stretch = 0f
            }
            if (dt > 0f && frameStart != position) lastPointerTime = Long.MIN_VALUE
        }
        // A down/up in one dispatch still shows a complete crest. While held
        // the loop parks at the crest; drag coordinates are handled directly.
        if (rising) {
            contact = (contact + dt / 90f).coerceAtMost(1f)
            if (contact == 1f) rising = false
        } else if (preview < 0) {
            contact = (contact - dt / 152f).coerceAtLeast(0f)
        }
        height.floatValue = smoothProgress(contact)
        if (travelSeconds < 1f || rising || (preview < 0 && contact > 0f)) return true
        // An external picker may decline a change. Reconcile only at rest.
        if (preview < 0 && selected >= 0 && target != selected.toFloat()) {
            aim(selected)
            return true
        }
        return false
    }

    fun dispose() { clock?.cancel() }
}

@Composable
internal fun rememberSelectionMotion(count: Int, selected: Int): SelectionMotion {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val motion = remember(count, view) { SelectionMotion(scope, view, selected) }
    DisposableEffect(motion) { onDispose { motion.dispose() } }
    SideEffect { motion.sync(selected) }
    return motion
}
