package com.example.network

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    @Json(name = "contents") val contents: List<Content>,
    @Json(name = "generationConfig") val generationConfig: GenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    @Json(name = "parts") val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    @Json(name = "text") val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    @Json(name = "temperature") val temperature: Float? = null,
    @Json(name = "responseMimeType") val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    @Json(name = "candidates") val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @Json(name = "content") val content: Content? = null
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GeminiApiService::class.java)
    }
}

object GeminiNetworkManager {
    suspend fun analyzeMood(emotionHistoryJson: String, currentEmotion: String): String {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Unable to perform advanced AI analysis: Gemini API key is missing. Please add your key in the Secrets panel."
        }

        val prompt = """
            Analyze the following emotion session statistics and generate a highly personalized, futuristic mood analysis.
            
            Current Detected Emotion: $currentEmotion
            Recent Session Emotion History:
            $emotionHistoryJson
            
            Please provide the analysis in clean, structured plain text with 3 sections:
            1. COGNITIVE SUMMARY: A beautiful, supportive 2-3 sentence summary of the user's emotional state, written in a modern, professional, yet deeply empathetic tone. Refer to them appearing "thoughtful", "relaxed", or "energetic" based on the statistics.
            2. VIBE SCORE: A percentage rating (e.g., "Vibe Rating: 85% - Serene / Focused") based on the positive emotions detected.
            3. RECOMMENDATIONS: Exactly 3 numbered, creative recommendations (e.g., "1. Take a short walk", "2. Listen to calming music", "3. Stay hydrated"). Make them personalized to the detected dominant emotion (for Sad/Angry, emphasize comfort, walks, or music; for Happy/Excited, emphasize continuing productive work or sharing positive vibes).
        """.trimIndent()

        val systemInstructionText = """
            You are the core intelligence of EmotionAI Pro, an advanced cognitive analysis platform.
            Your style is futuristic, supportive, and exceptionally polished, avoiding default generic phrases.
            Do not use markdown formatting tags like bold (**) or bullet points unless strictly necessary, and format recommendations cleanly with numbers.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            generationConfig = GenerationConfig(temperature = 0.7f),
            systemInstruction = Content(parts = listOf(Part(text = systemInstructionText)))
        )

        return try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "Mood analysis generated successfully but returned no content."
        } catch (e: Exception) {
            "AI Analysis Offline: ${e.localizedMessage ?: "Network error"}"
        }
    }
}
