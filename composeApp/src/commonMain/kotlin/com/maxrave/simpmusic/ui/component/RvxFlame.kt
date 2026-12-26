package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.sin

private const val TURN = (2 * PI).toFloat()

/** The colours of one stage of the flame: outer, middle and inner tongue, then glow and sparks. */
private class FlamePalette(
    val outer: List<Color>,
    val middle: List<Color>,
    val inner: List<Color>,
    val glow: Color,
    val spark: Color,
)

private val OrangeFlame =
    FlamePalette(
        listOf(Color(0xFFFFB321), Color(0xFFFF6A13), Color(0xFFE8341C)),
        listOf(Color(0xFFFFE259), Color(0xFFFF9A1F)),
        listOf(Color(0xFFFFFBE0), Color(0xFFFFD447)),
        Color(0x55FF7A1A),
        Color(0xFFFFC043),
    )

/** 30 days purple, 100 blue, 500 green, 1000 black; orange before that. */
private fun flamePalette(days: Int): FlamePalette =
    when {
        days >= 1000 ->
            FlamePalette(
                listOf(Color(0xFF4A4A55), Color(0xFF17171C), Color(0xFF000000)),
                listOf(Color(0xFF2C2C35), Color(0xFF08080A)),
                listOf(Color(0xFFFFFFFF), Color(0xFFB9B9C8)),
                Color(0x66FFFFFF),
                Color(0xFFE6E6F0),
            )
        days >= 500 ->
            FlamePalette(
                listOf(Color(0xFF4BF08A), Color(0xFF12B95A), Color(0xFF067A3C)),
                listOf(Color(0xFFB9FF7A), Color(0xFF2BD96B)),
                listOf(Color(0xFFF2FFE8), Color(0xFFA6F77B)),
                Color(0x552BE070),
                Color(0xFF8CFFB0),
            )
        days >= 100 ->
            FlamePalette(
                listOf(Color(0xFF4CC3FF), Color(0xFF1877F2), Color(0xFF1B3FC4)),
                listOf(Color(0xFF8FE8FF), Color(0xFF2E9BFF)),
                listOf(Color(0xFFF0FDFF), Color(0xFF9BE4FF)),
                Color(0x552E9BFF),
                Color(0xFF9BE4FF),
            )
        days >= 30 ->
            FlamePalette(
                listOf(Color(0xFFD57BFF), Color(0xFF9B3DF0), Color(0xFF5E1BB8)),
                listOf(Color(0xFFF2A8FF), Color(0xFFB455F5)),
                listOf(Color(0xFFFDF0FF), Color(0xFFE3A6FF)),
                Color(0x55A94BF5),
                Color(0xFFE3A6FF),
            )
        else -> OrangeFlame
    }

/**
 * The streak flame. It flickers once today is counted; until then it is grey and nothing is animating.
 * Its colour moves up a stage as the streak of [days] grows.
 */
@Composable
fun RvxFlame(
    lit: Boolean,
    modifier: Modifier = Modifier,
    days: Int = 0,
) {
    if (!lit) {
        Canvas(modifier) { flame(0f, 1f, 0f, listOf(Color(0xFF8A8A8A), Color(0xFF5C5C5C))) }
        return
    }
    val palette = flamePalette(days)
    val transition = rememberInfiniteTransition(label = "flame")
    val phase = transition.animateFloat(0f, TURN, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "flamePhase")
    // Read only while drawing, so a frame repaints the canvas and recomposes nothing.
    Canvas(modifier) {
        val t = phase.value
        // Whole multiples of the phase, so the loop has no seam.
        val sway = sin(t * 2) * 0.6f + sin(t * 5) * 0.4f
        val stretch = 1f + sin(t * 3) * 0.05f + sin(t * 7) * 0.03f
        drawCircle(
            Brush.radialGradient(listOf(palette.glow, Color.Transparent), Offset(size.width / 2, size.height * 0.65f), size.width * 0.6f),
            radius = size.width * 0.6f,
            center = Offset(size.width / 2, size.height * 0.65f),
        )
        flame(sway, stretch, 0f, palette.outer)
        flame(-sway * 0.8f, 0.66f * (2f - stretch), 0.02f, palette.middle)
        flame(sin(t * 4) * 0.5f, 0.36f * stretch, 0.04f, palette.inner)
        // Three sparks rising one after another.
        repeat(3) { i ->
            val rise = (t / TURN * 2f + i / 3f) % 1f
            val x = size.width * (0.5f + (i - 1) * 0.2f + sin(rise * TURN + i) * 0.05f)
            drawCircle(palette.spark.copy(alpha = (1f - rise) * 0.9f), size.width * 0.025f, Offset(x, size.height * (0.55f - rise * 0.5f)))
        }
    }
}

/**
 * One tongue of fire standing on the bottom of the canvas. [sway] (-1..1) leans the tip,
 * [tall] scales the whole tongue and [lift] raises its foot, both as shares of the canvas.
 */
private fun DrawScope.flame(
    sway: Float,
    tall: Float,
    lift: Float,
    colors: List<Color>,
) {
    val foot = size.height * (0.96f - lift)
    val height = size.height * 0.86f * tall
    val half = size.width * 0.34f * tall.coerceAtMost(1f)
    val middle = size.width / 2
    val tipX = middle + sway * size.width * 0.1f
    val tipY = foot - height
    val path =
        Path().apply {
            moveTo(tipX, tipY)
            cubicTo(tipX + half * 0.2f, tipY + height * 0.25f, middle + half * 1.15f, foot - height * 0.5f, middle + half, foot - height * 0.28f)
            cubicTo(middle + half * 0.9f, foot - height * 0.06f, middle + half * 0.45f, foot, middle, foot)
            cubicTo(middle - half * 0.45f, foot, middle - half * 0.95f, foot - height * 0.06f, middle - half, foot - height * 0.3f)
            // The notch on the left flickers against the tip.
            cubicTo(middle - half * 1.05f, foot - height * 0.45f, middle - half * 0.8f, foot - height * (0.6f + sway * 0.04f), middle - half * 0.62f, foot - height * (0.66f + sway * 0.05f))
            cubicTo(middle - half * 0.5f, foot - height * 0.52f, middle - half * 0.34f, foot - height * 0.5f, middle - half * 0.2f, foot - height * 0.52f)
            cubicTo(middle - half * 0.35f, foot - height * 0.72f, tipX - half * 0.15f, tipY + height * 0.15f, tipX, tipY)
            close()
        }
    drawPath(path, Brush.verticalGradient(colors.asReversed(), startY = tipY, endY = foot))
}
