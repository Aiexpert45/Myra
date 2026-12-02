package com.myra.ai

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myra.ai.ai.AiClient
import com.myra.ai.ai.AiException
import com.myra.ai.ai.ChatTurn
import com.myra.ai.ai.IntentRouter
import com.myra.ai.ai.LocalIntent
import com.myra.ai.ai.Persona
import com.myra.ai.data.Conversation
import com.myra.ai.data.MemoryItem
import com.myra.ai.data.Message
import com.myra.ai.data.Settings
import com.myra.ai.data.TaskItem
import com.myra.ai.voice.VoiceManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AiStatus { NOT_CONFIGURED, READY, THINKING, ERROR }

@OptIn(ExperimentalCoroutinesApi::class)
class MyraViewModel(app: Application) : AndroidViewModel(app) {
    private val appc = app as MyraApp
    private val db = appc.db
    private val store = appc.settingsStore

    val settings: StateFlow<Settings> = store.state
    val voice = VoiceManager(app)

    val thinking = MutableStateFlow(false)
    val lastError = MutableStateFlow<String?>(null)
    val voiceMode = MutableStateFlow(false)
    val currentConversationId = MutableStateFlow<Long?>(null)

    val providerBusy = MutableStateFlow(false)
    val providerMessage = MutableStateFlow<String?>(null)
    val models = MutableStateFlow<List<String>>(emptyList())

    val messages: StateFlow<List<Message>> = currentConversationId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList<Message>()) else db.messageDao().observe(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val conversations: StateFlow<List<Conversation>> = db.conversationDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val memories: StateFlow<List<MemoryItem>> = db.memoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tasks: StateFlow<List<TaskItem>> = db.taskDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val status: StateFlow<AiStatus> = combine(settings, thinking, lastError) { s, th, err ->
        when {
            th -> AiStatus.THINKING
            s.activeKey().isBlank() -> AiStatus.NOT_CONFIGURED
            err != null -> AiStatus.ERROR
            else -> AiStatus.READY
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AiStatus.NOT_CONFIGURED)

    private var silentRetries = 0

    init {
        viewModelScope.launch { currentConversationId.value = db.conversationDao().latestId() }
    }

    // ------------------------------------------------------------ settings

    fun updateSettings(transform: (Settings) -> Settings) = store.update(transform)

    // ------------------------------------------------------------ conversations

    fun newChat() {
        stopVoiceMode()
        currentConversationId.value = null
        lastError.value = null
    }

    fun openConversation(id: Long) {
        currentConversationId.value = id
        lastError.value = null
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            db.conversationDao().delete(id)
            if (currentConversationId.value == id) currentConversationId.value = null
        }
    }

    fun deleteAllConversations() {
        viewModelScope.launch {
            db.conversationDao().deleteAll()
            currentConversationId.value = null
        }
    }

    fun clearCurrentChat() {
        val id = currentConversationId.value ?: return
        viewModelScope.launch { db.messageDao().clear(id) }
    }

    fun dismissError() {
        lastError.value = null
    }

    // ------------------------------------------------------------ chatting

    fun send(text: String, fromVoice: Boolean = false) {
        val t = text.trim()
        if (t.isEmpty() || thinking.value) return
        viewModelScope.launch {
            lastError.value = null
            val cid = ensureConversation(t)
            db.messageDao().insert(Message(conversationId = cid, role = "user", content = t, createdAt = System.currentTimeMillis()))
            db.conversationDao().touch(cid, System.currentTimeMillis())

            val local = handleLocal(t)
            if (local != null) {
                reply(cid, local, fromVoice)
                return@launch
            }

            val s = settings.value
            if (s.activeKey().isBlank()) {
                val msg = "I need an API key before I can think. Open Settings → AI provider and add a free Gemini key."
                lastError.value = msg
                if (fromVoice || voiceMode.value) {
                    voiceMode.value = false
                    say(msg)
                }
                return@launch
            }

            thinking.value = true
            try {
                val history = db.messageDao().recent(cid, 20).reversed()
                val turns = history
                    .map { ChatTurn(if (it.role == "user") "user" else "assistant", it.content) }
                    .dropWhile { it.role != "user" }
                val mems = if (s.memoryEnabled) db.memoryDao().getAll().map { it.text } else emptyList()
                val answer = AiClient.chat(s, Persona.systemPrompt(s, mems), turns)
                reply(cid, answer, fromVoice)
            } catch (e: AiException) {
                lastError.value = e.message
                if (fromVoice || voiceMode.value) {
                    voiceMode.value = false
                    say("Sorry, I couldn't reach my AI brain. " + (e.message ?: ""))
                }
            } catch (e: Exception) {
                lastError.value = "Something went wrong: ${e.message}"
                voiceMode.value = false
            } finally {
                thinking.value = false
            }
        }
    }

    private suspend fun ensureConversation(firstText: String): Long {
        val existing = currentConversationId.value
        if (existing != null) return existing
        val now = System.currentTimeMillis()
        val title = firstText.replace('\n', ' ').take(40)
        val id = db.conversationDao().insert(Conversation(title = title, createdAt = now, updatedAt = now))
        currentConversationId.value = id
        return id
    }

    private suspend fun reply(cid: Long, text: String, fromVoice: Boolean) {
        db.messageDao().insert(Message(conversationId = cid, role = "assistant", content = text, createdAt = System.currentTimeMillis()))
        db.conversationDao().touch(cid, System.currentTimeMillis())
        val s = settings.value
        if (voiceMode.value) {
            say(text) { if (voiceMode.value) listen() }
        } else if (fromVoice && s.autoSpeak) {
            say(text)
        }
    }

    private fun say(text: String, onDone: () -> Unit = {}) {
        val s = settings.value
        voice.speak(text, s.speechLocale, s.speechRate, s.speechPitch, onDone)
    }

    // ------------------------------------------------------------ local commands

    private suspend fun handleLocal(text: String): String? {
        val ctx = getApplication<Application>()
        return when (val i = IntentRouter.parse(text)) {
            null -> null
            LocalIntent.DateTimeQuery -> {
                val f = SimpleDateFormat("EEEE, d MMMM yyyy 'at' h:mm a", Locale.getDefault())
                "It's ${f.format(Date())}."
            }
            is LocalIntent.OpenSite -> {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(i.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(intent)
                    "Opening ${i.label}."
                } catch (e: ActivityNotFoundException) {
                    "I couldn't find a browser app on this phone to open ${i.label}."
                } catch (e: Exception) {
                    "I couldn't open ${i.label}: ${e.message}"
                }
            }
            is LocalIntent.AddTask -> {
                addTaskInternal(i.title, null)
                "Done. I added the task “${i.title}”. You can see it in Tasks."
            }
            is LocalIntent.Remind -> {
                val due = System.currentTimeMillis() + i.minutes * 60_000L
                addTaskInternal(i.title, due)
                val f = SimpleDateFormat("h:mm a", Locale.getDefault())
                "Okay, I'll remind you to ${i.title} at ${f.format(Date(due))}. (Allow notifications for MYRA so the reminder can appear.)"
            }
            is LocalIntent.Remember -> {
                if (settings.value.memoryEnabled) {
                    db.memoryDao().insert(MemoryItem(text = i.text, createdAt = System.currentTimeMillis()))
                    "Got it, I'll remember that: “${i.text}”."
                } else {
                    "Memory is turned off. If you'd like me to remember things, turn it on in the Memory screen first."
                }
            }
        }
    }

    // ------------------------------------------------------------ tasks

    fun addTask(title: String, dueAt: Long?) {
        val t = title.trim()
        if (t.isEmpty()) return
        viewModelScope.launch { addTaskInternal(t, dueAt) }
    }

    private suspend fun addTaskInternal(title: String, dueAt: Long?): Long {
        val id = db.taskDao().insert(TaskItem(title = title, dueAt = dueAt, createdAt = System.currentTimeMillis()))
        if (dueAt != null) Reminders.schedule(getApplication(), id, title, dueAt)
        return id
    }

    fun toggleTask(t: TaskItem) {
        viewModelScope.launch {
            db.taskDao().setDone(t.id, !t.done)
            if (!t.done) Reminders.cancel(getApplication(), t.id)
        }
    }

    fun deleteTask(t: TaskItem) {
        viewModelScope.launch {
            Reminders.cancel(getApplication(), t.id)
            db.taskDao().delete(t.id)
        }
    }

    // ------------------------------------------------------------ memory

    fun addMemory(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        viewModelScope.launch { db.memoryDao().insert(MemoryItem(text = t, createdAt = System.currentTimeMillis())) }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { db.memoryDao().delete(id) }
    }

    fun deleteAllMemory() {
        viewModelScope.launch { db.memoryDao().deleteAll() }
    }

    // ------------------------------------------------------------ voice

    fun listen() {
        val s = settings.value
        voice.startListening(
            s.speechLocale,
            onText = { text ->
                silentRetries = 0
                send(text, true)
            },
            onNoSpeech = {
                if (voiceMode.value && silentRetries < 2) {
                    silentRetries++
                    listen()
                } else {
                    voiceMode.value = false
                    voice.setError("I didn't catch that. Tap the microphone and try again.", false)
                }
            },
            onFailure = { voiceMode.value = false }
        )
    }

    fun micTapInChat() {
        if (voice.state.value.listening) voice.stopListening() else listen()
    }

    fun startVoiceMode() {
        silentRetries = 0
        voiceMode.value = true
        listen()
    }

    fun stopVoiceMode() {
        voiceMode.value = false
        voice.stopListening()
        voice.stopSpeaking()
    }

    fun toggleVoiceMode() {
        if (voiceMode.value) stopVoiceMode() else startVoiceMode()
    }

    fun onMicDenied() {
        voice.setError("Microphone permission was denied. MYRA can't hear you until you allow it in Android Settings → Apps → MYRA AI → Permissions.", true)
    }

    fun speak(text: String) = say(text)

    fun stopSpeaking() {
        voice.stopSpeaking()
    }

    fun testVoice() {
        say("Hello, I'm MYRA. This is how my voice sounds.")
    }

    // ------------------------------------------------------------ provider setup

    fun clearProviderMessages() {
        providerMessage.value = null
    }

    fun testConnection(candidate: Settings) {
        viewModelScope.launch {
            providerBusy.value = true
            providerMessage.value = null
            try {
                AiClient.chat(candidate, "Reply with one short friendly sentence.", listOf(ChatTurn("user", "Say hello in one short sentence.")))
                providerMessage.value = "✅ Connection works. MYRA's AI brain is ready."
            } catch (e: AiException) {
                providerMessage.value = "❌ ${e.message}"
            } catch (e: Exception) {
                providerMessage.value = "❌ ${e.message}"
            } finally {
                providerBusy.value = false
            }
        }
    }

    fun fetchModels(candidate: Settings) {
        viewModelScope.launch {
            providerBusy.value = true
            providerMessage.value = null
            try {
                val list = AiClient.listModels(candidate)
                models.value = list
                providerMessage.value = if (list.isEmpty()) "No models were returned for this key." else "Found ${list.size} models. Tap one to use it."
            } catch (e: AiException) {
                providerMessage.value = "❌ ${e.message}"
            } catch (e: Exception) {
                providerMessage.value = "❌ ${e.message}"
            } finally {
                providerBusy.value = false
            }
        }
    }

    override fun onCleared() {
        voice.shutdown()
        super.onCleared()
    }
}
