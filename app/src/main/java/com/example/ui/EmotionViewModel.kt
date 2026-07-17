package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.Rect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.camera.FaceDetectionState
import com.example.data.AppDatabase
import com.example.data.EmotionRepository
import com.example.data.EmotionSession
import com.example.network.GeminiNetworkManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class NavigationScreen {
    object Home : NavigationScreen()
    object Detector : NavigationScreen()
    object Analytics : NavigationScreen()
    object Settings : NavigationScreen()
}

data class EmotionStatistic(
    val emotion: String,
    val count: Int,
    val percentage: Float,
    val colorHex: String
)

class EmotionViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = EmotionRepository(db.emotionDao())

    // Navigation State
    private val _currentScreen = MutableStateFlow<NavigationScreen>(NavigationScreen.Home)
    val currentScreen: StateFlow<NavigationScreen> = _currentScreen.asStateFlow()

    fun navigateTo(screen: NavigationScreen) {
        _currentScreen.value = screen
    }

    // Active Face State
    private val _faceState = MutableStateFlow(FaceDetectionState())
    val faceState: StateFlow<FaceDetectionState> = _faceState.asStateFlow()

    // Derived Emotion & Confidence
    private val _currentEmotion = MutableStateFlow("Neutral")
    val currentEmotion: StateFlow<String> = _currentEmotion.asStateFlow()

    private val _currentConfidence = MutableStateFlow(0.85f)
    val currentConfidence: StateFlow<Float> = _currentConfidence.asStateFlow()

    // Tracking for current live camera session
    private val _sessionEmotionCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val sessionEmotionCounts: StateFlow<Map<String, Int>> = _sessionEmotionCounts.asStateFlow()

    // Mood Analysis response
    private val _aiResponse = MutableStateFlow<String>("")
    val aiResponse: StateFlow<String> = _aiResponse.asStateFlow()

    private val _isGeneratingAi = MutableStateFlow(false)
    val isGeneratingAi: StateFlow<Boolean> = _isGeneratingAi.asStateFlow()

    // Selected Session for dialog detail view
    private val _selectedSession = MutableStateFlow<EmotionSession?>(null)
    val selectedSession: StateFlow<EmotionSession?> = _selectedSession.asStateFlow()

    fun selectSession(session: EmotionSession?) {
        _selectedSession.value = session
    }

    // Capture state
    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    fun setCapturedBitmap(bitmap: Bitmap?) {
        _capturedBitmap.value = bitmap
    }

    // Room Database sessions history
    val sessionsList: StateFlow<List<EmotionSession>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun updateFaceState(state: FaceDetectionState) {
        _faceState.value = state
        if (state.isFaceDetected) {
            // Process facial cues to determine emotion
            deriveEmotionFromState(state)
        } else {
            // Gradually decay confidence or set to Neutral
            _currentConfidence.value = 0.0f
        }
    }

    private fun deriveEmotionFromState(state: FaceDetectionState) {
        val smiling = state.smilingProbability
        val leftEye = state.leftEyeOpenProbability
        val rightEye = state.rightEyeOpenProbability

        val emotion: String
        val confidence: Float

        when {
            smiling >= 0.75f -> {
                emotion = "Excited 😍"
                confidence = smiling
            }
            smiling >= 0.35f -> {
                emotion = "Happy 😀"
                confidence = smiling
            }
            leftEye >= 0.0f && rightEye >= 0.0f && leftEye < 0.2f && rightEye < 0.2f -> {
                emotion = "Thoughtful 😐" // Closed eyes / squint / blink
                confidence = 0.70f
            }
            leftEye >= 0.95f && rightEye >= 0.95f && smiling < 0.15f -> {
                // Highly open eyes with no smile
                if (state.boundingBox != null && state.boundingBox.width() < state.imageWidth * 0.2) {
                    emotion = "Surprise 😲"
                    confidence = 0.75f
                } else {
                    emotion = "Neutral 😐"
                    confidence = 0.88f
                }
            }
            smiling >= 0.0f && smiling < 0.10f -> {
                emotion = "Sad 😢"
                confidence = 0.65f + (0.10f - smiling) * 2.0f
            }
            else -> {
                emotion = "Neutral 😐"
                confidence = 0.85f
            }
        }

        _currentEmotion.value = emotion
        _currentConfidence.value = confidence

        // Record for current session distribution
        val emotionKey = emotion.split(" ")[0] // Happy, Sad, etc.
        val currentCounts = _sessionEmotionCounts.value.toMutableMap()
        currentCounts[emotionKey] = (currentCounts[emotionKey] ?: 0) + 1
        _sessionEmotionCounts.value = currentCounts
    }

    fun startNewSession() {
        _sessionEmotionCounts.value = emptyMap()
        _aiResponse.value = ""
        _faceState.value = FaceDetectionState()
    }

    fun saveCurrentSession(notes: String = "") {
        val counts = _sessionEmotionCounts.value
        if (counts.isEmpty()) return

        val dominant = counts.maxByOrNull { it.value }?.key ?: "Neutral"
        val total = counts.values.sum().toFloat()
        
        // Build readable breakdown
        val breakdownList = counts.map { (emo, count) ->
            val pct = (count / total * 100).toInt()
            "$emo:$pct"
        }
        val breakdownStr = breakdownList.joinToString(",")

        viewModelScope.launch(Dispatchers.IO) {
            val session = EmotionSession(
                dominantEmotion = dominant,
                confidence = _currentConfidence.value.coerceAtLeast(0.5f),
                emotionBreakdown = breakdownStr,
                notes = if (notes.isNotEmpty()) notes else _aiResponse.value,
                recommendations = "🌿 Walk,🎵 Music,💧 Hydrate,😴 Sleep"
            )
            repository.insert(session)
        }
    }

    fun triggerAiAnalysis() {
        val counts = _sessionEmotionCounts.value
        val currentEmo = _currentEmotion.value
        if (counts.isEmpty() && currentEmo == "Neutral") return

        _isGeneratingAi.value = true
        _aiResponse.value = "AI Engine is analyzing your session telemetry..."

        val total = counts.values.sum().toFloat()
        val breakdownList = counts.map { (emo, count) ->
            val pct = if (total > 0) (count / total * 100).toInt() else 100
            "$emo ($pct%)"
        }
        val historyJson = breakdownList.joinToString(", ")

        viewModelScope.launch {
            try {
                // Call Gemini for futuristic mood recommendations
                val response = withContext(Dispatchers.IO) {
                    GeminiNetworkManager.analyzeMood(historyJson, currentEmo)
                }
                _aiResponse.value = response
                // Automatically save to local history with the full AI report
                saveCurrentSession(response)
            } catch (e: Exception) {
                _aiResponse.value = "Unable to connect to AI Mind: ${e.localizedMessage}"
            } finally {
                _isGeneratingAi.value = false
            }
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
        }
    }

    // UI helper to get statistical summary
    fun getEmotionStatistics(sessions: List<EmotionSession>): List<EmotionStatistic> {
        if (sessions.isEmpty()) return emptyList()

        val total = sessions.size.toFloat()
        val counts = sessions.groupBy { it.dominantEmotion }.mapValues { it.value.size }

        val colors = mapOf(
            "Happy" to "#00E5FF", // Cyan Neon
            "Excited" to "#7C4DFF", // Purple Neon
            "Neutral" to "#448AFF", // Blue Neon
            "Sad" to "#FF5252", // Red Neon
            "Surprise" to "#FFD740", // Yellow Neon
            "Thoughtful" to "#29B6F6" // Light Blue
        )

        return counts.map { (emo, count) ->
            val percentage = (count / total) * 100f
            val color = colors[emo] ?: "#7F8C8D"
            EmotionStatistic(emo, count, percentage, color)
        }.sortedByDescending { it.count }
    }

    fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}
