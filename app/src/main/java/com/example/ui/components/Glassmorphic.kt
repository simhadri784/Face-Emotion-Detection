package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import kotlin.random.Random

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit
) {
    val bentoBorder = Color(0xFF1E293B) // slate-800 hex representation

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF0F172A).copy(alpha = 0.4f)) // bg-slate-900/40 translucent
            .border(1.dp, bentoBorder, RoundedCornerShape(cornerRadius))
    ) {
        content()
    }
}

@Composable
fun AnimatedNeonBackground(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundGlow")
    val animOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(40000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GlowOffset"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Radial glowing gradients representing aurora glow blobs
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonPurple.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(width * 0.2f + animOffset % 100f, height * 0.2f),
                radius = width * 0.6f
            ),
            radius = width * 0.6f,
            center = Offset(width * 0.2f + animOffset % 100f, height * 0.2f)
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(width * 0.8f - animOffset % 80f, height * 0.7f),
                radius = width * 0.5f
            ),
            radius = width * 0.5f,
            center = Offset(width * 0.8f - animOffset % 80f, height * 0.7f)
        )
    }
}

@Composable
fun FloatingParticles(
    modifier: Modifier = Modifier,
    count: Int = 18
) {
    val infiniteTransition = rememberInfiniteTransition(label = "Particles")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Float"
    )

    val particles = remember {
        List(count) {
            ParticleData(
                startX = Random.nextFloat(),
                startY = Random.nextFloat(),
                size = Random.nextFloat() * 4f + 2f,
                speed = Random.nextFloat() * 0.2f + 0.1f,
                alpha = Random.nextFloat() * 0.4f + 0.2f
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        particles.forEach { particle ->
            val currentY = (particle.startY - (animProgress * particle.speed)) % 1.0f
            val actualY = if (currentY < 0) currentY + 1.0f else currentY
            
            drawCircle(
                color = NeonCyan.copy(alpha = particle.alpha),
                radius = particle.size,
                center = Offset(particle.startX * width, actualY * height)
            )
        }
    }
}

private data class ParticleData(
    val startX: Float,
    val startY: Float,
    val size: Float,
    val speed: Float,
    val alpha: Float
)
