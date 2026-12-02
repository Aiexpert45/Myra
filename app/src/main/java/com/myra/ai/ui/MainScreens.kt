package com.myra.ai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myra.ai.AiStatus
import com.myra.ai.MyraViewModel
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun orbStateOf(listening: Boolean, speaking: Boolean, thinking: Boolean): OrbState = when {
    listening -> OrbState.LISTENING
    speaking -> OrbState.SPEAKING
    thinking -> OrbState.THINKING
    else -> OrbState.IDLE
}

// ------------------------------------------------------------------ Splash

@Composable
fun SplashScreen(onDone: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        shown = true
        delay(2000)
        onDone()
    }
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        if (shown) 1f else 0f,
        androidx.compose.animation.core.tween(900),
        label = "splashAlpha"
    )
    FuturisticBackground {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AiOrb(OrbState.IDLE, 0f, Modifier.size(240.dp))
            Spacer(Modifier.height(24.dp))
            Text(
                "MYRA AI",
                color = Mx.Ink.copy(alpha = alpha),
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("Your intelligent companion", color = Mx.Cyan.copy(alpha = alpha), fontSize = 14.sp, letterSpacing = 2.sp)
        }
    }
}

// ------------------------------------------------------------------ Home

@Composable
fun HomeScreen(
    vm: MyraViewModel,
    onChat: () -> Unit,
    onVoice: () -> Unit,
    onHistory: () -> Unit,
    onTasks: () -> Unit,
    onMemory: () -> Unit,
    onSettings: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val status by vm.status.collectAsState()
    val thinking by vm.thinking.collectAsState()
    val vstate by vm.voice.state.collectAsState()
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Hello"
        }
    }
    FuturisticBackground {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "MYRA AI", color = Mx.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp, modifier = Modifier.weight(1f)
                )
                StatusPill(status, "${settings.providerLabel()} · ${settings.activeModel().take(18)}")
            }
            Spacer(Modifier.weight(1f))
            AiOrb(orbStateOf(vstate.listening, vstate.speaking, thinking), vstate.level, Modifier.size(250.dp))
            Spacer(Modifier.height(16.dp))
            val name = settings.userName.trim()
            Text(
                if (name.isEmpty()) greeting else "$greeting, $name",
                color = Mx.Ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            )
            Text("How can I help you today?", color = Mx.Dim, fontSize = 15.sp, textAlign = TextAlign.Center)
            if (status == AiStatus.NOT_CONFIGURED) {
                Spacer(Modifier.height(12.dp))
                GlassCard(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("Finish setup", color = Mx.Warn, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Add a free AI key in Settings → AI provider so MYRA can chat. Date, time, tasks and websites already work without it.",
                        color = Mx.Dim, fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeTile("Chat", Icons.Filled.Chat, Modifier.weight(1f), onChat)
                HomeTile("History", Icons.Filled.History, Modifier.weight(1f), onHistory)
                HomeTile("Tasks", Icons.Filled.CheckCircle, Modifier.weight(1f), onTasks)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeTile("Voice", Icons.Filled.Mic, Modifier.weight(1f), onVoice)
                HomeTile("Memory", Icons.Filled.Psychology, Modifier.weight(1f), onMemory)
                HomeTile("Settings", Icons.Filled.Settings, Modifier.weight(1f), onSettings)
            }
            Spacer(Modifier.height(8.dp))
            MicFab(active = false, onClick = onVoice)
        }
    }
}

@Composable
private fun HomeTile(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    GlassCard(modifier = modifier, onClick = onClick, corner = 18.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = Mx.Cyan, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, color = Mx.Ink, fontSize = 13.sp)
        }
    }
}

// ------------------------------------------------------------------ Chat

@Composable
fun ChatScreen(vm: MyraViewModel, onBack: () -> Unit, onOpenProvider: () -> Unit) {
    val messages by vm.messages.collectAsState()
    val thinking by vm.thinking.collectAsState()
    val error by vm.lastError.collectAsState()
    val status by vm.status.collectAsState()
    val settings by vm.settings.collectAsState()
    val vstate by vm.voice.state.collectAsState()
    val ctx = LocalContext.current
    var input by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, thinking) {
        val n = messages.size + if (thinking) 1 else 0
        if (n > 0) listState.animateScrollToItem(n - 1)
    }
    val mic = rememberMicLauncher(vm) { vm.micTapInChat() }
    val micClick: () -> Unit = { if (vstate.listening) vm.micTapInChat() else mic() }

    fun submit() {
        val t = input.trim()
        if (t.isNotEmpty()) {
            vm.send(t)
            input = ""
        }
    }

    FuturisticBackground {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
        ) {
            MyraTopBar("MYRA", onBack) {
                StatusPill(status, settings.providerLabel())
                if (vstate.speaking) {
                    IconButton(onClick = { vm.stopSpeaking() }) { Icon(Icons.Filled.Stop, "Stop speaking", tint = Mx.Cyan) }
                }
                IconButton(onClick = { vm.newChat() }) { Icon(Icons.Filled.Add, "New chat", tint = Mx.Ink) }
                IconButton(onClick = { confirmClear = true }) { Icon(Icons.Filled.Delete, "Clear chat", tint = Mx.Ink) }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (messages.isEmpty() && !thinking) {
                    item {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(24.dp))
                            AiOrb(OrbState.IDLE, 0f, Modifier.size(140.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Hi, I'm MYRA. Ask me anything.", color = Mx.Ink, fontSize = 17.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("Try one of these:", color = Mx.Dim, fontSize = 13.sp)
                            Spacer(Modifier.height(10.dp))
                            listOf("What time is it?", "Open YouTube", "Add task buy milk", "Remind me to drink water in 10 minutes", "Tell me a short story in Roman Urdu").forEach {
                                Box(Modifier.padding(vertical = 3.dp)) { MyraChip(it, false) { vm.send(it) } }
                            }
                        }
                    }
                }
                items(messages, key = { it.id }) { m -> MessageBubble(m) { text -> vm.speak(text) } }
                if (thinking) item { TypingBubble() }
            }

            if (error != null) {
                ErrorBanner(error ?: "", "AI settings", onOpenProvider) { vm.dismissError() }
            }
            val verr = vstate.error
            if (verr != null) {
                ErrorBanner(verr, if (vstate.errorIsPermission) "Open settings" else null, { openAppSettings(ctx) }) { vm.voice.clearError() }
            }
            if (vstate.listening) {
                GlassCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), corner = 16.dp) {
                    VoiceBars(true, vstate.level, Mx.Cyan)
                    Text(
                        if (vstate.partial.isBlank()) "Listening…" else vstate.partial,
                        color = Mx.Ink, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MyraTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = "Message MYRA",
                    modifier = Modifier.weight(1f),
                    singleLine = false
                )
                IconButton(onClick = micClick) {
                    Icon(
                        if (vstate.listening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Speak",
                        tint = if (vstate.listening) Mx.Bad else Mx.Cyan
                    )
                }
                IconButton(onClick = { submit() }, enabled = input.isNotBlank() && !thinking) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (input.isNotBlank() && !thinking) Mx.Purple else Mx.Dim
                    )
                }
            }
        }
        if (confirmClear) {
            ConfirmDialog(
                "Clear this chat?",
                "All messages in the current conversation will be deleted from this phone.",
                "Clear",
                onConfirm = {
                    vm.clearCurrentChat()
                    confirmClear = false
                },
                onDismiss = { confirmClear = false }
            )
        }
    }
}

// ------------------------------------------------------------------ Voice

private val speechLocales = listOf(
    "en-US" to "English (US)",
    "en-GB" to "English (UK)",
    "en-IN" to "English (India)",
    "ur-PK" to "Urdu · اردو",
    "hi-IN" to "Hindi · हिन्दी"
)

@Composable
fun VoiceScreen(vm: MyraViewModel, onBack: () -> Unit, onOpenProvider: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val vstate by vm.voice.state.collectAsState()
    val thinking by vm.thinking.collectAsState()
    val voiceMode by vm.voiceMode.collectAsState()
    val messages by vm.messages.collectAsState()
    val error by vm.lastError.collectAsState()
    val status by vm.status.collectAsState()
    val ctx = LocalContext.current

    DisposableEffect(Unit) { onDispose { vm.stopVoiceMode() } }

    val mic = rememberMicLauncher(vm) { vm.startVoiceMode() }
    val orb = orbStateOf(vstate.listening, vstate.speaking, thinking)
    val label = when (orb) {
        OrbState.LISTENING -> "Listening…"
        OrbState.THINKING -> "Thinking…"
        OrbState.SPEAKING -> "Speaking…"
        OrbState.IDLE -> if (voiceMode) "Getting ready…" else "Tap the mic to talk"
    }
    val lastUser = messages.lastOrNull { it.role == "user" }?.content
    val lastReply = messages.lastOrNull { it.role == "assistant" }?.content

    FuturisticBackground {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MyraTopBar("Voice assistant", onBack) { StatusPill(status, settings.providerLabel()) }
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(speechLocales) { (tag, name) ->
                    MyraChip(name, settings.speechLocale == tag) { vm.updateSettings { it.copy(speechLocale = tag) } }
                }
            }
            Text(
                "Language is used for hearing you and for MYRA's voice. For Roman Urdu, try English (India).",
                color = Mx.Dim, fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
            )
            Spacer(Modifier.weight(1f))
            AiOrb(orb, vstate.level, Modifier.size(260.dp))
            Spacer(Modifier.height(8.dp))
            Text(label, color = Mx.Ink, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            VoiceBars(
                active = orb == OrbState.LISTENING || orb == OrbState.SPEAKING,
                level = if (orb == OrbState.SPEAKING) 0.6f else vstate.level,
                color = if (orb == OrbState.SPEAKING) Mx.Purple else Mx.Cyan,
                modifier = Modifier
                    .padding(horizontal = 40.dp, vertical = 8.dp)
                    .height(44.dp)
                    .fillMaxWidth()
            )
            if (vstate.listening && vstate.partial.isNotBlank()) {
                Text(vstate.partial, color = Mx.Ink, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
            } else if (lastUser != null || lastReply != null) {
                GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    if (lastUser != null) Text("You: $lastUser", color = Mx.Dim, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (lastReply != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(lastReply, color = Mx.Ink, fontSize = 14.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            val verr = vstate.error
            if (verr != null) {
                ErrorBanner(verr, if (vstate.errorIsPermission) "Open settings" else null, { openAppSettings(ctx) }) { vm.voice.clearError() }
            }
            if (error != null) {
                ErrorBanner(error ?: "", "AI settings", onOpenProvider) { vm.dismissError() }
            }
            vstate.note?.let {
                Text(it, color = Mx.Dim, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (vstate.speaking) {
                    IconButton(onClick = { vm.stopSpeaking() }, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Filled.Stop, "Stop speaking", tint = Mx.Bad, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                MicFab(active = voiceMode || vstate.listening, onClick = { if (voiceMode || vstate.listening) vm.stopVoiceMode() else mic() })
                if (vstate.speaking) Spacer(Modifier.width(64.dp))
            }
            Text(
                if (voiceMode) "Voice conversation is on · tap to stop" else "Voice conversation: MYRA listens, answers, then listens again",
                color = Mx.Dim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}
