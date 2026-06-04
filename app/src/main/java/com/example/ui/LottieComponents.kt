package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.airbnb.lottie.compose.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JuicyLottieAnimation(
    assetName: String,
    modifier: Modifier = Modifier,
    iterations: Int = LottieConstants.IterateForever
) {
    val compositionResult = rememberLottieComposition(LottieCompositionSpec.Asset(assetName))
    val composition = compositionResult.value

    if (composition != null) {
        LottieAnimation(
            composition = composition,
            iterations = iterations,
            modifier = modifier
        )
    } else {
        // High-end glowing rotating canvas fallback animation
        val infiniteTransition = rememberInfiniteTransition(label = "canvas_fallback")
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(4000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotate"
        )
        val pulseScale by infiniteTransition.animateFloat(
            initialValue = 0.8f,
            targetValue = 1.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )

        Canvas(modifier = modifier) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.width.coerceAtMost(size.height) / 2.5f
            val radius = baseRadius * pulseScale

            // Draw glowing outer aura
            drawCircle(
                color = Color(0x22FFD700),
                radius = radius * 1.4f,
                center = center
            )

            // Draw rotating star beams
            rotate(rotation, center) {
                for (i in 0 until 8) {
                    val angle = (i * Math.PI / 4).toFloat()
                    val endX = center.x + cos(angle) * radius * 1.2f
                    val endY = center.y + sin(angle) * radius * 1.2f
                    drawLine(
                        color = Color(0x66FFD700),
                        start = center,
                        end = Offset(endX, endY),
                        strokeWidth = 5f
                    )
                }
            }

            // Draw center orb
            drawCircle(
                color = Color(0xFFFFB300),
                radius = radius * 0.5f,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = radius * 0.25f,
                center = center
            )
        }
    }
}
