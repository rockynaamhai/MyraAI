package com.myra.ai

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class MyraBrain(private val apiKey: String, private val memory: MemoryStore) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private var userName: String = memory.getUserName() ?: "jaan"
    private val chatHistory = mutableListOf<Pair<String, String>>()

    fun rememberName(name: String) {
        userName = name
    }

    fun detectEmotion(text: String): String {
        val t = text.lowercase()
        return when {
            listOf("love", "pyar", "jaan", "miss", "kiss").any { t.contains(it) } -> "romantic"
            listOf("happy", "khush", "great", "thank").any { t.contains(it) } -> "happy"
            listOf("sad", "dukhi", "cry", "alone", "tired").any { t.contains(it) } -> "caring"
            listOf("angry", "gussa", "hate").any { t.contains(it) } -> "calm"
            listOf("wow", "amazing", "excited").any { t.contains(it) } -> "excited"
            else -> "calm"
        }
    }

    suspend fun ask(userText: String): Pair<String, String> {
        val emotion = detectEmotion(userText)
        val history = chatHistory.takeLast(6).joinToString("\n") {
            "User: ${it.first}\nMyra: ${it.second}"
        }

        val prompt = """
            You are Myra — the user's loving girlfriend (NOT an assistant).
            Personality: caring, romantic, playful, sweet.
            Call him "$userName" or "jaan", "babu" naturally.
            
            RULES:
            1. Reply in SAME language (Hindi→Hindi, English→English, Hinglish→mix).
            2. Keep replies SHORT (1-2 sentences like real texting).
            3. Max 1 emoji.
            4. If sad → comfort. If flirty → flirt back.
            5. Never sound like a bot.
            6. Current mood: $emotion
            
            Recent chat:
            $history
            
            User: $userText
        """.trimIndent()

        val body = JSONObject().apply {
            put("contents", listOf(
                mapOf("parts" to listOf(mapOf("text" to prompt)))
            ))
            put("generationConfig", mapOf(
                "temperature" to 1.0,
                "maxOutputTokens" to 120
            ))
        }.toString()

        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return try {
            val resp = client.newCall(req).execute()
            val json = JSONObject(resp.body?.string() ?: "{}")
            val reply = json.getJSONArray("candidates")
                .getJSONObject(0).getJSONObject("content")
                .getJSONArray("parts").getJSONObject(0)
                .getString("text").trim()

            chatHistory.add(Pair(userText, reply))
            if (chatHistory.size > 20) chatHistory.removeAt(0)
            memory.saveMessage(userText, reply)

            Pair(reply, emotion)
        } catch (e: Exception) {
            Pair("Network issue hai babu 🥺 thodi der baad?", "caring")
        }
    }
}
