package com.moonlit.dreams.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import com.moonlit.dreams.ui.theme.MoonlitColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * The night sky behind every screen: a very quiet vertical gradient plus a
 * handful of subdued stars that breathe extremely slowly.
 */
@Composable
fun NightSky(
    modifier: Modifier = Modifier,
    starCount: Int = 42,
    seed: Int = 3,
    showGlow: Boolean = true,
    content: @Composable () -> Unit = {},
) {
    val transition = rememberInfiniteTransition(label = "sky")
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "twinkle",
    )
    val stars = remember(starCount, seed) {
        val random = Random(seed)
        List(starCount) {
            Triple(
                random.nextFloat(),
                random.nextFloat() * 0.72f,
                random.nextFloat() * 0.55f + 0.12f,
            )
        }
    }

    Box(modifier.background(MoonlitColors.Midnight)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to MoonlitColors.MidnightDeep,
                    0.35f to MoonlitColors.Midnight,
                    1f to Color(0xFF0B0E17),
                ),
            )
            if (showGlow) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MoonlitColors.PaleCyan.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.14f),
                        radius = size.minDimension * 0.55f,
                    ),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.78f, size.height * 0.14f),
                )
            }
            stars.forEachIndexed { index, (x, y, alpha) ->
                val phase = (twinkle + index / starCount.toFloat()) % 1f
                val pulse = 0.45f + 0.55f * kotlin.math.abs(sin(phase * PI)).toFloat()
                drawCircle(
                    color = MoonlitColors.Moonlight.copy(alpha = alpha * pulse * 0.5f),
                    radius = (0.7f + alpha * 1.5f) * density,
                    center = Offset(size.width * x, size.height * y),
                )
            }
        }
        content()
    }
}

/**
 * The application's signature mark: a slim crescent with an inner rim of light.
 * Drawn, not rasterised, so it stays crisp at any size.
 */
@Composable
fun CrescentMoon(
    modifier: Modifier = Modifier,
    progress: Float = 1f,
    glow: Float = 0.55f,
    strokeWidth: Float = 3.2f,
    color: Color = MoonlitColors.Moonlight,
) {
    Canvas(modifier) {
        val radius = size.minDimension * 0.34f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.16f * glow),
                    MoonlitColors.PaleCyan.copy(alpha = 0.05f * glow),
                    Color.Transparent,
                ),
                center = center,
                radius = radius * 2.6f,
            ),
            radius = radius * 2.6f,
            center = center,
        )

        // Crescent = full disc minus an offset disc, drawn with Path difference.
        val disc = Path().apply {
            addOval(
                Rect(
                    center = Offset(center.x - radius * 0.16f, center.y),
                    radius = radius,
                ),
            )
        }
        val bite = Path().apply {
            addOval(
                Rect(
                    center = Offset(center.x + radius * 0.62f, center.y - radius * 0.22f),
                    radius = radius * 0.94f,
                ),
            )
        }
        val crescent = Path.combine(PathOperation.Difference, disc, bite)

        drawPath(
            path = crescent,
            brush = Brush.linearGradient(
                colors = listOf(
                    MoonlitColors.Moonlight,
                    MoonlitColors.PaleCyan.copy(alpha = 0.92f),
                ),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius * 0.6f),
            ),
            alpha = 0.95f,
        )
        drawPath(
            path = crescent,
            color = MoonlitColors.Moonlight.copy(alpha = 0.28f),
            style = Stroke(width = strokeWidth * density * progress),
        )

        // A few very faint companions near the crescent.
        listOf(
            Offset(center.x + radius * 1.35f, center.y - radius * 0.95f) to 0.45f,
            Offset(center.x - radius * 1.5f, center.y + radius * 0.9f) to 0.3f,
            Offset(center.x + radius * 0.6f, center.y + radius * 1.5f) to 0.22f,
        ).forEach { (offset, alpha) ->
            drawCircle(
                color = MoonlitColors.Moonlight.copy(alpha = alpha * glow),
                radius = 1.6f * density,
                center = offset,
            )
        }
    }
}

/** Small hairline divider tuned for the midnight palette. */
@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = MoonlitColors.OutlineSoft) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}
