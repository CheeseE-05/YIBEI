package com.brewkin.beanbook.ui.components

import android.graphics.Canvas
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

internal val LocalBackdropField = compositionLocalOf<BackdropField?> { null }

/** The stationary scene is shared by the page's lenses. The dock, sheets and floating
 * actions have other sources: their inputs include the moving foreground. */
internal class BackdropField(val source: HazeState) {
    var origin by mutableStateOf(Offset.Zero)
    var levels by mutableStateOf<BackdropLevels?>(null)
}

internal fun Modifier.captureBackdrop(field: BackdropField): Modifier {
    if (Build.VERSION.SDK_INT < 33) return this
    return onGloballyPositioned { field.origin = it.positionInRoot() }.drawWithCache {
        val scene = BackdropLevels(size.width.roundToInt(), size.height.roundToInt(), density)
        onDrawWithContent {
            val canvas = drawContext.canvas.nativeCanvas
            if (!canvas.isHardwareAccelerated || size.isEmpty()) return@onDrawWithContent drawContent()
            val recording = scene.input.beginRecording()
            try {
                draw(this, layoutDirection, androidx.compose.ui.graphics.Canvas(recording), size) {
                    this@onDrawWithContent.drawContent()
                }
            } finally { scene.input.endRecording() }
            canvas.drawRenderNode(scene.input)
            if (field.levels !== scene) field.levels = scene
        }
    }
}

@RequiresApi(33)
internal class BackdropLevels(private val w: Int, private val h: Int, private val density: Float) {
    val input = RenderNode("Backdrop source").apply { setPosition(0, 0, w, h) }
    // All readers reference the same live display list. A source redraw is enough
    // to invalidate the filters in HWUI; no readback or bitmap is involved.
    private inner class Level(val scale: Float, radiusDp: Float) {
        val layer = RenderNode("Backdrop $radiusDp dp").apply {
            setPosition(0, 0, (w * scale).roundToInt().coerceAtLeast(1), (h * scale).roundToInt().coerceAtLeast(1))
            val radius = radiusDp * density * scale
            setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
        }
        fun draw(canvas: Canvas, x: Int, width: Int, height: Int, topLeft: Offset, sx: Float, sy: Float) {
            if (!layer.hasDisplayList()) {
                val c = layer.beginRecording()
                try {
                    c.scale(scale, scale)
                    c.drawRenderNode(input)
                } finally { layer.endRecording() }
            }
            canvas.save()
            canvas.translate(x.toFloat(), 0f)
            canvas.clipRect(0, 0, width, height)
            canvas.scale(sx, sy)
            canvas.translate(-topLeft.x, -topLeft.y)
            canvas.scale(1f / scale, 1f / scale)
            canvas.drawRenderNode(layer)
            canvas.restore()
        }
    }

    private val fine = Level(.5f, 1.55f)
    private val medium = Level(.32f, 4.5f)
    private val soft = Level(.24f, 7.65f)
    private val compact = Level(.125f, 13.5f)
    private val ambient = Level(.125f, 21f)

    fun record(node: RenderNode, origin: Offset, pad: Float, side: Float, dw: Int, dh: Int, aw: Int, ah: Int, night: Boolean) {
        val canvas = node.beginRecording()
        try {
            canvas.drawColor(if (night) 0xff212227.toInt() else 0xfff7f6f2.toInt())
            val start = origin - Offset(pad, pad)
            val width = node.width + 2f * pad
            val height = node.height + 2f * pad
            val detail = when {
                side < 88f -> fine
                side < 137f -> medium
                else -> soft
            }
            detail.draw(canvas, 0, dw, dh, start, dw / width, dh / height)
            if (aw > 0) {
                val broad = if (side < 55f) compact else ambient
                broad.draw(canvas, node.width - aw, aw, ah, start, aw / width, ah / height)
            }
        } finally { node.endRecording() }
    }
}
