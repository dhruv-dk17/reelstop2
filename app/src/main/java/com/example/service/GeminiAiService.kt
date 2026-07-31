package com.example.service

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiQuotaState(
    val requestsUsedToday: Int = 0,
    val dailyLimit: Int = 20,
    val lastGeneratedAdvice: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class GeminiAiService private constructor(context: Context) {

    private val sharedPrefs = context.getSharedPreferences("reelstop_ai_prefs", Context.MODE_PRIVATE)

    private val _quotaState = MutableStateFlow(
        AiQuotaState(
            requestsUsedToday = sharedPrefs.getInt("requests_today", 0),
            dailyLimit = 20,
            lastGeneratedAdvice = sharedPrefs.getString("last_advice", "") ?: ""
        )
    )
    val quotaState: StateFlow<AiQuotaState> = _quotaState.asStateFlow()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    init {
        checkAndResetDailyQuota()
    }

    private fun checkAndResetDailyQuota() {
        val lastDay = sharedPrefs.getInt("last_request_day", -1)
        val currentDay = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
        if (lastDay != currentDay) {
            sharedPrefs.edit()
                .putInt("last_request_day", currentDay)
                .putInt("requests_today", 0)
                .apply()
            _quotaState.value = _quotaState.value.copy(requestsUsedToday = 0)
        }
    }

    private fun incrementQuota(): Boolean {
        checkAndResetDailyQuota()
        val current = _quotaState.value.requestsUsedToday
        if (current >= _quotaState.value.dailyLimit) {
            _quotaState.value = _quotaState.value.copy(
                errorMessage = "Daily AI API limit reached (${_quotaState.value.dailyLimit}/${_quotaState.value.dailyLimit} requests used today)."
            )
            return false
        }
        val next = current + 1
        sharedPrefs.edit().putInt("requests_today", next).apply()
        _quotaState.value = _quotaState.value.copy(requestsUsedToday = next, errorMessage = null)
        return true
    }

    suspend fun generateAiHabitAdvice(reelsScrolled: Int, minutesWatched: Int, lockoutsCount: Int): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            val fallback = "💡 AI Tip: You've scrolled $reelsScrolled reels today ($minutesWatched mins). Practice a 5-second deep breath before opening short-form video apps!"
            _quotaState.value = _quotaState.value.copy(lastGeneratedAdvice = fallback)
            return@withContext fallback
        }

        if (!incrementQuota()) {
            return@withContext _quotaState.value.lastGeneratedAdvice.ifEmpty {
                "Daily AI limit reached (20/20 requests). Take a break and try again tomorrow!"
            }
        }

        _quotaState.value = _quotaState.value.copy(isLoading = true, errorMessage = null)

        val prompt = """
            You are the ReelStop AI Anti-Doomscroll Coach.
            Analyze the user's current digital usage today:
            - Reels/Shorts scrolled: $reelsScrolled
            - Total doomscroll time: $minutesWatched minutes
            - Strict emergency lockouts triggered: $lockoutsCount

            Provide a short, direct, 2-sentence empathetic & motivational coaching advice to help them reset their dopamine baseline and stop mindless scrolling. Be friendly and witty.
        """.trimIndent()

        try {
            val jsonBody = JSONObject().apply {
                val contents = JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(
                        JSONObject().put("text", prompt)
                    ))
                )
                put("contents", contents)
            }

            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
                .post(jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseText = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val jsonResponse = JSONObject(responseText)
                val candidates = jsonResponse.optJSONArray("candidates")
                val firstCandidate = candidates?.optJSONObject(0)
                val content = firstCandidate?.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                val aiReply = parts?.optJSONObject(0)?.optString("text") ?: "Stay mindful of your screen time!"

                val cleaned = aiReply.trim()
                sharedPrefs.edit().putString("last_advice", cleaned).apply()
                _quotaState.value = _quotaState.value.copy(
                    lastGeneratedAdvice = cleaned,
                    isLoading = false
                )
                cleaned
            } else {
                Log.e("GeminiAiService", "API Error: ${response.code} $responseText")
                val err = "AI Coach unavailable (${response.code}). Take a 2-minute walk!"
                _quotaState.value = _quotaState.value.copy(isLoading = false, errorMessage = "API error ${response.code}")
                err
            }
        } catch (e: Exception) {
            Log.e("GeminiAiService", "Network Exception", e)
            val err = "AI Coach offline. Remember: quality real-life focus beats quick video clips!"
            _quotaState.value = _quotaState.value.copy(isLoading = false, errorMessage = e.localizedMessage)
            err
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: GeminiAiService? = null

        fun getInstance(context: Context): GeminiAiService {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GeminiAiService(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
