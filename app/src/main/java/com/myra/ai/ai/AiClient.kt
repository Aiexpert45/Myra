package com.myra.ai.ai

import com.myra.ai.data.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ChatTurn(val role: String, val content: String) // role: "user" or "assistant"

class AiException(val kind: Kind, message: String) : Exception(message) {
    enum class Kind { NO_KEY, NETWORK, AUTH, RATE_LIMIT, MODEL, SERVER, BLOCKED, OTHER }
}

/** Minimal AI client using only Android's built-in HTTP + JSON. No third-party networking libraries. */
object AiClient {
    private const val GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta"

    suspend fun chat(s: Settings, system: String, turns: List<ChatTurn>): String = withContext(Dispatchers.IO) {
        if (s.activeKey().isBlank()) {
            throw AiException(AiException.Kind.NO_KEY, "No API key yet. Open Settings → AI provider and add your key.")
        }
        if (s.provider == "gemini") geminiChat(s, system, turns) else openAiChat(s, system, turns)
    }

    suspend fun listModels(s: Settings): List<String> = withContext(Dispatchers.IO) {
        if (s.activeKey().isBlank()) {
            throw AiException(AiException.Kind.NO_KEY, "Enter your API key first.")
        }
        if (s.provider == "gemini") {
            val res = JSONObject(request("GET", "$GEMINI_BASE/models?pageSize=200", mapOf("x-goog-api-key" to s.geminiKey), null))
            val arr = res.optJSONArray("models") ?: JSONArray()
            val out = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                val methods = m.optJSONArray("supportedGenerationMethods")
                var ok = false
                if (methods != null) {
                    for (j in 0 until methods.length()) if (methods.getString(j) == "generateContent") ok = true
                }
                if (ok) out.add(m.optString("name").removePrefix("models/"))
            }
            out.filter { it.startsWith("gemini") }.sorted()
        } else {
            val url = s.openAiBaseUrl.trim().trimEnd('/') + "/models"
            val res = JSONObject(request("GET", url, mapOf("Authorization" to "Bearer ${s.openAiKey}"), null))
            val arr = res.optJSONArray("data") ?: JSONArray()
            val out = ArrayList<String>()
            for (i in 0 until arr.length()) out.add(arr.getJSONObject(i).optString("id"))
            out.filter { it.isNotBlank() }.sorted()
        }
    }

    private fun geminiChat(s: Settings, system: String, turns: List<ChatTurn>): String {
        val contents = JSONArray()
        for (t in turns) {
            contents.put(
                JSONObject()
                    .put("role", if (t.role == "user") "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", t.content)))
            )
        }
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.8).put("maxOutputTokens", 2048))
        val model = s.geminiModel.trim().removePrefix("models/")
        val raw = request(
            "POST", "$GEMINI_BASE/models/$model:generateContent",
            mapOf("x-goog-api-key" to s.geminiKey), body.toString()
        )
        val json = JSONObject(raw)
        val cands = json.optJSONArray("candidates")
        if (cands == null || cands.length() == 0) {
            val reason = json.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
            if (reason.isNotEmpty()) {
                throw AiException(AiException.Kind.BLOCKED, "The AI declined to answer this request ($reason). Try rephrasing.")
            }
            throw AiException(AiException.Kind.OTHER, "The AI returned an empty answer. Please try again.")
        }
        val parts = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
        val sb = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text"))
        }
        val text = sb.toString().trim()
        if (text.isEmpty()) {
            throw AiException(AiException.Kind.OTHER, "The AI returned an empty answer. Please try again.")
        }
        return text
    }

    private fun openAiChat(s: Settings, system: String, turns: List<ChatTurn>): String {
        val msgs = JSONArray()
        msgs.put(JSONObject().put("role", "system").put("content", system))
        for (t in turns) {
            msgs.put(JSONObject().put("role", if (t.role == "user") "user" else "assistant").put("content", t.content))
        }
        val body = JSONObject()
            .put("model", s.openAiModel.trim())
            .put("messages", msgs)
            .put("temperature", 0.8)
        val url = s.openAiBaseUrl.trim().trimEnd('/') + "/chat/completions"
        val raw = request("POST", url, mapOf("Authorization" to "Bearer ${s.openAiKey}"), body.toString())
        val choices = JSONObject(raw).optJSONArray("choices")
        val text = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty().trim()
        if (text.isEmpty()) {
            throw AiException(AiException.Kind.OTHER, "The AI returned an empty answer. Please try again.")
        }
        return text
    }

    private fun request(method: String, url: String, headers: Map<String, String>, body: String?): String {
        val conn: HttpURLConnection = try {
            URL(url).openConnection() as HttpURLConnection
        } catch (e: Exception) {
            throw AiException(AiException.Kind.OTHER, "That web address looks invalid. Check the Base URL in AI provider settings.")
        }
        try {
            conn.requestMethod = method
            conn.connectTimeout = 20000
            conn.readTimeout = 60000
            for ((k, v) in headers) conn.setRequestProperty(k, v)
            conn.setRequestProperty("Accept", "application/json")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) throw mapError(code, text)
            return text
        } catch (e: AiException) {
            throw e
        } catch (e: IOException) {
            throw AiException(AiException.Kind.NETWORK, "Can't reach the AI service. Check your internet connection and try again.")
        } catch (e: Exception) {
            throw AiException(AiException.Kind.OTHER, "Unexpected problem talking to the AI service: ${e.message}")
        } finally {
            conn.disconnect()
        }
    }

    private fun mapError(code: Int, body: String): AiException {
        var msg = ""
        try {
            msg = JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        } catch (e: Exception) {
            // body was not JSON
        }
        val short = msg.take(160)
        return when {
            code == 401 || code == 403 || (code == 400 && msg.contains("API key", ignoreCase = true)) ->
                AiException(
                    AiException.Kind.AUTH,
                    "The API key was rejected ($code). Check the key in Settings → AI provider, and that your account or region is allowed to use this API. $short"
                )
            code == 404 ->
                AiException(
                    AiException.Kind.MODEL,
                    "That model or address was not found. In AI provider settings tap “Fetch models” and pick one that is available to you."
                )
            code == 429 ->
                AiException(
                    AiException.Kind.RATE_LIMIT,
                    "Free-tier limit reached (too many requests or the daily quota is used up). Wait a minute, try again tomorrow, or pick another model/provider."
                )
            code >= 500 ->
                AiException(AiException.Kind.SERVER, "The AI service is having trouble right now ($code). Please try again shortly.")
            else ->
                AiException(AiException.Kind.OTHER, "The AI service returned an error ($code). $short")
        }
    }
}
