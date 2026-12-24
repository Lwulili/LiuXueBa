package com.example.liuxueba.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Clean, colorful pastel aurora background with soft multi-tone ambient glows
 * and subtle geometric accents.
 */
@Composable
fun AppBackgroundLayer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right fresh ocean-blue aurora glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF3B82F6).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.90f, h * 0.06f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.90f, h * 0.06f)
            )

            // Mid-left soft lavender-violet aurora glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF8B5CF6).copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(w * 0.05f, h * 0.38f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.05f, h * 0.38f)
            )

            // Bottom-right warm peach-coral glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFB923C).copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.78f),
                    radius = w * 0.76f
                ),
                radius = w * 0.76f,
                center = Offset(w * 0.92f, h * 0.78f)
            )

            // Bottom-left fresh mint-teal glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF14B8A6).copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.92f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.12f, h * 0.92f)
            )

            // Subtle concentric globe trajectory rings (top-right)
            val arcCenter = Offset(w * 1.02f, h * 0.02f)
            val strokeWidth = 1.2.dp.toPx()
            listOf(
                Triple(w * 0.38f, Color(0xFF2563EB).copy(alpha = 0.09f), strokeWidth),
                Triple(w * 0.58f, Color(0xFF7C3AED).copy(alpha = 0.065f), strokeWidth),
                Triple(w * 0.78f, Color(0xFF0EA5E9).copy(alpha = 0.045f), strokeWidth)
            ).forEach { (radius, color, width) ->
                drawCircle(
                    color = color,
                    radius = radius,
                    center = arcCenter,
                    style = Stroke(width = width)
                )
            }

            // Minimal colorful dot matrix accent (bottom-right)
            val dotSpacing = 18.dp.toPx()
            val dotRadius = 1.8.dp.toPx()
            val startX = w - dotSpacing * 5.0f
            val startY = h - dotSpacing * 4.6f
            val dotColors = listOf(
                Color(0xFF2563EB).copy(alpha = 0.10f),
                Color(0xFF7C3AED).copy(alpha = 0.09f),
                Color(0xFF0D9488).copy(alpha = 0.09f),
                Color(0xFFEA580C).copy(alpha = 0.09f)
            )
            for (row in 0 until 4) {
                for (col in 0 until 5) {
                    drawCircle(
                        color = dotColors[(row + col) % dotColors.size],
                        radius = dotRadius,
                        center = Offset(startX + col * dotSpacing, startY + row * dotSpacing)
                    )
                }
            }
        }
        content()
    }
}
