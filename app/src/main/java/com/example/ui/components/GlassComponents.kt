package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Custom extensions and utility composables for Premium Liquid Glass styling
@Composable
fun Modifier.glassBackground(
    cornerRadius: Dp = 24.dp,
    opacity: Float = 0.15f,
    borderOpacity: Float = 0.20f,
    glowColor: Color? = null
): Modifier {
    val infiniteTransition = rememberInfiniteTransition(label = "glass_glow")
    val alphaGlow by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    return this
        .shadow(
            elevation = 12.dp,
            shape = RoundedCornerShape(cornerRadius),
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.5f),
            spotColor = Color.Black.copy(alpha = 0.7f)
        )
        .drawBehind {
            // Simulated Acrylic Frosted Glass Brush
            val glassBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = opacity * 1.5f),
                    Color.White.copy(alpha = opacity * 0.4f),
                    Color.White.copy(alpha = opacity * 0.9f)
                )
            )

            val borderBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = borderOpacity * 1.8f),
                    Color.White.copy(alpha = borderOpacity * 0.2f),
                    Color.White.copy(alpha = borderOpacity * 0.9f)
                )
            )

            // Draw Glass Background
            drawRoundRect(
                brush = glassBrush,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            )

            // Draw Glowing borders if specific accent color is passed
            glowColor?.let { color ->
                drawRoundRect(
                    color = color.copy(alpha = borderOpacity * alphaGlow),
                    style = Stroke(width = 4f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                )
            }

            // Draw Frost Highlight Border
            drawRoundRect(
                brush = borderBrush,
                style = Stroke(width = 1.5f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            )
        }
        .clip(RoundedCornerShape(cornerRadius))
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    opacity: Float = 0.12f,
    borderOpacity: Float = 0.18f,
    glowColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    val scale by animateFloatAsState(
        targetValue = 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "click_scale"
    )

    Box(
        modifier = modifier
            .glassBackground(
                cornerRadius = cornerRadius,
                opacity = opacity,
                borderOpacity = borderOpacity,
                glowColor = glowColor
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = Color.White),
                        onClick = onClick
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun RgbBorderContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    rgbEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rgb_sweep")
    val angle by infiniteTransition.animateFloat(
        initialValue =  0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgb_angle"
    )

    val rainbowBrush = remember(angle) {
        if (rgbEnabled) {
            Brush.sweepGradient(
                colors = listOf(
                    Color(0xFFFF3366),
                    Color(0xFF33CCFF),
                    Color(0xFF33FF99),
                    Color(0xFFFFCC33),
                    Color(0xFFFF3366)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.1f))
            )
        }
    }

    Box(
        modifier = modifier
            .border(2.dp, rainbowBrush, RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        content()
    }
}
