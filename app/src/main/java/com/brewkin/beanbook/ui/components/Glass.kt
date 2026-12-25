package com.brewkin.beanbook.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.brewkin.beanbook.ui.theme.BrewColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

import android.os.Build
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.imageResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.Dp
import com.brewkin.beanbook.R
import androidx.compose.runtime.*
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeEffectRenderer
import dev.chrisbanes.haze.HazeEffectDrawScope
import dev.chrisbanes.haze.HazeEffectInputSnapshot
import dev.chrisbanes.haze.HazeEffectRuntimeDrawScope
import dev.chrisbanes.haze.InternalHazeApi
import dev.chrisbanes.haze.TrimMemoryLevel
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

// The backdrop and the moving page use separate render layers. Neither records its own glass.
val LocalBackdropHaze = compositionLocalOf<HazeState?> { null }
internal val LocalActionScene = compositionLocalOf<HazeState?> { null }
internal val LocalFloatingAction = compositionLocalOf { false }

// Blur only the captured page. Select a radius by what can pass under the lens.
internal object GlassBlur {
    const val TRACK = 1.35f
    const val BACKDROP = 2.4f
    const val DOCK = 2.65f
    const val ACTION = 5.25f
    const val POPUP = 6.5f
    const val SHEET = 8.5f

    // Increase diffusion only on wider expanses. The Dock and thumb still
    // need to resolve small moving marks underneath them.
    fun detail(base: Float, shortSideDp: Float): Float {
        if (base == TRACK) return base
        val fraction = ((shortSideDp - 64f) / 98f).coerceIn(0f, 1f)
        val floor = if (base == BACKDROP || base == DOCK) 1.55f else base * .76f
        return maxOf(floor, 1.55f + 6.1f * fraction)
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

// The same outer contour is used for scene refraction and local colour reflection.
private const val lensGeometry = cornerOptics + """
uniform float2 bounds;
uniform float radius;
uniform float px;
float3 lens(float2 p) {
    float2 d = p - bounds * .5;
    if (bounds.x == bounds.y && radius >= bounds.x * .5) {
        float dist = length(d);
        return float3(d / max(.001, dist), (radius - dist) / px);
    }
    float2 inset = bounds * .5 - abs(d);
    bool vertical = inset.x < inset.y;
    float2 q = vertical ? inset.yx : inset;
    float limit = (vertical ? bounds.y : bounds.x) * .5;
    if (q.x >= min($CORNER_RUN * radius, limit)) {
        float2 axis = vertical ? float2(1., 0.) : float2(0., 1.);
        return float3(sign(d) * axis, q.y / px);
    }
    float3 contour = continuousCorner(q / radius, limit / radius);
    float2 normal = vertical ? contour.yx : contour.xy;
    return float3(sign(d) * normal, contour.z * radius / px);
}
// Resolve a one-dp reflection into the available physical pixels. The last
// fraction of a pixel fades into the face instead of leaving a hard inner edge.
float lipCoverage(float distanceDp) {
    float width = min(1., min(bounds.x, bounds.y) / px * .1);
    float feather = .5 / px;
    float coverage = 1. - smoothstep(width - feather, width + feather, distanceDp);
    return coverage * clamp(1. - .68 * distanceDp, 0., 1.);
}
"""

// Cast the shadow outside the shape, before the glass is clipped. Use a
// signed distance instead of blurring a bitmap of the whole page. The face
// covers the inner half of the penumbra, including the antialiased boundary.
private const val shadowShader = """
uniform float2 bounds;
uniform float radius;
uniform float px;
uniform float sigma;
uniform float drop;
uniform float opacity;
half4 main(float2 p) {
    float2 q = p - float2(0., drop * px);
    float2 gap = bounds * .5 - abs(q - bounds * .5);
    // The penumbra is much wider than the tangent correction at a corner.
    float dist = max(0., length(max(float2(radius) - gap, 0.)) - radius) / px;
    float u = dist / sigma;
    float shadow = opacity * exp(-u * (.80 + .37 * u));
    return half4(0., 0., 0., shadow);
}
"""

@RequiresApi(33)
private fun Modifier.glassShadow(shape: GlassShape, dark: Boolean): Modifier = drawWithCache {
    val side = size.minDimension / density
    if (side < 24f) return@drawWithCache onDrawWithContent { drawContent() }
    val panel = ((side - 64f) / 96f).coerceIn(0f, 1f)
    val sigma = 13f + 7f * panel
    val drop = 7f + 4f * panel
    val opacity = if (dark) .032f + .072f * panel else .085f - .028f * panel
    val pad = (sigma * 2.35f + drop) * density
    val rim = shape.radius(size, this)
    // A shadow has no scene input. Identically sized controls can reuse its
    // configured program without re-compiling it on the first frame of a form.
    val key = ShadowKey(size, rim, density, dark)
    val shadows = GlassPrograms.shadows.get()!!
    val brush = shadows.get(key) ?: ShaderBrush(RuntimeShader(shadowShader).apply {
        setFloatUniform("bounds", size.width, size.height)
        setFloatUniform("radius", rim)
        setFloatUniform("px", density)
        setFloatUniform("sigma", sigma)
        setFloatUniform("drop", drop)
        setFloatUniform("opacity", opacity)
    }).also { shadows.put(key, it) }
    onDrawWithContent {
        if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
            // Only shade outside the opaque face. This also avoids drawing a
            // card-sized transparent rectangle on top of each previous card.
            val extent = size.width + pad * 2
            drawRect(brush, Offset(-pad, -pad), Size(extent, pad + rim))
            drawRect(brush, Offset(-pad, size.height - rim), Size(extent, pad + rim))
            if (size.height > 2 * rim) {
                val strip = Size(pad, size.height - 2 * rim)
                drawRect(brush, Offset(-pad, rim), strip)
                drawRect(brush, Offset(size.width, rim), strip)
            }
        }
        drawContent()
    }
}

private const val glassShader = lensGeometry + """
uniform float deflection;
uniform float intensity;
uniform half4 tint;
uniform float margin;
uniform float2 detailSize;
uniform float2 diffuseSize;
uniform float clearInput;
uniform shader scene;
uniform float night;
uniform float lift;
uniform float glass;
// Fit luminance and chroma independently to native glass over the two
// wallpapers and a neutral ramp. A flat overlay would turn the coffee grey.
half3 expose(half3 x, float panel, float compact) {
    float y = dot(x, half3(.21,.72,.07));
    half3 chroma = x - half3(y);
    float highlights = smoothstep(.23, .84, y);
    float dark = .078 + .268 * y + (.018 + .097 * (1. - panel)) * highlights;
    dark += .025 * compact * (1. - highlights);
    float light = .692 + .30 * y - .018 * smoothstep(.74, 1., y);
    light += (.021 - .014 * panel - .010 * compact) * smoothstep(.60, .95, y);
    float saturation = mix(.66, .64, night) + .08 * (1. - panel);
    return clamp(half3(mix(light, dark, night)) + chroma * saturation, 0., 1.);
}
float2 fieldAt(float2 p, float2 size) {
    float2 uv = (p + margin) * size / (bounds + 2. * margin);
    return clamp(uv, float2(.5), size - .5);
}
half4 sceneAt(float2 p) {
    return scene.eval(fieldAt(p, detailSize));
}
half3 diffuseAt(float2 p) {
    float2 origin = float2(bounds.x - diffuseSize.x, 0.);
    return scene.eval(origin + fieldAt(p, diffuseSize)).rgb;
}
half4 main(float2 p) {
    float side = min(bounds.x,bounds.y)/px;
    float panel = smoothstep(60., 165., side);
    // Short cards transmit slightly more ambient light than deep sheets.
    float compact = smoothstep(62., 74., side) * (1. - smoothstep(82., 140., side));
    float2 center = bounds * .5;
    float2 gap = center - abs(p - center);
    float raised = lift * lift;
    float curvature = smoothstep(64., 98., side) * (1. - raised);
    float3 n = float3(0.,0.,32.);
    float edge = 0.;
    half4 sampleColor;
    // Leave enough room for both the optical band and the curved corners.
    // Most fragments of a large card need only the two colour samples.
    float flatInset = radius * .36 + 23. * px;
    if (min(gap.x, gap.y) > flatInset && raised < .0001) {
        sampleColor = sceneAt(p);
    } else {
        n = lens(p);
        // Keep the full quarter-ellipse of the Comma-style ray. Grazing rays
        // converge on a finite patch inside the lens rather than painting a
        // fixed dark strip around it. A bright stripe can reach either end.
        float band = max(.1, min(20., side * .25));
        float inset = min(band * .22, 2. + .38 * panel + .25 * lift);
        float start = min(band * .16, .39 + 1.35 * smoothstep(64., 106., side));
        float x = n.z - inset - start;
        float rounding = min(start, .78);
        float tail = max(0., rounding - abs(x));
        float eased = max(x, 0.) + .25 * tail * tail / rounding;
        edge = clamp(1. - (start + eased) / band, 0., 1.);
        float arc = edge * edge / (1. + sqrt(max(0., 1. - edge * edge)));
        float depth = min(60., side * .5);
        // A lifted thumb magnifies the centre. Its ends look inward while the
        // top and bottom sample beyond the rail, following the drag direction.
        float shoulder = smoothstep(.30, .92, abs(n.y));
        float thumb = mix(.52 * (2. - edge), -.22, shoulder) * edge * edge;
        float offset = depth * mix(arc, thumb, raised) * (1. + .08 * deflection);
        float2 bend = -n.xy * offset * px;
        // The broad face of a card curves along the tangent too. A capsule
        // stays cylindrical across the long, straight part of the rail.
        float2 alongEdge = (center - p) * (1. - abs(n.xy));
        float roll = max(0., 1. - n.z / band);
        bend += alongEdge * (.115 * roll * roll * curvature);
        float2 uv = center + (p - center) / (1. + .08 * raised * (1. - edge)) + bend;
        sampleColor = sceneAt(uv);
        if (edge > .001) {
            // Integrate across a pixel on the steep part of the curve. Keep most
            // of the detail in the refracted ray, not a stationary blur at p.
            float footprint = min(3.5, .42 * depth * edge / (band * sqrt(max(.03, 1. - edge * edge))));
            float2 spread = n.xy * footprint;
            half4 a = sceneAt(uv - spread);
            half4 b = sceneAt(uv + spread);
            sampleColor = sampleColor * .54 + (a + b) * .23;
            sampleColor.rb += (a.rb - b.rb) * half2(.045, -.045);
        }
    }
    float lip = lipCoverage(n.z);
    // The narrow image follows the bent ray; the broad image stays on the
    // page. Soften large contrasts without losing the finer moving contours.
    half3 field = sampleColor.rgb;
    if (diffuseSize.x > 0.) {
        half3 broad = diffuseAt(p);
        float localWeight = mix(.49, .37, panel) + .066 * edge;
        half3 residual = field - broad;
        half3 light = max(residual, half3(0.));
        half3 shadow = min(residual, half3(0.));
        field = broad + residual * localWeight + .09 * mix(light, shadow, night);
        // Bright marks and dark lettering must not punch through a control.
        float standOut = smoothstep(.20, .52, abs(dot(residual, half3(.21,.72,.07))));
        field = mix(field, broad, standOut * .18);
        float fill = dot(broad, half3(.21,.72,.07));
        float lightAdaptation = smoothstep(.22, .50, fill);
        float ambientLift = mix(.278, .055, curvature) - .14 * compact * curvature + .04 * panel;
        field += night * ambientLift * lightAdaptation * (1. - .55 * fill);
    }
    half3 color = mix(sampleColor.rgb, expose(field, panel, compact), glass * (1. - .23 * lift));
    color = mix(color, tint.rgb, tint.a);
    float alpha = mix(sampleColor.a, 1., tint.a);
    float reflection = 0.;
    if (lip > .002) {
        // Outward ray: a soft, colour-preserving reflection of what is
        // outside the lens. Never interpolate the two ray coordinates.
        float2 outside = p + n.xy * px * min(margin / px - .5, max(14., .22 * side));
        float2 tangent = float2(-n.y,n.x) * px * min(side * .53, 40.);
        half3 left = sceneAt(outside + tangent).rgb;
        half3 right = sceneAt(outside - tangent).rgb;
        float2 spread = float2(-n.y,n.x) * px * 5.;
        half3 reflected = sceneAt(outside).rgb * .5
                        + (sceneAt(outside - spread).rgb + sceneAt(outside + spread).rgb) * .25;
        half3 incident = mix(reflected, (left + right) * .5, .43);
        half3 inner = sceneAt(p - n.xy * px * min(side * .4, 41.)).rgb;
        half3 luma = half3(.21,.72,.07);
        half3 ambient = diffuseSize.x > 0. ? diffuseAt(p) : (incident + inner) * .5;
        // Keep a low grazing reflection even in shade. The normal turns
        // through each corner; nearby light determines how much of it shows.
        // The lip sees a different field from the face: look *out* across
        // the neighbouring content. Keep the closer ray for small passing
        // marks and the oblique ray for broad colour moving along the rim.
        half3 nearRay = sceneAt(p + n.xy * px * min(6., side * .14)).rgb;
        half3 mirror = mix(nearRay, reflected, .58);
        half3 radiance = mix(mix(ambient, mirror, .73), tint.rgb, .28 * tint.a);
        float energy = dot(radiance, luma);
        float variation = smoothstep(-.075, .075, dot(incident - inner, luma));
        float sparkle = smoothstep(.035, .36, length(mirror - inner) + .34 * length(left - right));
        float chroma = length(radiance - half3(energy));
        float directionality = smoothstep(.05, .19, chroma + .72 * tint.a);
        float turn = dot(n.xy, ((p - center) / center).yx);
        float facing = smoothstep(-1.12, .88, turn);
        float grazing = mix(.92, .25 + .80 * facing, directionality);
        // The upper shoulder catches more incident light. Fade this bias
        // on small lenses and on bright surfaces where the rim is already lit.
        float sky = max(0., -.5 * (n.x + n.y)) * panel * night;
        float gain = (.226 + .050 * variation + .049 * sparkle) * (grazing + .39 * sky);
        reflection = min(.74, intensity * lip * mix(.82 + .19 * sparkle, gain, night));
        half3 hue = radiance / max(.035, max(max(radiance.r, radiance.g), radiance.b));
        half3 sheen = mix(half3(1.), hue, mix(.38, .74, night) * smoothstep(.01, .12, energy));
        sheen += night * .34 * (hue - half3(dot(hue, luma)));
        // Return a little of the neighbouring colour itself, without a
        // legible reflected copy of text or any light following a global drag.
        float reflectedShare = lip * glass * (1. - clearInput) * mix(.19, .28, night);
        color = mix(color, mirror, reflectedShare);
        color = mix(color, sheen, reflection);
    }
    // Light glass needs reflected pigment just below the bright lip. Preserve
    // luminance variation and take the hue only from this part of the page.
    if (night < .5 && glass > .5 && n.z < 8.) {
        half3 nearby = sceneAt(p + n.xy * min(8., .14 * side) * px).rgb;
        half3 chroma = nearby - half3(dot(nearby, half3(.21,.72,.07)));
        float falloff = 1. - smoothstep(.25, 8., n.z);
        color += clamp(chroma, -.22, .22) * ((.32 + .30 * lip) * falloff * (1. - tint.a));
    }
    half3 result = clamp(color,0.,1.);
    if (clearInput > .5) {
        float opacity = min(1., alpha + reflection);
        return half4(min(result, half3(opacity)), opacity);
    }
    return half4(result, 1.);
}
"""

@RequiresApi(33)
private fun RuntimeShader.configure(w: Float,h: Float,r: Float,density: Float, strength: Float) {
    setFloatUniform("bounds",w,h)
    setFloatUniform("radius",r.coerceIn(0f, minOf(w,h)*.5f))
    setFloatUniform("px",density)
    setFloatUniform("intensity", strength)
}

// A card sits over the wallpaper, but its own artwork also casts light on the
// nearest shoulder. Only diffuse colour reaches the rim, never a copy of text.
private const val artworkShader = lensGeometry + """
uniform shader artwork;
uniform float2 scaleXY;
uniform float day;
half4 main(float2 p) {
    float3 n = lens(p / scaleXY);
    float lip = lipCoverage(n.z);
    float spill = day * (1. - smoothstep(0., 9., n.z));
    if (lip + spill < .002) return half4(0.);
    float reach = min(min(bounds.x, bounds.y) * .34, px * 32.);
    float2 ray = n.xy * reach * scaleXY;
    half3 local = artwork.eval(p - ray * .52).rgb * .45
                + artwork.eval(p - ray).rgb * .55;
    half peak = max(max(local.r,local.g),local.b);
    half chroma = peak - min(min(local.r,local.g),local.b);
    half strength = (.72 * chroma + .11 * peak * (1. - day)) * lip
                  + day * min(.24, chroma * 1.12) * (lip + .56 * spill);
    return half4(local * (strength / max(peak,.01)), strength);
}
"""

@RequiresApi(33)
private fun artworkLight(shape: Shape, dark: Boolean): Modifier = Modifier.drawWithCache {
    if (size.minDimension < 48.dp.toPx()) return@drawWithCache onDrawWithContent { drawContent() }
    val r = (shape as? GlassShape)?.radius(size, this) ?: 0f
    // The artwork contributes only diffuse colour. Keep text at full resolution.
    // Recording after the glass keeps the material out of its own reflection.
    val ink = obtainGraphicsLayer()
    val spill = obtainGraphicsLayer()
    val small = IntSize((size.width / 3).roundToInt(), (size.height / 3).roundToInt())
    val sx = small.width / size.width
    val sy = small.height / size.height
    val shader = GlassPrograms.artwork.get()!!.apply {
        setFloatUniform("bounds", size.width, size.height)
        setFloatUniform("radius", r)
        setFloatUniform("px", density)
        setFloatUniform("scaleXY", sx, sy)
        setFloatUniform("day", if (dark) 0f else 1f)
    }
    val blur = android.graphics.RenderEffect.createBlurEffect(16.dp.toPx() * sx, 16.dp.toPx() * sy,
        android.graphics.Shader.TileMode.DECAL)
    val project = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "artwork")
    spill.renderEffect = android.graphics.RenderEffect.createChainEffect(project, blur).asComposeRenderEffect()
    onDrawWithContent {
        if (!drawContext.canvas.nativeCanvas.isHardwareAccelerated) return@onDrawWithContent drawContent()
        ink.record { this@onDrawWithContent.drawContent() }
        spill.record(size = small) { scale(sx, sy, Offset.Zero) { drawLayer(ink) } }
        scale(1f / sx, 1f / sy, Offset.Zero) { drawLayer(spill) }
        drawLayer(ink)
    }
}

// One renderer per surface. Only record the scene underneath, never its content.
// This keeps text, photographs and controls crisp, even while the lens bends.
private data class SurfaceOptics(
    val shape: Shape, val tint: Color, val night: Boolean, val blurDp: Float,
    val lift: Float, val deflection: Float, val tone: Boolean,
    val clearInput: Boolean, val sampledPlate: Boolean
)

private data class ShadowKey(val size: Size, val radius: Float, val density: Float, val dark: Boolean)

@RequiresApi(33)
private object GlassFactory : HazeEffectFactory<SurfaceOptics> {
    override fun createRenderer() = GlassRenderer()
}

// createRuntimeShaderEffect snapshots the configured uniforms. Compile the
// programs once per recording thread; each RenderNode still owns its effect
// and captures its own live input. Never share the mutable icon/shadow paints.
@RequiresApi(33)
private object GlassPrograms {
    val lens = ThreadLocal.withInitial { RuntimeShader(glassShader) }
    val artwork = ThreadLocal.withInitial { RuntimeShader(artworkShader) }
    val shadows = ThreadLocal.withInitial { android.util.LruCache<ShadowKey, ShaderBrush>(32) }
}

@RequiresApi(33)
private fun RenderNode.configureLens(style: SurfaceOptics, width: Float, height: Float, r: Float,
    density: Float, pad: Float, dw: Int, dh: Int, wideW: Int, wideH: Int) {
    val shader = GlassPrograms.lens.get()!!
    shader.configure(width, height, r, density, .88f + style.lift * .42f)
    shader.setFloatUniform("margin", pad)
    shader.setFloatUniform("detailSize", dw.toFloat(), dh.toFloat())
    shader.setFloatUniform("diffuseSize", wideW.toFloat(), wideH.toFloat())
    shader.setFloatUniform("clearInput", if (style.clearInput) 1f else 0f)
    shader.setFloatUniform("night", if (style.night) 1f else 0f)
    shader.setFloatUniform("glass", if (style.tone) 1f else 0f)
    shader.setFloatUniform("lift", style.lift)
    shader.setFloatUniform("deflection", style.deflection.coerceIn(-1.4f, 1.4f))
    with(style.tint) { shader.setFloatUniform("tint", red, green, blue, alpha) }
    setRenderEffect(android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "scene"))
}

@RequiresApi(33)
private fun Modifier.backdropLens(field: BackdropField, style: SurfaceOptics): Modifier = composed {
    val origin = remember { mutableStateOf(Offset.Zero) }
    val optics = remember(field, style) {
        Modifier.onGloballyPositioned { origin.value = it.positionInRoot() }.drawWithCache {
            val w = size.width.roundToInt()
            val h = size.height.roundToInt()
            if (w < 2 || h < 2) return@drawWithCache onDrawWithContent { drawContent() }
            val side = size.minDimension / density
            val pad = maxOf(16f * density, minOf(size.minDimension * .35f, 72f * density))
            val wideW = if (style.tone && w >= 24 && h >= 24) (w + 5) / 6 else 0
            val wideH = if (wideW == 0) 0 else (h + 5) / 6
            val scale = if (side >= 125f) .34f else if (side >= 84f) .5f else .75f
            val dw = minOf((w * scale).roundToInt(), w - wideW - 1)
            val dh = (h * scale).roundToInt()
            val r = (style.shape as? GlassShape)?.radius(size, this) ?: 0f
            val node = RenderNode("Backdrop lens").apply {
                setPosition(0, 0, w, h)
                configureLens(style, size.width, size.height, r, density, pad, dw, dh, wideW, wideH)
            }
            var previous = Offset.Unspecified
            var layers: BackdropLevels? = null
            onDrawBehind {
                val canvas = drawContext.canvas.nativeCanvas
                val scene = field.levels
                if (scene == null || !canvas.isHardwareAccelerated) {
                    drawRect(if (style.night) Color(0xFF343438) else Color(0xFFF6F5F4))
                    drawRect(style.tint)
                } else {
                    val position = origin.value - field.origin
                    if (position != previous || scene !== layers || !node.hasDisplayList()) {
                        scene.record(node, position, pad, side, dw, dh, wideW, wideH, style.night)
                        previous = position
                        layers = scene
                    }
                    canvas.drawRenderNode(node)
                }
            }
        }
    }
    then(optics)
}

@RequiresApi(33)
@OptIn(InternalHazeApi::class)
private class GlassRenderer : HazeEffectRenderer<SurfaceOptics> {
    private val node = RenderNode("Yibei glass")
    private val detail = RenderNode("Refracted detail")
    private val diffuse = RenderNode("Ambient colour")
    private var lastStyle: SurfaceOptics? = null
    private var lastDensity = 0f
    private var lastRadius = 0f
    private var lastInputSnapshot: HazeEffectInputSnapshot? = null
    private var hasInputSnapshot = false

    override fun HazeEffectDrawScope.draw(style: SurfaceOptics) {
        val canvas = drawContext.canvas.nativeCanvas
        val w = size.width.roundToInt()
        val h = size.height.roundToInt()
        if (w < 2 || h < 2) return
        if (!canvas.isHardwareAccelerated) {
            drawRect(if (style.night) Color(0xFF343438) else Color(0xFFF6F5F4))
            drawRect(style.tint)
            return
        }
        val r = (style.shape as? GlassShape)?.radius(size, this) ?: 0f
        // Keep the expanded field inside the actual node. Android can trim
        // offscreen padding before running an effect (especially in LazyRows).
        val pad = maxOf(16f * density, minOf(size.minDimension * .35f, 72f * density))
        // Put two independent filter outputs in a single RuntimeShader input.
        // Capture the scene once, then downsample that display list for the
        // broad field. Tiny sliders and opaque accent controls only need one.
        val layered = style.tone && !style.clearInput && !style.sampledPlate && w >= 24 && h >= 24
        val side = size.minDimension / density
        // Match the offscreen sampling rate to the smallest visible detail.
        // The shader's output, the outline and all glyphs stay at native size.
        val wideW = if (layered) (w + 5) / 6 else 0
        val wideH = if (layered) (h + 5) / 6 else 0
        val scale = when {
            style.sampledPlate -> .5f
            style.clearInput || style.blurDp == GlassBlur.TRACK || side < 32f -> 1f
            style.blurDp >= GlassBlur.POPUP || side >= 125f -> .34f
            side >= 84f || style.blurDp == GlassBlur.ACTION -> .50f
            else -> .75f
        }
        val dw = minOf((w * scale).roundToInt(), if (layered) w - wideW - 2 else w)
        val dh = (h * scale).roundToInt()
        val sx = dw / (w + 2f * pad)
        val sy = dh / (h + 2f * pad)
        val resized = node.setPosition(0, 0, w, h) || density != lastDensity ||
            lastStyle?.blurDp != style.blurDp || lastStyle?.tone != style.tone ||
            lastStyle?.clearInput != style.clearInput || lastStyle?.night != style.night ||
            lastStyle?.sampledPlate != style.sampledPlate
        // Haze 2.1 exposes an opaque snapshot for the exact source layers and transforms used by
        // this draw. Re-recording the same backdrop into every surface on every animation frame
        // needlessly rebuilds the detail atlas. Keep the live path: scrolling, source changes and
        // geometry changes produce a different snapshot and refresh it immediately.
        val snapshot = (this as? HazeEffectRuntimeDrawScope)?.inputSnapshot
        val inputChanged = snapshot == null || !hasInputSnapshot || snapshot != lastInputSnapshot
        val refreshInput = resized || inputChanged || !detail.hasDisplayList()
        if (resized) {
            detail.setPosition(0, 0, dw, dh)
            val radius = GlassBlur.detail(style.blurDp, side) * density
            // The sheet has already resolved both blur radii. Its controls
            // still bend the live plate, including the outlying reflection rays.
            detail.setRenderEffect(if (style.sampledPlate) null else
                android.graphics.RenderEffect.createBlurEffect(
                    radius * sx, radius * sy, android.graphics.Shader.TileMode.CLAMP))
            if (layered) {
                diffuse.setPosition(w - wideW, 0, w, wideH)
                val spread = minOf(21f, side * .32f) * density
                diffuse.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(
                    spread * wideW / (w + 2f * pad), spread * wideH / (h + 2f * pad),
                    android.graphics.Shader.TileMode.CLAMP))
            }
        }
        if (resized || lastStyle != style || r != lastRadius) {
            node.configureLens(style, size.width, size.height, r, density, pad, dw, dh, wideW, wideH)
            lastStyle = style
            lastDensity = density
            lastRadius = r
        }
        if (refreshInput) {
            val capture = detail.beginRecording()
            try {
                if (!style.clearInput) capture.drawColor(if (style.night) 0xff212227.toInt() else 0xfff7f6f2.toInt())
                capture.scale(sx, sy)
                capture.translate(pad, pad)
                val scene = this
                draw(this, layoutDirection, Canvas(capture), size) {
                    scene.drawInput()
                }
            } finally { detail.endRecording() }
        }
        if (layered && (resized || !diffuse.hasDisplayList())) {
            val low = diffuse.beginRecording()
            try {
                low.scale(wideW.toFloat() / dw, wideH.toFloat() / dh)
                low.drawRenderNode(detail)
            } finally { diffuse.endRecording() }
        }
        // Both parents contain references to the same detail RenderNode, not
        // copies of its pixels. Updating that child invalidates the filters;
        // the atlas commands and transforms only change when resized.
        if (resized || !node.hasDisplayList()) {
            val atlas = node.beginRecording()
            try {
                atlas.drawRenderNode(detail)
                if (layered) atlas.drawRenderNode(diffuse)
            } finally { node.endRecording() }
        }
        lastInputSnapshot = snapshot
        hasInputSnapshot = snapshot != null
        canvas.drawRenderNode(node)
    }

    override fun dispose() {
        clearDisplayLists()
    }

    override fun onTrimMemory(level: TrimMemoryLevel) {
        clearDisplayLists()
    }

    private fun clearDisplayLists() {
        lastInputSnapshot = null
        hasInputSnapshot = false
        node.discardDisplayList()
        diffuse.discardDisplayList()
        detail.discardDisplayList()
    }
}

internal fun Modifier.glassSurface(
    scene: HazeState?, shape: Shape, blur: Float, tint: Color = Color.Transparent,
    lift: Float = 0f, deflection: Float = 0f, tone: Boolean = true,
    clearInput: Boolean = false,
    castShadow: Boolean = true
): Modifier = composed {
    val dark = BrewColors.isDark
    val contour = shape.glassContour()
    val shadow = if (Build.VERSION.SDK_INT >= 33 && scene != null && contour is GlassShape &&
        castShadow && tone && !clearInput && blur != GlassBlur.TRACK && blur != GlassBlur.SHEET
    ) remember(contour, dark) { Modifier.glassShadow(contour, dark) } else Modifier
    val clipped = then(shadow).clip(contour)
    if (scene == null || Build.VERSION.SDK_INT < 31) {
        clipped.background(if (dark) Color(0xF0343438) else Color(0xF0F6F5F4)).background(tint)
    } else if (Build.VERSION.SDK_INT < 33) {
        clipped.liquidGlass(scene, blur.roundToInt().coerceAtLeast(2))
            .background(BrewColors.Paper.copy(alpha = if (dark) .27f else .22f)).background(tint)
    } else {
        val style = SurfaceOptics(contour, tint, dark, blur, lift.coerceIn(0f, 1f), deflection, tone,
            clearInput, sampledPlate = scene === LocalGlassPlate.current && !clearInput)
        val field = LocalBackdropField.current
        if (field != null && scene === field.source && blur == GlassBlur.BACKDROP && !clearInput && lift == 0f)
            clipped.backdropLens(field, style)
        else clipped.hazeEffect(GlassFactory, HazeInput.Sources(scene), style)
    }
}

// Cards and sheets form one plane. A field or an informational group inside
// them never creates a second backdrop; small, actionable controls may lift.
internal val LocalInsideSurface = compositionLocalOf { false }

// Pointer motion invalidates this draw layer alone. The card's live glass,
// reflected artwork and foreground have independent display lists.
private fun Modifier.touchLight(
    point: State<Offset>, pressure: State<Float>, dark: Boolean, accent: Boolean, tint: Color
): Modifier = graphicsLayer().drawWithCache {
    val large = ((size.minDimension / density - 60f) / 105f).coerceIn(0f, 1f)
    val reach = (49f + 29f * large) * density
    val radius = reach * 1.75f
    val pearl = Color.White
    // A bright surface has very little headroom. Give the soft white centre
    // a coloured falloff instead of washing it out with more white.
    val cool = tint.green > tint.red || tint.blue > tint.red
    val hue = if (cool) Color(0xFF79B8CD) else Color(0xFFFFB980)
    val light = if (dark || accent) {
        Brush.radialGradient(
            0f to pearl.copy(alpha = if (dark) .055f else .14f),
            .46f to pearl.copy(alpha = if (dark) .029f else .06f),
            1f to Color.Transparent, center = Offset.Zero, radius = radius)
    } else {
        Brush.radialGradient(
            0f to pearl.copy(alpha = .98f),
            .20f to pearl.copy(alpha = .72f),
            .46f to hue.copy(alpha = .155f),
            .70f to hue.copy(alpha = .065f),
            1f to hue.copy(alpha = 0f), center = Offset.Zero, radius = radius)
    }
    onDrawBehind {
        val intensity = pressure.value.coerceIn(0f, 1f)
        if (intensity > .001f) {
            val p = point.value
            translate(p.x, p.y) {
                drawCircle(light, radius, Offset.Zero, alpha = intensity)
            }
        }
    }
}.graphicsLayer()

internal fun Modifier.glassPlate(
    shape: Shape, color: Color, window: Boolean = false, raised: Boolean = false,
    control: Boolean = false
): Modifier = composed {
    val nested = !window && LocalInsideSurface.current
    val accent = color == BrewColors.Ink || color == BrewColors.Lime || color == Color(0xFFE9682D)
    val contour = shape.glassContour()
    if (nested && !control) return@composed clip(contour)
    val floating = !window && LocalFloatingAction.current
    val source = when {
        window -> LocalWindowScene.current
        floating -> LocalActionScene.current
        else -> LocalBackdropHaze.current
    }
    // Keep decorative tints restrained so local colours still come through.
    val tint = when {
        accent -> color.copy(alpha = if (floating) .76f else .86f)
        control && color == BrewColors.LimeSoft -> BrewColors.Lime.copy(alpha = .26f)
        color == BrewColors.Rose -> color.copy(alpha = .27f)
        color == BrewColors.Peach || color == BrewColors.Sky -> color.copy(alpha = .10f)
        else -> Color.Transparent
    }
    val plate = if (raised && (Build.VERSION.SDK_INT < 33 || accent || nested)) shadow(if (nested) 1.dp else 3.dp, contour, clip = false,
        ambientColor = Color.Black.copy(alpha = .06f), spotColor = Color.Black.copy(alpha = .09f)) else this
    if (window) return@composed plate.glassSurface(source, contour, GlassBlur.POPUP)
    val dark = BrewColors.isDark
    val point = remember { mutableStateOf(Offset.Zero) }
    val touch = rememberSelectionMotion(1, 0)
    val pressure = touch.lift
    val glow = remember(point, pressure, dark, accent, color) {
        Modifier.touchLight(point, pressure, dark, accent, color)
    }
    val reflectedArt = if (!control && source != null && Build.VERSION.SDK_INT >= 33) {
        remember(contour, dark) { artworkLight(contour, dark) }
    } else Modifier
    val responsive = if (control) plate.graphicsLayer {
        scaleX = 1f - .035f * pressure.value
        scaleY = scaleX
    } else plate
    responsive.pointerInput(touch) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var event = down
            var inside = false
            try {
                while (event.pressed) {
                    // A drag can outlive its hit target. Fade instead of pinning the light to the edge.
                    val p = event.position
                    val hit = p.x >= 0f && p.x < size.width && p.y >= 0f && p.y < size.height
                    if (hit) point.value = p
                    if (hit != inside) {
                        inside = hit
                        if (hit) touch.press() else touch.release()
                    }
                    event = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                }
            } finally { if (inside) touch.release() }
        }
    }.glassSurface(source, contour, if (floating) GlassBlur.ACTION else GlassBlur.BACKDROP, tint,
        tone = !accent, castShadow = !nested).then(glow).then(reflectedArt)
}

@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val background = if (BrewColors.isDark) R.drawable.mist_night else R.drawable.mist_day
    Image(painterResource(background), null, modifier, contentScale = ContentScale.FillBounds)
}

internal class LensGeometry(
    val motion: SelectionMotion, val stride: Dp, val width: Dp, val height: Dp, val growth: Float
)

// Sample the original icon mask directly. No full-width offscreen icon pass,
// and no new RenderEffect for each pointer position.
private const val glyphOptics = """
uniform shader icons;
uniform float2 bitmapScale;
uniform half4 ink;
uniform float2 center;
uniform float2 extent;
uniform float height;
half4 main(float2 p) {
    float2 axis = p - center;
    float r = min(extent.x, extent.y);
    float2 shoulder = max(extent - r, float2(0.));
    float2 d = axis - clamp(axis, -shoulder, shoulder);
    float lengthD = length(d);
    // Keep the displacement continuous on both sides of the rim. A steep
    // cutoff can split thin strokes when the lens is halfway across an icon.
    float edge = smoothstep(.34, .86, lengthD/r) * (1. - smoothstep(.86, 1.12, lengthD/r));
    float2 shift = d * (r*.14 * height * edge / max(1.,lengthD));
    return ink * icons.eval((p - shift) * bitmapScale).a;
}
"""

@Composable
internal fun DockGlyph(asset: Int, tint: Color, index: Int, lens: LensGeometry) {
    val image = ImageBitmap.imageResource(asset)
    val icon = Modifier.size(24.dp)
    val modifier = if (Build.VERSION.SDK_INT < 33) icon else {
        val optics = remember(image) {
            val source = android.graphics.BitmapShader(image.asAndroidBitmap(),
                android.graphics.Shader.TileMode.DECAL, android.graphics.Shader.TileMode.DECAL)
            source.setFilterMode(android.graphics.BitmapShader.FILTER_MODE_LINEAR)
            RuntimeShader(glyphOptics).apply { setInputShader("icons", source) }
        }
        val nearby by remember(lens, index) { derivedStateOf {
            lens.motion.lift.value > .001f && kotlin.math.abs(lens.motion.position - index) < 1.5f
        } }
        icon.drawWithCache {
            val paint = android.graphics.Paint()
            optics.setFloatUniform("bitmapScale", image.width / size.width, image.height / size.height)
            optics.setFloatUniform("ink", tint.red * tint.alpha, tint.green * tint.alpha, tint.blue * tint.alpha, tint.alpha)
            onDrawWithContent {
                if (!nearby) return@onDrawWithContent drawContent()
                val offset = lens.motion.position - index
                val up = lens.motion.lift.value
                val scale = 1f + (1f - kotlin.math.abs(offset)).coerceAtLeast(0f) * up * .15f
                val x = offset * lens.stride.toPx() / scale
                val halfWidth = lens.width.toPx() * .5f * (1f + up * (lens.growth + lens.motion.stretch)) / scale
                val halfHeight = (lens.height.toPx() * .5f + 10.dp.toPx() * up) / scale
                val bleed = halfHeight * .14f * up
                if (kotlin.math.abs(x) > halfWidth + center.x + bleed || !drawContext.canvas.nativeCanvas.isHardwareAccelerated)
                    return@onDrawWithContent drawContent()
                optics.setFloatUniform("center", center.x + x, center.y)
                optics.setFloatUniform("extent", halfWidth, halfHeight)
                optics.setFloatUniform("height", up)
                paint.shader = optics
                drawContext.canvas.nativeCanvas.drawRect(-bleed, -bleed, size.width + bleed, size.height + bleed, paint)
            }
        }
    }
    Image(image, null, modifier, colorFilter = ColorFilter.tint(tint))
}
