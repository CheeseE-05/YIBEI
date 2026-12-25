package com.brewkin.beanbook.ui.components

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

// The straight run comes from the SwiftUI .continuous path. Fit the shoulders
// to its rasterised mask at 3x: the composited edge turns a little earlier than
// the exported Béziers. Join the circular middle at 0.6 rad with a shared tangent.
internal const val CORNER_RUN = 1.528665f
private const val JOIN_X = .435358f
private const val JOIN_Y = .174664f
private const val ARC_X = .333054f
private const val ARC_Y = .244654f
private const val SHOULDER_X = .644993f
private const val SHOULDER_Y = .031245f
private const val SHORT_ARM = .84f
private const val ARM_DELTA = .05f

internal val GlassCapsule = GlassShape(CornerSize(50))

internal data class GlassShape(val corner: CornerSize) : Shape {
    constructor(radius: Dp) : this(CornerSize(radius))

    fun radius(size: Size, density: Density): Float =
        corner.toPx(size, density).coerceIn(0f, size.minDimension * .5f)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = radius(size, density)
        val rect = Rect(0f, 0f, w, h)
        if (r <= 0f) return Outline.Rectangle(rect)
        if (w == h && r == w * .5f) return Outline.Rounded(RoundRect(rect, CornerRadius(r)))
        val x = minOf(w * .5f, CORNER_RUN * r)
        val y = minOf(h * .5f, CORNER_RUN * r)
        val dx = (x - r) / (CORNER_RUN - 1f)
        val dy = (y - r) / (CORNER_RUN - 1f)
        val x1 = SHORT_ARM * r + ARM_DELTA * dx
        val y1 = SHORT_ARM * r + ARM_DELTA * dy
        val u = SHOULDER_X * r
        val v = SHOULDER_Y * r
        val a = JOIN_X * r
        val b = JOIN_Y * r
        val c = ARC_X * r
        val d = ARC_Y * r
        val path = Path().apply {
            moveTo(x, 0f)
            lineTo(w - x, 0f)
            cubicTo(w - x1, 0f, w - u, v, w - a, b)
            cubicTo(w - c, d, w - d, c, w - b, a)
            cubicTo(w - v, u, w, y1, w, y)
            lineTo(w, h - y)
            cubicTo(w, h - y1, w - v, h - u, w - b, h - a)
            cubicTo(w - d, h - c, w - c, h - d, w - a, h - b)
            cubicTo(w - u, h - v, w - x1, h, w - x, h)
            lineTo(x, h)
            cubicTo(x1, h, u, h - v, a, h - b)
            cubicTo(c, h - d, d, h - c, b, h - a)
            cubicTo(v, h - u, 0f, h - y1, 0f, h - y)
            lineTo(0f, y)
            cubicTo(0f, y1, v, u, b, a)
            cubicTo(d, c, c, d, a, b)
            cubicTo(u, v, x1, 0f, x, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

// Compose's CircleShape is a 50% rounded rectangle, also used for long tracks.
internal fun Shape.glassContour(): Shape =
    if (this is RoundedCornerShape && topStart == topEnd && topStart == bottomStart && topStart == bottomEnd)
        GlassShape(topStart) else this

// Work in one octant, in units of radius. Project onto the outer cubic along its normal
// so the reflection and the refracted image follow the clip through the join.
internal const val cornerOptics = """
float3 continuousCorner(float2 point, float limit) {
    float span = min(limit, $CORNER_RUN);
    float2 radial = float2(1.) - point;
    float len = max(.0001, length(radial));
    float3 arc = float3(radial / len, 1. - len);
    float join = point.x - $JOIN_X - .684137 * (point.y - $JOIN_Y);
    if (join <= -.04) return arc;
    if (point.x >= span) return float3(0., 1., point.y);
    float s = (span - 1.) / ($CORNER_RUN - 1.);
    float x1 = $SHORT_ARM + $ARM_DELTA * s;
    float a = 3. * (x1 - span);
    float b = 3. * ($SHOULDER_X - x1) - a;
    float c = $JOIN_X - span - a - b;
    float e = 3. * $SHOULDER_Y;
    float f = $JOIN_Y - e;
    float t = clamp((span - point.x) / (span - $JOIN_X), 0., 1.);
    t -= .42 * s * t * (1. - t);
    float2 delta;
    float2 tangent;
    for (int i = 0; i < 3; ++i) {
        delta = point - float2(span + t * (a + t * (b + c * t)), t*t * (e + f * t));
        tangent = float2(a + t * (2. * b + 3. * c * t), t * (2. * e + 3. * f * t));
        if (i < 2) t = clamp(t + dot(delta, tangent) / dot(tangent, tangent), 0., 1.);
    }
    float2 n = normalize(float2(tangent.y, -tangent.x));
    float3 shoulder = float3(n, dot(delta, n));
    return mix(arc, shoulder, smoothstep(-.04, .04, join));
}
"""
