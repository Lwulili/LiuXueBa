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
 * Minimalist, eye-friendly decorative background layer with soft ambient glows
 * and subtle geometric globe-arc accents.
 */
@Composable
fun AppBackgroundLayer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft top-right ambient mist glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.11f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.08f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.92f, h * 0.08f)
            )

            // Soft bottom-left warm-teal ambient mist glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiary.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.08f, h * 0.88f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.08f, h * 0.88f)
            )

            // Minimalist concentric trajectory arcs (top-right)
            val arcCenter = Offset(w * 1.02f, h * 0.02f)
            val strokeWidth = 1.2.dp.toPx()
            listOf(
                Triple(w * 0.42f, 0.075f, strokeWidth),
                Triple(w * 0.62f, 0.055f, strokeWidth),
                Triple(w * 0.82f, 0.035f, strokeWidth)
            ).forEach { (radius, alpha, width) ->
                drawCircle(
                    color = primary.copy(alpha = alpha),
                    radius = radius,
                    center = arcCenter,
                    style = Stroke(width = width)
                )
            }

            // Delicate minimalist dot accent (bottom-right)
            val dotSpacing = 18.dp.toPx()
            val dotRadius = 1.6.dp.toPx()
            val startX = w - dotSpacing * 5.2f
            val startY = h - dotSpacing * 4.8f
            for (row in 0 until 4) {
                for (col in 0 until 5) {
                    drawCircle(
                        color = primary.copy(alpha = 0.06f),
                        radius = dotRadius,
                        center = Offset(startX + col * dotSpacing, startY + row * dotSpacing)
                    )
                }
            }
        }
        content()
    }
}
