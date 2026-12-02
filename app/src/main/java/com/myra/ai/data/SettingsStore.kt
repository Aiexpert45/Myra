package com.myra.ai.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Settings(
    val provider: String = "gemini", // "gemini" or "openai"
    val geminiKey: String = "",
    val geminiModel: String = "gemini-3.8-flash",
    val openAiKey: String = "",
    val openAiBaseUrl: String = "https://api.openai.com/v1",
    val openAiModel: String = "gpt-4o-mini",
    val personality: String = "friendly", // friendly, professional, playful, calm
    val customInstructions: String = "",
    val userName: String = "",
    val replyLanguage: String = "auto", // auto, english, roman_urdu, urdu
    val speechLocale: String = "en-US",
    val autoSpeak: Boolean = true,
    val memoryEnabled: Boolean = false,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.1f
) {
    fun activeKey(): String = if (provider == "gemini") geminiKey else openAiKey
    fun activeModel(): String = if (provider == "gemini") geminiModel else openAiModel
    fun providerLabel(): String = if (provider == "gemini") "Gemini" else "OpenAI-compatible"
}

/** Stores settings. API keys live in EncryptedSharedPreferences (AndroidX Security). */
class SettingsStore(private val ctx: Context) {
    private var secure = true
    private val memSecrets = HashMap<String, String>()
    private val prefs: SharedPreferences = createPrefs()

    val state: StateFlow<Settings>
    private val mutable: MutableStateFlow<Settings>

    init {
        mutable = MutableStateFlow(load())
        state = mutable
    }

    private fun createPrefs(): SharedPreferences {
        fun enc(): SharedPreferences = EncryptedSharedPreferences.create(
            ctx,
            "myra_secure_prefs",
            MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        return try {
            enc()
        } catch (e: Exception) {
            try {
                ctx.deleteSharedPreferences("myra_secure_prefs")
                enc()
            } catch (e2: Exception) {
                // Secure storage unavailable: keep API keys in memory only (never written to disk).
                secure = false
                ctx.getSharedPreferences("myra_prefs_nokeys", Context.MODE_PRIVATE)
            }
        }
    }

    private fun getSecret(k: String): String =
        if (secure) prefs.getString(k, "") ?: "" else memSecrets[k] ?: ""

    private fun load(): Settings {
        val d = Settings()
        return Settings(
            provider = prefs.getString("provider", d.provider) ?: d.provider,
            geminiKey = getSecret("geminiKey"),
            geminiModel = prefs.getString("geminiModel", d.geminiModel) ?: d.geminiModel,
            openAiKey = getSecret("openAiKey"),
            openAiBaseUrl = prefs.getString("openAiBaseUrl", d.openAiBaseUrl) ?: d.openAiBaseUrl,
            openAiModel = prefs.getString("openAiModel", d.openAiModel) ?: d.openAiModel,
            personality = prefs.getString("personality", d.personality) ?: d.personality,
            customInstructions = prefs.getString("customInstructions", "") ?: "",
            userName = prefs.getString("userName", "") ?: "",
            replyLanguage = prefs.getString("replyLanguage", d.replyLanguage) ?: d.replyLanguage,
            speechLocale = prefs.getString("speechLocale", d.speechLocale) ?: d.speechLocale,
            autoSpeak = prefs.getBoolean("autoSpeak", d.autoSpeak),
            memoryEnabled = prefs.getBoolean("memoryEnabled", d.memoryEnabled),
            speechRate = prefs.getFloat("speechRate", d.speechRate),
            speechPitch = prefs.getFloat("speechPitch", d.speechPitch)
        )
    }

    private fun save(s: Settings) {
        if (secure) {
            prefs.edit().putString("geminiKey", s.geminiKey).putString("openAiKey", s.openAiKey).apply()
        } else {
            memSecrets["geminiKey"] = s.geminiKey
            memSecrets["openAiKey"] = s.openAiKey
        }
        prefs.edit()
            .putString("provider", s.provider)
            .putString("geminiModel", s.geminiModel)
            .putString("openAiBaseUrl", s.openAiBaseUrl)
            .putString("openAiModel", s.openAiModel)
            .putString("personality", s.personality)
            .putString("customInstructions", s.customInstructions)
            .putString("userName", s.userName)
            .putString("replyLanguage", s.replyLanguage)
            .putString("speechLocale", s.speechLocale)
            .putBoolean("autoSpeak", s.autoSpeak)
            .putBoolean("memoryEnabled", s.memoryEnabled)
            .putFloat("speechRate", s.speechRate)
            .putFloat("speechPitch", s.speechPitch)
            .apply()
    }

    fun update(transform: (Settings) -> Settings) {
        val n = transform(mutable.value)
        save(n)
        mutable.value = n
    }
}
