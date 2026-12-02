package com.myra.ai.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.min

data class VoiceState(
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val partial: String = "",
    val level: Float = 0f,
    val error: String? = null,
    val errorIsPermission: Boolean = false,
    val ttsReady: Boolean = false,
    val note: String? = null
)

/** Wraps Android's built-in SpeechRecognizer (speech-to-text) and TextToSpeech. Must be used from the main thread. */
class VoiceManager(private val ctx: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val mutable = MutableStateFlow(VoiceState())
    val state: StateFlow<VoiceState> = mutable

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsInit = false
    private var pendingOnDone: (() -> Unit)? = null
    private var lastUtteranceId: String? = null
    private var counter = 0

    init {
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ttsInit = status == TextToSpeech.SUCCESS
            mutable.update { it.copy(ttsReady = ttsInit) }
            if (ttsInit) attachProgressListener()
        }
    }

    // ---------------------------------------------------------------- speech to text

    fun startListening(locale: String, onText: (String) -> Unit, onNoSpeech: () -> Unit, onFailure: () -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            setError("Speech recognition isn't available on this phone. Install or enable the Google app / speech services, then try again.", false)
            onFailure()
            return
        }
        if (ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            setError("Microphone permission is needed to hear you. Please allow it.", true)
            onFailure()
            return
        }
        stopSpeaking()
        destroyRecognizer()
        mutable.update { it.copy(listening = true, partial = "", error = null, errorIsPermission = false, level = 0f) }

        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                mutable.update { it.copy(level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)) }
            }

            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                mutable.update { it.copy(level = 0f) }
            }

            override fun onError(error: Int) {
                if (recognizer !== r) return
                finishListening()
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> onNoSpeech()
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        setError("Microphone permission is needed to hear you. Please allow it.", true)
                        onFailure()
                    }
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        setError("Speech recognition needs an internet connection for this language. Check your connection.", false)
                        onFailure()
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        setError("The speech service is busy. Wait a moment and try again.", false)
                        onFailure()
                    }
                    SpeechRecognizer.ERROR_AUDIO -> {
                        setError("There was a problem with the microphone audio.", false)
                        onFailure()
                    }
                    else -> {
                        setError("Speech recognition failed (code $error). Try again.", false)
                        onFailure()
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (recognizer !== r) return
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                finishListening()
                if (text.isBlank()) onNoSpeech() else onText(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t != null) mutable.update { it.copy(partial = t) }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
        }
        try {
            r.startListening(intent)
        } catch (e: Exception) {
            finishListening()
            setError("Couldn't start speech recognition: ${e.message}", false)
            onFailure()
        }
    }

    fun stopListening() {
        destroyRecognizer()
        mutable.update { it.copy(listening = false, level = 0f, partial = "") }
    }

    private fun finishListening() {
        destroyRecognizer()
        mutable.update { it.copy(listening = false, level = 0f) }
    }

    private fun destroyRecognizer() {
        val r = recognizer
        recognizer = null
        if (r != null) {
            try {
                r.cancel()
                r.destroy()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    // ---------------------------------------------------------------- text to speech

    private fun attachProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mutable.update { it.copy(speaking = true) }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId != null && utteranceId == lastUtteranceId) finishSpeaking()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId != null && utteranceId == lastUtteranceId) finishSpeaking()
            }
        })
    }

    private fun finishSpeaking() {
        val cb = pendingOnDone
        pendingOnDone = null
        lastUtteranceId = null
        mutable.update { it.copy(speaking = false) }
        if (cb != null) main.post { cb() }
    }

    fun speak(text: String, locale: String, rate: Float, pitch: Float, onDone: () -> Unit = {}) {
        val t = tts
        if (t == null || !ttsInit) {
            setError("Text-to-speech isn't ready on this phone (install a speech engine in Android Settings).", false)
            main.post { onDone() }
            return
        }
        val clean = cleanForSpeech(text)
        if (clean.isBlank()) {
            main.post { onDone() }
            return
        }
        stopSpeaking()
        applyLocale(t, locale)
        t.setSpeechRate(rate)
        t.setPitch(pitch)
        val chunks = split(clean)
        val base = "myra_${++counter}"
        pendingOnDone = onDone
        lastUtteranceId = "${base}_${chunks.size - 1}"
        chunks.forEachIndexed { i, c ->
            t.speak(c, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "${base}_$i")
        }
    }

    fun stopSpeaking() {
        pendingOnDone = null
        lastUtteranceId = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            // ignore
        }
        mutable.update { it.copy(speaking = false) }
    }

    private fun applyLocale(t: TextToSpeech, tag: String) {
        val res = t.setLanguage(Locale.forLanguageTag(tag))
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            t.setLanguage(Locale.US)
            mutable.update { it.copy(note = "No $tag voice is installed, so MYRA is speaking with an English voice. You can install more voices in Android Settings → Text-to-speech.") }
        } else {
            val female = pickFemaleVoice(t)
            mutable.update {
                it.copy(
                    note = if (female) null
                    else "This phone doesn't label a female voice for this language, so the default voice is used. You can change voices in Android Settings → Text-to-speech."
                )
            }
        }
    }

    private fun pickFemaleVoice(t: TextToSpeech): Boolean {
        return try {
            val lang = t.voice?.locale?.language ?: return false
            val voices = t.voices ?: return false
            val v = voices.firstOrNull {
                it.locale.language == lang && !it.isNetworkConnectionRequired &&
                    (it.name.contains("female", ignoreCase = true) || it.features.any { f -> f.contains("female", ignoreCase = true) })
            } ?: voices.firstOrNull {
                it.locale.language == lang &&
                    (it.name.contains("female", ignoreCase = true) || it.features.any { f -> f.contains("female", ignoreCase = true) })
            }
            if (v != null) {
                t.voice = v
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun cleanForSpeech(s: String): String =
        s.replace(Regex("https?://\\S+"), " link ")
            .replace(Regex("[*_#`>~|]"), "")
            .replace(Regex("[\\p{So}]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun split(s: String): List<String> {
        val max = min(3000, TextToSpeech.getMaxSpeechInputLength() - 100)
        if (s.length <= max) return listOf(s)
        val out = ArrayList<String>()
        var rest = s
        while (rest.length > max) {
            var cut = rest.lastIndexOf(". ", max)
            if (cut <= 0) cut = rest.lastIndexOf(' ', max)
            if (cut <= 0) cut = max
            out.add(rest.substring(0, cut + 1).trim())
            rest = rest.substring(cut + 1).trim()
        }
        if (rest.isNotEmpty()) out.add(rest)
        return out
    }

    // ---------------------------------------------------------------- misc

    fun setError(message: String, isPermission: Boolean) {
        mutable.update { it.copy(error = message, errorIsPermission = isPermission) }
    }

    fun clearError() {
        mutable.update { it.copy(error = null, errorIsPermission = false) }
    }

    fun shutdown() {
        destroyRecognizer()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            // ignore
        }
        tts = null
    }
}
