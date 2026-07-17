package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.EmotionViewModel
import com.example.ui.NavigationScreen
import com.example.ui.components.AnimatedNeonBackground
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DetectorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EmotionAITheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: EmotionViewModel = viewModel()
            EmotionAITheme {
                val currentScreen by viewModel.currentScreen.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        BentoHeader(modifier = Modifier.statusBarsPadding())
                    },
                    bottomBar = {
                        EmotionBottomNavigation(
                            currentScreen = currentScreen,
                            onNavigate = { screen -> viewModel.navigateTo(screen) }
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Aurora background blobs
                        AnimatedNeonBackground()

                        Crossfade(
                            targetState = currentScreen,
                            modifier = Modifier.padding(innerPadding),
                            label = "ScreenTransition"
                        ) { screen ->
                            when (screen) {
                                NavigationScreen.Home -> HomeScreen(viewModel = viewModel)
                                NavigationScreen.Detector -> DetectorScreen(viewModel = viewModel)
                                NavigationScreen.Analytics -> AnalyticsScreen(viewModel = viewModel)
                                NavigationScreen.Settings -> SettingsScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BentoHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo and Title Row
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(NeonPurple, NeonCyan)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Bento Logo",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(10.dp))
            
            Column {
                Text(
                    text = "EmotionAI Pro",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "NEURAL ENGINE V4.2 ACTIVE",
                    color = NeonCyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
        
        // Active Status Pill (REC 04:12 / LIVE badge)
        Row(
            modifier = Modifier
                .background(Color(0xFF0F172A).copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(100.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "PulsingDot")
            val alphaPulse by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "Pulse"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(Color.Red.copy(alpha = alphaPulse), CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "REC 04:12",
                color = Color(0xFFCBD5E1),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EmotionBottomNavigation(
    currentScreen: NavigationScreen,
    onNavigate: (NavigationScreen) -> Unit
) {
    NavigationBar(
        containerColor = Color(0xFF0F172A).copy(alpha = 0.95f), // Translucent deep slate
        tonalElevation = 8.dp
    ) {
        // Home Item
        NavigationBarItem(
            selected = currentScreen is NavigationScreen.Home,
            onClick = { onNavigate(NavigationScreen.Home) },
            icon = {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Home",
                    modifier = Modifier.size(24.dp)
                )
            },
            label = {
                Text(
                    text = "Home",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NeonCyan,
                unselectedIconColor = Color(0xFF64748B),
                selectedTextColor = NeonCyan,
                unselectedTextColor = Color(0xFF64748B),
                indicatorColor = NeonCyan.copy(alpha = 0.12f)
            ),
            modifier = Modifier.testTag("nav_home_button")
        )

        // Detector Item
        NavigationBarItem(
            selected = currentScreen is NavigationScreen.Detector,
            onClick = { onNavigate(NavigationScreen.Detector) },
            icon = {
                Icon(
                    imageVector = Icons.Default.CameraFront,
                    contentDescription = "Scan",
                    modifier = Modifier.size(24.dp)
                )
            },
            label = {
                Text(
                    text = "Scan",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NeonCyan,
                unselectedIconColor = Color(0xFF64748B),
                selectedTextColor = NeonCyan,
                unselectedTextColor = Color(0xFF64748B),
                indicatorColor = NeonCyan.copy(alpha = 0.12f)
            ),
            modifier = Modifier.testTag("nav_detector_button")
        )

        // Analytics Item
        NavigationBarItem(
            selected = currentScreen is NavigationScreen.Analytics,
            onClick = { onNavigate(NavigationScreen.Analytics) },
            icon = {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = "Analytics",
                    modifier = Modifier.size(24.dp)
                )
            },
            label = {
                Text(
                    text = "Analytics",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NeonCyan,
                unselectedIconColor = Color(0xFF64748B),
                selectedTextColor = NeonCyan,
                unselectedTextColor = Color(0xFF64748B),
                indicatorColor = NeonCyan.copy(alpha = 0.12f)
            ),
            modifier = Modifier.testTag("nav_analytics_button")
        )

        // Settings Item
        NavigationBarItem(
            selected = currentScreen is NavigationScreen.Settings,
            onClick = { onNavigate(NavigationScreen.Settings) },
            icon = {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(24.dp)
                )
            },
            label = {
                Text(
                    text = "Settings",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = NeonCyan,
                unselectedIconColor = Color(0xFF64748B),
                selectedTextColor = NeonCyan,
                unselectedTextColor = Color(0xFF64748B),
                indicatorColor = NeonCyan.copy(alpha = 0.12f)
            ),
            modifier = Modifier.testTag("nav_settings_button")
        )
    }
}
