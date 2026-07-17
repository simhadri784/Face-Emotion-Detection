package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.EmotionStatistic
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple

@Composable
fun NeonDonutChart(
    statistics: List<EmotionStatistic>,
    modifier: Modifier = Modifier
) {
    val totalCount = statistics.sumOf { it.count }
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(statistics) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Donut Canvas
        Box(
            modifier = Modifier
                .size(140.dp)
                .weight(1.2f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 32f
                val sizeDiff = strokeWidth * 1.5f
                val canvasSize = size.width
                val boundingSize = canvasSize - sizeDiff
                val boundingOffset = sizeDiff / 2

                var startAngle = -90f

                if (statistics.isEmpty()) {
                    // Draw placeholder empty state
                    drawArc(
                        color = Color(0xFF1E293B),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(boundingOffset, boundingOffset),
                        size = Size(boundingSize, boundingSize),
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    statistics.forEach { stat ->
                        val sweepAngle = (stat.count.toFloat() / totalCount * 360f) * animatedProgress.value
                        val color = Color(android.graphics.Color.parseColor(stat.colorHex))
                        
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = Offset(boundingOffset, boundingOffset),
                            size = Size(boundingSize, boundingSize),
                            style = Stroke(width = strokeWidth)
                        )
                        startAngle += sweepAngle
                    }
                }
            }
            
            // Central Text
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (statistics.isEmpty()) "0" else totalCount.toString(),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Logs",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Legend
        Column(
            modifier = Modifier.weight(1.8f)
        ) {
            if (statistics.isEmpty()) {
                Text(
                    text = "No detection records to chart",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                statistics.take(4).forEach { stat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(
                                    color = Color(android.graphics.Color.parseColor(stat.colorHex)),
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stat.emotion}: ${stat.percentage.toInt()}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${stat.count}x",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeonBarChart(
    data: List<Pair<String, Float>>, // Label, Confidence Value (0..1)
    modifier: Modifier = Modifier
) {
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(data) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        if (data.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No data to analyze",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                data.forEach { item ->
                    val barHeight = item.second * animatedProgress.value

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Value above the bar
                        Text(
                            text = "${(item.second * 100).toInt()}%",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        // Bar Canvas
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                        ) {
                            val brush = Brush.verticalGradient(
                                colors = listOf(NeonCyan, NeonPurple)
                            )
                            val cornerRadius = 8f
                            
                            // Draw glowing/filled rounded bar
                            drawRoundRect(
                                brush = brush,
                                topLeft = Offset(0f, size.height * (1f - barHeight)),
                                size = Size(size.width, size.height * barHeight),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Label
                        Text(
                            text = item.first,
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NeonTrendLineChart(
    points: List<Float>, // Confidence trends
    modifier: Modifier = Modifier
) {
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(points) {
        animatedProgress.snapTo(0f)
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (points.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Requires at least 2 sessions to chart a trend",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            ) {
                val width = size.width
                val height = size.height
                val maxVal = points.maxOrNull() ?: 1f
                val minVal = points.minOrNull() ?: 0f
                val range = if (maxVal == minVal) 1f else (maxVal - minVal)

                val stepX = width / (points.size - 1)
                
                val path = Path()
                val fillPath = Path()

                points.forEachIndexed { i, p ->
                    // Calculate mapped coordinates
                    val normY = (p - minVal) / range
                    val mappedY = height - (normY * height * 0.7f + height * 0.15f)
                    val mappedX = i * stepX

                    if (i == 0) {
                        path.moveTo(mappedX, mappedY)
                        fillPath.moveTo(mappedX, height)
                        fillPath.lineTo(mappedX, mappedY)
                    } else {
                        // Smooth curves or direct lines
                        val prevX = (i - 1) * stepX
                        val prevNormY = (points[i - 1] - minVal) / range
                        val prevMappedY = height - (prevNormY * height * 0.7f + height * 0.15f)

                        // Draw smooth Bezier curve
                        path.cubicTo(
                            (prevX + mappedX) / 2, prevMappedY,
                            (prevX + mappedX) / 2, mappedY,
                            mappedX, mappedY
                        )
                        fillPath.cubicTo(
                            (prevX + mappedX) / 2, prevMappedY,
                            (prevX + mappedX) / 2, mappedY,
                            mappedX, mappedY
                        )
                    }

                    if (i == points.size - 1) {
                        fillPath.lineTo(mappedX, height)
                        fillPath.close()
                    }
                }

                // Draw Area Gradient Fill
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(NeonBlue.copy(alpha = 0.25f * animatedProgress.value), Color.Transparent)
                    )
                )

                // Draw Neon Line Path
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(NeonCyan, NeonPurple)
                    ),
                    style = Stroke(width = 6f * animatedProgress.value)
                )

                // Draw circles on top of points
                points.forEachIndexed { i, p ->
                    val normY = (p - minVal) / range
                    val mappedY = height - (normY * height * 0.7f + height * 0.15f)
                    val mappedX = i * stepX

                    drawCircle(
                        color = NeonCyan,
                        radius = 8f * animatedProgress.value,
                        center = Offset(mappedX, mappedY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4f * animatedProgress.value,
                        center = Offset(mappedX, mappedY)
                    )
                }
            }
        }
    }
}
