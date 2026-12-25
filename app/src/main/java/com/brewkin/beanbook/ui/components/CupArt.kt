package com.brewkin.beanbook.ui.components

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as NativeCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.brewkin.beanbook.R
import com.brewkin.beanbook.data.GlassStyle
import com.brewkin.beanbook.data.IngredientKind
import com.brewkin.beanbook.data.RecipeLayer
import com.brewkin.beanbook.ui.theme.BrewColors
import com.brewkin.beanbook.ui.theme.hexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.min

fun depth(color: Color, amount: Float = 0.22f): Color = lerp(color, Color.Black, amount)

fun lift(color: Color, amount: Float = 0.22f): Color = lerp(color, Color.White, amount)

fun blendedColor(layers: List<RecipeLayer>, fallback: Color = BrewColors.Line): Color {
    if (layers.isEmpty()) return fallback
    var r = 0f
    var g = 0f
    var b = 0f
    var w = 0f
    layers.forEach { layer ->
        val weight = layer.grams.toFloat() * (0.55f + 0.45f * layer.alpha)
        val c = layer.colorHex.hexColor()
        r += c.red * weight
        g += c.green * weight
        b += c.blue * weight
        w += weight
    }
    return if (w <= 0f) fallback else Color(r / w, g / w, b / w)
}

// The same measured interior is used for live pours, thumbnails and exported cards.
private class GlassProfile(
    val asset: Int, val aspect: Float, val top: Float, val bottom: Float, val radii: FloatArray
) {
    private val sections = FloatArray(radii.lastIndex) { i ->
        radii[i] * radii[i] + radii[i + 1] * radii[i + 1]
    }

    fun level(fraction: Float): Float {
        var target = fraction.coerceIn(0f, 1f) * sections.sum()
        sections.forEachIndexed { i, area ->
            if (target <= area) return i + target / area
            target -= area
        }
        return sections.size.toFloat()
    }

    fun radius(step: Float): Float {
        val i = min(step.toInt(), radii.lastIndex - 1)
        return radii[i] + (radii[i + 1] - radii[i]) * (step - i)
    }

    fun y(step: Float) = bottom - (bottom - top) * step / radii.lastIndex
}

private val profiles = mapOf(
    GlassStyle.HIGHBALL to GlassProfile(R.drawable.crystal_highball, 0.71f, 0.129f, 0.860f, floatArrayOf(
        0.3651f, 0.3685f, 0.3693f, 0.3695f, 0.3708f, 0.3724f, 0.3740f, 0.3756f, 0.3772f, 0.3787f, 0.3802f, 0.3817f, 0.3831f, 0.3845f, 0.3859f, 0.3873f, 0.3886f, 0.3899f, 0.3912f, 0.3925f, 0.3938f, 0.3950f, 0.3962f, 0.3973f, 0.3985f, 0.3996f, 0.4006f, 0.4016f, 0.4025f, 0.4034f, 0.4042f, 0.4051f, 0.4059f
    )),
    GlassStyle.TULIP to GlassProfile(R.drawable.crystal_tulip, 0.775f, 0.132f, 0.870f, floatArrayOf(
        0.2741f, 0.3135f, 0.3389f, 0.3565f, 0.3719f, 0.3853f, 0.3958f, 0.4042f, 0.4113f, 0.4177f, 0.4231f, 0.4271f, 0.4297f, 0.4309f, 0.4307f, 0.4294f, 0.4271f, 0.4239f, 0.4200f, 0.4155f, 0.4104f, 0.4047f, 0.3978f, 0.3901f, 0.3817f, 0.3731f, 0.3644f, 0.3559f, 0.3479f, 0.3408f, 0.3347f, 0.3301f, 0.3270f
    )),
    GlassStyle.LATTE to GlassProfile(R.drawable.crystal_latte, 1.2f, 0f, 1f, floatArrayOf(1f))
)

// The only keys are the three fixed skins and the foam stamp.
private val textures = java.util.concurrent.ConcurrentHashMap<Int, Bitmap>(4)
private val cupPreviews = java.util.concurrent.ConcurrentHashMap<GlassStyle, Bitmap>(3)

private fun texture(resources: Resources, glass: GlassStyle): Bitmap {
    if (glass == GlassStyle.LATTE) texture(resources, R.drawable.rosetta)
    return texture(resources, profiles.getValue(glass).asset)
}

private fun texture(resources: Resources, resId: Int): Bitmap =
    textures.computeIfAbsent(resId) {
        BitmapFactory.decodeResource(resources, it).apply { prepareToDraw() }
    }

internal suspend fun prepareCupTextures(resources: Resources) {
    withContext(Dispatchers.Default) {
        GlassStyle.entries.forEach { style ->
            ensureActive()
            texture(resources, style)
        }
        val height = kotlin.math.ceil(84f * resources.displayMetrics.density).toInt().coerceAtLeast(1)
        GlassStyle.entries.forEach { style ->
            ensureActive()
            cupPreviews.computeIfAbsent(style) {
                val skin = texture(resources, it)
                val h = min(height, skin.height)
                Bitmap.createScaledBitmap(skin, (skin.width * h / skin.height).coerceAtLeast(1), h, true)
                    .apply { prepareToDraw() }
            }
        }
    }
}

@Composable
fun CupDisplay(layers: List<RecipeLayer>, mixed: Boolean, modifier: Modifier, capacity: Int, glass: GlassStyle,
               art: String? = null, preview: Boolean = false) {
    val resources = LocalContext.current.resources
    val skin = remember(glass, resources, preview) {
        val thumbnail = if (preview) cupPreviews[glass] else null
        mutableStateOf(thumbnail ?: textures[profiles.getValue(glass).asset])
    }
    if (skin.value == null) {
        LaunchedEffect(skin) {
            skin.value = withContext(Dispatchers.Default) { texture(resources, glass) }
        }
    }
    val pattern = remember(art) { decodeFoam(art) }
    Canvas(modifier) {
        drawGlass(drawContext.canvas.nativeCanvas, RectF(0f, 0f, size.width, size.height),
            resources, layers, mixed, capacity, glass, skin.value ?: return@Canvas, pattern)
    }
}

internal fun drawGlass(
    canvas: NativeCanvas, bounds: RectF, resources: Resources, layers: List<RecipeLayer>, mixed: Boolean,
    capacity: Int, glass: GlassStyle, skin: Bitmap = texture(resources, glass), pattern: Bitmap? = null
) {
    val profile = profiles.getValue(glass)
    val height = min(bounds.height(), bounds.width() / profile.aspect)
    if (height <= 0f) return
    val width = height * profile.aspect
    val cx = width / 2f
    fun radius(step: Float) = profile.radius(step) * width
    fun y(step: Float) = profile.y(step) * height
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.save()
    canvas.translate(bounds.centerX() - cx, bounds.centerY() - height / 2f)
    if (glass == GlassStyle.LATTE) {
        canvas.drawBitmap(skin, null, RectF(0f, 0f, width, height), paint)
        drawLatte(canvas, resources, layers, mixed, capacity, width, height, paint, pattern)
        canvas.restore()
        return
    }
    var grams = 0
    var lower = 0f
    layers.forEachIndexed { index, layer ->
        grams += layer.grams
        if (mixed && index != layers.lastIndex) return@forEachIndexed
        val upper = profile.level(grams.toFloat() / capacity.coerceAtLeast(1))
        if (upper <= lower) return@forEachIndexed
        val a = radius(lower)
        val b = radius(upper)
        val bottom = y(lower)
        val top = y(upper)
        val steps = ceil(upper - lower).toInt()
        val body = Path().apply {
            moveTo(cx - a, bottom)
            val low = bottom + a * .14f * 4 / 3
            cubicTo(cx - a, low, cx + a, low, cx + a, bottom)
            for (i in 1..steps) {
                val step = lower + (upper - lower) * i / steps
                lineTo(cx + radius(step), y(step))
            }
            val high = top + b * .14f * 4 / 3
            cubicTo(cx + b, high, cx - b, high, cx - b, top)
            for (i in 1..steps) {
                val step = (upper - (upper - lower) * i / steps).coerceAtLeast(0f)
                lineTo(cx - radius(step), y(step))
            }
            close()
        }
        val color = if (mixed) blendedColor(layers) else layer.colorHex.hexColor()
        val alpha = if (mixed) .95f else layer.alpha.coerceIn(0f, 1f)
        fun tone(c: Color) = c.copy(alpha = alpha).toArgb()
        paint.shader = LinearGradient(0f, 0f, width, 0f, intArrayOf(tone(depth(color, .18f)),
            tone(lift(color, .10f)), tone(color), tone(depth(color, .16f)), tone(lift(color, .10f))), null, Shader.TileMode.CLAMP)
        canvas.drawPath(body, paint)
        paint.shader = null
        if (!mixed && layer.kind != IngredientKind.LIQUID) {
            canvas.save()
            canvas.clipPath(body)
            val mid = (top + bottom) * .5f + b * .14f
            paint.color = 0x50ffffff
            when (layer.kind) {
                IngredientKind.ICE -> {
                    val q = min((bottom - top) * .23f, width * .035f)
                    canvas.drawRoundRect(cx - 2*q, mid - q, cx, mid + q, q * .3f, q * .3f, paint)
                }
                IngredientKind.SPARKLING -> repeat(5) {
                    canvas.drawCircle(width * (.30f + .08f * it), mid + (if (it % 2 == 0) .05f else -.05f) * (bottom - top), width * .009f, paint)
                }
                else -> repeat(3) {
                    if (layer.kind == IngredientKind.CHUNK || layer.kind == IngredientKind.PUREE) paint.color = tone(depth(color))
                    canvas.drawCircle(width * (.34f + it * .1f), mid, width * .019f, paint)
                }
            }
            canvas.restore()
            paint.alpha = 255
        }
        if (index == layers.lastIndex) {
            val face = RectF(cx - b, top - b * .14f, cx + b, top + b * .14f)
            paint.shader = LinearGradient(face.left, top, face.right, top, tone(lift(color, .28f)), tone(lift(color, .04f)), Shader.TileMode.CLAMP)
            canvas.drawOval(face, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = width * .004f
            paint.color = 0x66ffffff
            canvas.drawOval(face, paint)
        }
        lower = upper
    }
    canvas.drawBitmap(skin, null, RectF(0f, 0f, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
    canvas.restore()
}

private fun drawLatte(
    canvas: NativeCanvas, resources: Resources, layers: List<RecipeLayer>, mixed: Boolean,
    capacity: Int, w: Float, h: Float, paint: Paint, pattern: Bitmap?
) {
    val last = layers.lastOrNull() ?: return
    val ratio = (layers.sumOf { it.grams }.toFloat() / capacity.coerceAtLeast(1)).coerceIn(0f, 1f)
    if (ratio <= 0f) return
    val opening = RectF(.135f*w, .092f*h, .791f*w, .528f*h)
    val scale = .62f + .38f * kotlin.math.sqrt(ratio)
    val liquid = RectF(opening).apply {
        inset(width() * (1-scale)/2, height() * (1-scale)/2)
        offset(0f, .23f*h*(1-ratio))
    }
    canvas.clipPath(Path().apply { addOval(opening, Path.Direction.CW) })
    canvas.clipPath(Path().apply { addOval(liquid, Path.Direction.CW) })
    val ids = layers.map { it.ingredientId }
    if (pattern != null) {
        canvas.drawBitmap(pattern, null, liquid, paint)
    } else if (ids.any { it in listOf("espresso", "coldbrew") } && ids.any { it in listOf("milk", "oat", "soy", "foam") }) {
        canvas.drawBitmap(texture(resources, R.drawable.rosetta), null, liquid, paint)
    } else {
        val color = if (mixed) blendedColor(layers) else last.colorHex.hexColor()
        paint.shader = LinearGradient(liquid.centerX(), liquid.top, liquid.centerX(), liquid.bottom,
            depth(color, .22f).toArgb(), lift(color, .12f).toArgb(), Shader.TileMode.CLAMP)
        paint.alpha = (last.alpha * 255).toInt().coerceIn(0,255)
        canvas.drawOval(liquid, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.color = 0x59ffffff
        paint.strokeWidth = .012f*w
        canvas.drawOval(liquid, paint)
    }
}
