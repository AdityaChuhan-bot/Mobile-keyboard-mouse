package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.ui.theme.AmoledBackground
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiquidBackground(
    modifier: Modifier = Modifier,
    amoledMode: Boolean = false,
    lowEndHardware: Boolean = false
) {
    if (amoledMode) {
        Box(modifier = modifier.fillMaxSize().background(AmoledBackground))
        return
    }

    if (lowEndHardware) {
        // Optimized battery saver gradient
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F0C20),
                            Color(0xFF05020B)
                        )
                    )
                )
        )
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "liquid_bg")
    
    // Animation phases for floating colored spheres
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time_ticks"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Dark background base
        drawRect(Color(0xFF0B071E))

        // Blob 1: Cyan/Teal
        val x1 = width * 0.3f + width * 0.15f * sin(time)
        val y1 = height * 0.25f + height * 0.1f * cos(time)
        drawGlowBlob(
            center = Offset(x1, y1),
            radius = width * 0.45f,
            color = Color(0x3B00F0FF)
        )

        // Blob 2: Hot Pink
        val x2 = width * 0.7f + width * 0.12f * cos(time + 1.5f)
        val y2 = height * 0.65f + height * 0.15f * sin(time + 1.2f)
        drawGlowBlob(
            center = Offset(x2, y2),
            radius = width * 0.5f,
            color = Color(0x36FF2E93)
        )

        // Blob 3: Neon Purple
        val x3 = width * 0.5f + width * 0.1f * sin(time + 3.1f)
        val y3 = height * 0.45f + height * 0.2f * cos(time + 2.5f)
        drawGlowBlob(
            center = Offset(x3, y3),
            radius = width * 0.6f,
            color = Color(0x2E9E00FF)
        )
    }
}

private fun DrawScope.drawGlowBlob(
    center: Offset,
    radius: Float,
    color: Color
) {
    if (radius <= 0) return
    val shaderBrush = androidx.compose.ui.graphics.Brush.radialGradient(
        colors = listOf(color, Color.Transparent),
        center = center,
        radius = radius
    )
    drawCircle(
        brush = shaderBrush,
        radius = radius,
        center = center
    )
}
