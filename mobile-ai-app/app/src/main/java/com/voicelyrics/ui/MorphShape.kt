package com.voicelyrics.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.voicelyrics.model.ButtonShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Every button shape is stored the same way: the distance from the centre to the edge at
 * [SAMPLES] evenly spaced angles, as a fraction of the button size. Two shapes then morph by
 * interpolating these distances. 120 samples (3° steps) include 45°, 90°, 135° and 270°, so the
 * corners of the square and the triangle stay sharp.
 */
internal object ShapeGeometry {
    const val SAMPLES = 120

    private val TRIANGLE = listOf(0f to -0.5f, 0.5f to 0.5f, -0.5f to 0.5f)

    fun radii(shape: ButtonShape): FloatArray = FloatArray(SAMPLES) { i ->
        val angle = 2.0 * PI * i / SAMPLES
        radius(shape, cos(angle).toFloat(), sin(angle).toFloat())
    }

    private fun radius(shape: ButtonShape, dx: Float, dy: Float): Float = when (shape) {
        ButtonShape.CIRCLE -> 0.5f
        ButtonShape.SQUARE -> 0.5f / max(abs(dx), abs(dy))
        // Superellipse |x|^n + |y|^n = r^n: a smooth, iOS-like rounded square.
        ButtonShape.ROUNDED_SQUARE -> {
            val n = 5.0
            (0.5 / (abs(dx).toDouble().pow(n) + abs(dy).toDouble().pow(n)).pow(1.0 / n)).toFloat()
        }
        ButtonShape.TRIANGLE -> rayToPolygon(dx, dy, TRIANGLE)
    }

    /** Distance from the origin along (dx, dy) to the edge of a convex polygon around the origin. */
    private fun rayToPolygon(dx: Float, dy: Float, vertices: List<Pair<Float, Float>>): Float {
        var best = Float.MAX_VALUE
        for (i in vertices.indices) {
            val (ax, ay) = vertices[i]
            val (bx, by) = vertices[(i + 1) % vertices.size]
            val ex = bx - ax
            val ey = by - ay
            val denom = dx * ey - dy * ex
            if (abs(denom) < 1e-6f) continue
            val t = (ax * ey - ay * ex) / denom // distance along the ray
            val s = (ax * dy - ay * dx) / denom // position along the edge
            if (t > 0f && s in -1e-4f..1.0001f) best = minOf(best, t)
        }
        return best
    }

    fun lerp(from: FloatArray, to: FloatArray, t: Float) =
        FloatArray(from.size) { from[it] + (to[it] - from[it]) * t }
}

/** A shape given as distances from the centre (see [ShapeGeometry]). */
private class RadialShape(private val radii: FloatArray) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        for (i in radii.indices) {
            val angle = 2.0 * PI * i / radii.size
            val x = cx + cos(angle).toFloat() * radii[i] * size.width
            val y = cy + sin(angle).toFloat() * radii[i] * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** A [Shape] that morphs with a spring whenever [target] changes. */
@Composable
fun animatedButtonShape(target: ButtonShape): Shape {
    val targetRadii = remember(target) { ShapeGeometry.radii(target) }
    var from by remember { mutableStateOf(targetRadii) }
    var to by remember { mutableStateOf(targetRadii) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetRadii) {
        if (to === targetRadii) return@LaunchedEffect
        // Start from wherever the current (possibly unfinished) morph is.
        from = ShapeGeometry.lerp(from, to, progress.value)
        to = targetRadii
        progress.snapTo(0f)
        progress.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
    }

    val t = progress.value
    return remember(from, to, t) { RadialShape(ShapeGeometry.lerp(from, to, t)) }
}
