package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.PointF
import android.graphics.Rect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.FaceAnalyzer
import com.example.camera.FaceDetectionState
import com.example.ui.EmotionViewModel
import com.example.ui.components.FloatingParticles
import com.example.ui.components.GlassmorphicCard
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonYellow
import java.util.concurrent.Executors

@Composable
fun DetectorScreen(
    viewModel: EmotionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Request Camera Permission natively
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        viewModel.startNewSession()
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            FloatingParticles()
            GlassmorphicCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Permission Required",
                        tint = NeonPurple,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Camera Permission Required",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "EmotionAI Pro requires access to your front camera to perform real-time facial expression and cognitive emotion scanning.",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Text("Grant Camera Access", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else {
        DetectorDashboard(viewModel, modifier)
    }
}

@Composable
fun DetectorDashboard(
    viewModel: EmotionViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()

    val faceState by viewModel.faceState.collectAsState()
    val emotion by viewModel.currentEmotion.collectAsState()
    val confidence by viewModel.currentConfidence.collectAsState()
    val aiResponse by viewModel.aiResponse.collectAsState()
    val isGeneratingAi by viewModel.isGeneratingAi.collectAsState()

    // 5-second face lost timeout tracker
    var timeSinceLastFaceSeen by remember { mutableStateOf(0L) }
    var showNoFaceWarning by remember { mutableStateOf(false) }

    LaunchedEffect(faceState.isFaceDetected) {
        if (faceState.isFaceDetected) {
            timeSinceLastFaceSeen = System.currentTimeMillis()
            showNoFaceWarning = false
        } else {
            // Check if 5 seconds pass without a face
            while (!viewModel.faceState.value.isFaceDetected) {
                delay(1000)
                if (System.currentTimeMillis() - timeSinceLastFaceSeen >= 5000) {
                    showNoFaceWarning = true
                    break
                }
            }
        }
    }

    // Scanning Line Animation Progress (0f to 1f)
    val infiniteTransition = rememberInfiniteTransition(label = "LaserScan")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Scan"
    )

    // Camera Lifecycle bindings
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember { PreviewView(context) }
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    // Bind camera to lifecycle exactly once when previewView or lifecycleOwner is ready, avoiding recomposition binding loops
    LaunchedEffect(previewView, lifecycleOwner) {
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor, FaceAnalyzer { state ->
                            viewModel.updateFaceState(state)
                        })
                    }

                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                // Handle binding errors gracefully
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
            } catch (e: Exception) {
                // ignore
            }
            cameraExecutor.shutdown()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Upper telemetry info bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            color = if (faceState.isFaceDetected) NeonGreen else NeonYellow,
                            shape = CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (faceState.isFaceDetected) "✓ COGNITIVE LINK READY" else "SEARCHING FOR FACE...",
                    color = if (faceState.isFaceDetected) NeonGreen else NeonYellow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "FPS",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "FPS: ${faceState.fps}",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large camera stream preview container with glowing cyber overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(2.dp, Brush.linearGradient(listOf(NeonCyan, NeonPurple)), RoundedCornerShape(24.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            // Camera Preview View (Bound exactly once in the LaunchedEffect above)
            AndroidView(
                factory = { ctx ->
                    previewView.apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                modifier = Modifier.fillMaxSize(),
                update = {
                    // Left intentionally empty to prevent constant re-binding and buffer queue abandonment during recompositions
                }
            )

            // Neon Scanning Laser & Target Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height

                // Moving scanner bar
                val lineY = scanProgress * canvasHeight
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, NeonCyan, Color.Transparent)
                    ),
                    start = Offset(0f, lineY),
                    end = Offset(canvasWidth, lineY),
                    strokeWidth = 6f
                )

                // Face bounding box overlay (if detected)
                val box = faceState.boundingBox
                val imgW = faceState.imageWidth
                val imgH = faceState.imageHeight

                if (faceState.isFaceDetected && box != null && imgW > 0 && imgH > 0) {
                    // Coordinates mapping: scale coordinates to canvas size
                    val scaleX = canvasWidth / imgW
                    val scaleY = canvasHeight / imgH

                    // Front camera is mirrored, so we mirror the X coordinates
                    val left = canvasWidth - (box.right * scaleX)
                    val right = canvasWidth - (box.left * scaleX)
                    val top = box.top * scaleY
                    val bottom = box.bottom * scaleY

                    val boxW = right - left
                    val boxH = bottom - top

                    // Draw glowing green bounding box
                    drawRoundRect(
                        color = NeonCyan,
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(24f, 24f),
                        style = Stroke(
                            width = 6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(30f, 15f), 0f)
                        )
                    )

                    // Draw glowing crosshairs in corners
                    val cornerLen = 40f
                    // Top-Left
                    drawLine(NeonCyan, Offset(left, top), Offset(left + cornerLen, top), 10f)
                    drawLine(NeonCyan, Offset(left, top), Offset(left, top + cornerLen), 10f)
                    // Top-Right
                    drawLine(NeonCyan, Offset(right, top), Offset(right - cornerLen, top), 10f)
                    drawLine(NeonCyan, Offset(right, top), Offset(right, top + cornerLen), 10f)
                    // Bottom-Left
                    drawLine(NeonCyan, Offset(left, bottom), Offset(left + cornerLen, bottom), 10f)
                    drawLine(NeonCyan, Offset(left, bottom), Offset(left, bottom - cornerLen), 10f)
                    // Bottom-Right
                    drawLine(NeonCyan, Offset(right, bottom), Offset(right - cornerLen, bottom), 10f)
                    drawLine(NeonCyan, Offset(right, bottom), Offset(right, bottom - cornerLen), 10f)

                    // Draw Facial Landmarks (eyes, nose, mouth)
                    faceState.landmarks.forEach { pt ->
                        val mappedX = canvasWidth - (pt.x * scaleX)
                        val mappedY = pt.y * scaleY

                        drawCircle(
                            color = NeonPurple,
                            radius = 6f,
                            center = Offset(mappedX, mappedY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 2.5f,
                            center = Offset(mappedX, mappedY)
                        )
                    }
                }
            }

            // Lost face warning card overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = showNoFaceWarning,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Alert",
                            tint = NeonYellow,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Face Detected",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Please center your face inside the camera view and move slightly closer to begin scanning.",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Center Panel: Live Emotion & Circular Confidence Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassmorphicCard(
                modifier = Modifier
                    .weight(1.3f)
                    .height(100.dp)
                    .padding(end = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "DETECTED EXPRESSION",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (faceState.isFaceDetected) emotion else "Analyzing...",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            GlassmorphicCard(
                modifier = Modifier
                    .weight(1f)
                    .height(100.dp)
                    .padding(start = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(54.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { if (faceState.isFaceDetected) confidence else 0f },
                            modifier = Modifier.fillMaxSize(),
                            color = NeonCyan,
                            strokeWidth = 5.dp,
                            trackColor = Color(0xFF1E293B)
                        )
                        Text(
                            text = "${if (faceState.isFaceDetected) (confidence * 100).toInt() else 0}%",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "SCORE",
                            color = Color(0xFF94A3B8),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Confidence",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // CTA Trigger AI Analysis
        Button(
            onClick = { viewModel.triggerAiAnalysis() },
            enabled = !isGeneratingAi && faceState.isFaceDetected,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color(0xFF1E293B)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(
                    brush = if (faceState.isFaceDetected) {
                        Brush.horizontalGradient(listOf(NeonCyan, NeonPurple))
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
                    },
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isGeneratingAi) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Deep Analysis Processing...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Analyze",
                        tint = if (faceState.isFaceDetected) Color.Black else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Generate AI Mood Report",
                        color = if (faceState.isFaceDetected) Color.Black else Color.Gray,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Dynamic AI Mood Analysis Response display
        AnimatedVisibility(
            visible = aiResponse.isNotEmpty() || isGeneratingAi,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            GlassmorphicCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Gemini AI",
                            tint = NeonPurple,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "COGNITIVE INTELLIGENCE OUTPUT",
                            color = NeonPurple,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isGeneratingAi) {
                        // Glowing pulse skeleton loader
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .background(Color(0xFF1E293B), RoundedCornerShape(4.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(14.dp)
                                    .background(Color(0xFF1E293B), RoundedCornerShape(4.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(14.dp)
                                    .background(Color(0xFF1E293B), RoundedCornerShape(4.dp))
                            )
                        }
                    } else {
                        Text(
                            text = aiResponse,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Start
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Success / Saved check
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Saved",
                                tint = NeonGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Session synced and saved to local Room history",
                                color = NeonGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
