package com.brewkin.beanbook.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.brewkin.beanbook.R
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.brewkin.beanbook.ui.theme.BrewColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

import android.os.Build
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.geometry.Offset
import kotlin.math.sin

// The backdrop and the moving page use separate render layers. Neither records its own glass.
val LocalBackdropHaze = compositionLocalOf<HazeState?> { null }
val LocalLight = compositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

class ScrollLight : NestedScrollConnection {
    private var phase = 0f
    val angle = mutableFloatStateOf(0f)
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        phase += (consumed.y + consumed.x * .55f) * .003f
        angle.floatValue = sin(phase)
        return Offset.Zero
    }
}

fun Modifier.liquidGlass(state: HazeState?, blurRadius: Int = 17): Modifier {
    if (state == null || Build.VERSION.SDK_INT < 31) return background(BrewColors.Paper.copy(alpha=.96f))
    return hazeBlur(HazeInput.Sources(state), HazeBlurStyle {
        backgroundColor(BrewColors.Paper.copy(alpha = 1f))
        blurRadius(blurRadius.dp)
        noiseFactor(0f)
    })
}

// Rounded distance gives us the normal of the curved shoulder. Only the blurred plate
// passes through refraction. Text, artwork and touch targets stay on a sharp layer.
private const val optics = """
uniform float2 bounds;
uniform float radius;
uniform float px;
uniform float light;
uniform float intensity;
float3 lens(float2 p) {
    float2 d = p - bounds * .5;
    float2 v = d - clamp(d, -bounds*.5 + radius, bounds*.5 - radius);
    float len = length(v);
    return float3(v / max(.001,len), max(0.,radius - len) / px);
}
float reflection(float2 p, float3 n) {
    float2 L = normalize(float2(-.75 + light * .6, -.85));
    float spec = dot(n.xy, L);
    float streak = abs(sin((p.x + p.y)*.016/px - light * 1.8));
    float glint = pow(max(0.,spec),4.) + .66*pow(max(0.,-spec),6.);
    return clamp(intensity * glint * (.40 + .60*streak) * exp(-.54 * n.z), 0., .78);
}
"""
private const val glintShader = optics + """
half4 main(float2 p) {
    float a = reflection(p, lens(p));
    return half4(a,a,a,a);
}
"""
private const val dockShader = optics + """
uniform shader scene;
half4 main(float2 p) {
    float3 n = lens(p);
    float roll = 1. - smoothstep(0.,min(14.,radius/px), n.z);
    float2 uv = p - n.xy * px * roll * (7.0 + light * 1.2);
    half4 bg = scene.eval(clamp(uv,float2(1.),bounds - 1.));
    float spec = reflection(p,n);
    float shade = 1.-.07*roll*(1.-roll)*4.;
    return half4(mix(bg.rgb * shade, half3(bg.a),spec),bg.a);
}
"""

@RequiresApi(33)
private fun RuntimeShader.configure(w: Float,h: Float,r: Float,density: Float, strength: Float) {
    setFloatUniform("bounds",w,h)
    setFloatUniform("radius",r.coerceIn(0f, minOf(w,h)*.5f))
    setFloatUniform("px",density)
    setFloatUniform("intensity", strength)
}

fun Modifier.refractDock(radius: Float = 31f, deflection: Float = 0f): Modifier = composed {
    if (Build.VERSION.SDK_INT < 33) return@composed this
    val light = LocalLight.current
    val shader = remember { RuntimeShader(dockShader) }
    graphicsLayer {
        if (size.minDimension > 1f) {
            shader.configure(size.width,size.height,radius*density,density,1.05f)
            shader.setFloatUniform("light",(light.value + deflection).coerceIn(-1.4f, 1.4f))
            renderEffect = android.graphics.RenderEffect.createRuntimeShaderEffect(shader,"scene").asComposeRenderEffect()
        }
    }
}

fun Modifier.glassPlate(shape: Shape, color: Color): Modifier = composed {
    val source = LocalBackdropHaze.current
    val dark = BrewColors.isDark
    val neutral = color == BrewColors.Card || color == BrewColors.CardPure
    val accent = color == BrewColors.Ink || color == BrewColors.Lime || color == Color(0xFFE9682D)
    val alpha = when {
        source == null || Build.VERSION.SDK_INT < 31 -> .92f
        accent -> .9f
        neutral -> if (dark) .46f else .38f
        else -> .61f * color.alpha
    }
    val plate = liquidGlass(source, 12).background(color.copy(alpha=alpha))
    if (Build.VERSION.SDK_INT < 33) return@composed plate
    val light = LocalLight.current
    val gleam = remember { RuntimeShader(glintShader) }
    plate.drawWithCache {
        val outline = shape.createOutline(size,layoutDirection,this)
        val r = (outline as? Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f
        gleam.configure(size.width,size.height,r,density,if (dark) .48f else .94f)
        val gleamBrush = ShaderBrush(gleam)
        onDrawBehind {
            gleam.setFloatUniform("light",light.value)
            drawRect(gleamBrush)
        }
    }
}

@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val background = if (BrewColors.isDark) R.drawable.mist_night else R.drawable.mist_day
    Image(painterResource(background), null, modifier, contentScale = ContentScale.FillBounds)
}
