package com.brewkin.beanbook.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import java.io.ByteArrayOutputStream
import kotlin.math.*

internal fun decodeFoam(value: String?): Bitmap? {
    if (value == null || value.length > 600000) return null
    return runCatching {
        val bytes = Base64.decode(value, Base64.DEFAULT)
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
        if (size.outWidth == 320 && size.outHeight == 320) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
    }.getOrNull()
}

internal class FoamSurface(initial: String?) {
    private val side = 320
    private val crema = IntArray(side * side) { i ->
        val x = i % side
        val y = i / side
        val r = hypot(x - 160f, y - 160f) / 160f
        val grain = ((x * 479 + y * 733 + x * y * 7) % 43) / 43f
        val light = (25 * r + 32 * exp(-abs(r - .95f) * 45) - 14 * (y - 160) / 160f + grain * 6).toInt()
        android.graphics.Color.rgb(148 + light, 78 + light, 39 + light / 2)
    }
    private var pixels = crema.copyOf().also {
        decodeFoam(initial)?.getPixels(it, 0, side, 0, 0, side, side)
    }
    private val prior = IntArray(side * side)
    private val history = ArrayDeque<IntArray>()
    fun snapshot() {
        if (history.size >= 12) history.removeFirst()
        history.addLast(pixels.copyOf())
    }
    fun undo() { history.removeLastOrNull()?.let { pixels = it } }
    fun reset() { snapshot(); pixels = crema.copyOf() }
    fun bitmap(): Bitmap = Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
    fun encode(): String {
        val out = ByteArrayOutputStream()
        bitmap().compress(Bitmap.CompressFormat.PNG, 100, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
    private fun blend(a: Int, b: Int, t: Float): Int {
        val k = (t * 256).toInt().coerceIn(0, 256)
        val j = 256 - k
        val rb = ((a and 0xff00ff) * j + (b and 0xff00ff) * k) ushr 8
        val g = ((a and 0xff00) * j + (b and 0xff00) * k) ushr 8
        return (0xff shl 24) or (rb and 0xff00ff) or (g and 0xff00)
    }
    // A pour displaces the existing crema radially. A needle only advects the surface.
    fun pour(a: Offset, b: Offset, tool: Int, flow: Float) {
        val delta = b - a
        val steps = ceil(delta.getDistance() / 4f).toInt().coerceIn(1, 55)
        val velocity = delta / steps.toFloat()
        val speed = min(1f, velocity.getDistance() / 4)
        val radius = if (tool == 2) 17f else (if (tool == 0) 53f else 24f) * flow
        val core = 7.3f * flow * (1 - .35f * speed)
        for (i in 1..steps) {
            val p = a + velocity * i.toFloat()
            val x0 = max(0, (p.x - radius).toInt())
            val x1 = min(side, (p.x + radius).toInt() + 1)
            val y0 = max(0, (p.y - radius).toInt())
            val y1 = min(side, (p.y + radius).toInt() + 1)
            for (y in max(0,y0-7) until min(side,y1+7))
                pixels.copyInto(prior, y * side, y * side, (y + 1) * side)
            for (y in y0 until y1) for (x in x0 until x1) {
                val u = x - p.x
                val v = y - p.y
                val d = sqrt(u*u + v*v)
                if (d >= radius) continue
                val w = (1 - d/radius) * (1 - d/radius)
                val k = when (tool) { 2 -> 0f; 0 -> .23f; else -> -.018f } * w * (1 - .4f * speed)
                val drag = w * when (tool) { 2 -> 1.3f; 1 -> 1.08f; else -> .28f }
                val spread = if (tool == 0) 1.4f * flow * w else 0f
                val sx = (x - u*k - velocity.x*drag).coerceIn(0f, 318.99f)
                val sy = (y - v*k - velocity.y*drag + spread).coerceIn(0f, 318.99f)
                val j = sy.toInt() * side + sx.toInt()
                val tx = sx - floor(sx)
                val color = blend(blend(prior[j], prior[j+1], tx), blend(prior[j+side], prior[j+side+1], tx), sy - floor(sy))
                val milk = if (tool == 0) ((core + 1 - d) / 2).coerceIn(0f, 1f) * .91f else 0f
                pixels[y * side + x] = blend(color, 0xfffff8e9.toInt(), milk)
            }
        }
    }
}
