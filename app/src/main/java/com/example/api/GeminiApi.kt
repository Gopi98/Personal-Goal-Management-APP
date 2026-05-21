package com.example.api

import com.example.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@Serializable
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

@Serializable
data class Content(
    val parts: List<Part>
)

@Serializable
data class Part(
    val text: String? = null
)

@Serializable
data class GenerateContentResponse(
    val candidates: List<Candidate>
)

@Serializable
data class Candidate(
    val content: Content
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
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

suspend fun prioritizeTasksWithGemini(tasks: List<String>): String = withContext(Dispatchers.IO) {
    val apiKey = BuildConfig.GEMINI_API_KEY
    if (apiKey == "MY_GEMINI_API_KEY" || apiKey.isBlank()) {
        return@withContext "Please add your Gemini API Key in the Secrets Panel."
    }

    val prompt = "Here are my tasks for today: \n${tasks.joinToString("\n")}\n\nPlease prioritize them based on the Eisenhower matrix, tell me what to do first, and give me a brief motivational quote. Keep it short, positive, and action-oriented."
    val request = GenerateContentRequest(
        contents = listOf(Content(parts = listOf(Part(text = prompt))))
    )
    try {
        val response = RetrofitClient.service.generateContent(apiKey, request)
        response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No response from Gemini."
    } catch (e: Exception) {
        "Error: ${e.message}"
    }
}

suspend fun getRoutineCoachNudge(mood: String, tasksCount: Int): String = withContext(Dispatchers.IO) {
    val apiKey = BuildConfig.GEMINI_API_KEY
    if (apiKey == "MY_GEMINI_API_KEY" || apiKey.isBlank()) {
        return@withContext "Please add your Gemini API Key in the Secrets Panel to get customized coaching!"
    }

    val prompt = "The user is currently feeling '$mood' and has $tasksCount tasks on their checklist today. Provide a custom, highly motivating productivity nudge, a helpful tip, or a relevant zen proverb suited to their current energy level or state of mind. Keep it light, inspiring, and concise (under 80 words)."
    val request = GenerateContentRequest(
        contents = listOf(Content(parts = listOf(Part(text = prompt))))
    )
    try {
        val response = RetrofitClient.service.generateContent(apiKey, request)
        response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "\"The journey of a thousand miles begins with a single step.\" Focus on what you can control right now!"
    } catch (e: Exception) {
        "Stay positive! \"The journey of a thousand miles begins with a single step.\" Focus on the task at hand."
    }
}
