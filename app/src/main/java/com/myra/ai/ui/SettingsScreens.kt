@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.myra.ai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myra.ai.MyraViewModel
import java.util.Locale

@Composable
fun SettingsScreen(
    vm: MyraViewModel,
    onBack: () -> Unit,
    onProvider: () -> Unit,
    onMemory: () -> Unit,
    onTasks: () -> Unit
) {
    val s by vm.settings.collectAsState()
    val status by vm.status.collectAsState()
    val vstate by vm.voice.state.collectAsState()
    var confirmChat by remember { mutableStateOf(false) }
    var confirmHistory by remember { mutableStateOf(false) }
    var confirmMemory by remember { mutableStateOf(false) }
    var name by remember(s.userName) { mutableStateOf(s.userName) }
    var custom by remember(s.customInstructions) { mutableStateOf(s.customInstructions) }

    FuturisticBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            MyraTopBar("Settings", onBack)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                SectionTitle("AI status")
                GlassCard(Modifier.fillMaxWidth(), onClick = onProvider) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${s.providerLabel()} · ${s.activeModel()}", color = Mx.Ink, fontSize = 15.sp)
                            Text("Tap to configure AI provider and API key", color = Mx.Dim, fontSize = 12.sp)
                        }
                        StatusPill(status, "Ready")
                    }
                }

                SectionTitle("Personality")
                Text("MYRA's style", color = Mx.Dim, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("friendly" to "Friendly", "professional" to "Professional", "playful" to "Playful", "calm" to "Calm").forEach { (k, l) ->
                        MyraChip(l, s.personality == k) { vm.updateSettings { it.copy(personality = k) } }
                    }
                }
                Spacer(Modifier.height(10.dp))
                MyraTextField(name, { name = it; vm.updateSettings { st -> st.copy(userName = it) } }, "Your name (optional)", Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                MyraTextField(
                    custom, { custom = it; vm.updateSettings { st -> st.copy(customInstructions = it) } },
                    "Custom instructions (e.g. “Be brief”)", Modifier.fillMaxWidth(), singleLine = false, minLines = 3
                )

                SectionTitle("Reply language")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("auto" to "Auto", "english" to "English", "roman_urdu" to "Roman Urdu", "urdu" to "اردو Urdu").forEach { (k, l) ->
                        MyraChip(l, s.replyLanguage == k) { vm.updateSettings { it.copy(replyLanguage = k) } }
                    }
                }

                SectionTitle("Voice")
                Text("Hearing & speaking language", color = Mx.Dim, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en-US" to "English (US)", "en-GB" to "English (UK)", "en-IN" to "English (India)", "ur-PK" to "Urdu", "hi-IN" to "Hindi").forEach { (k, l) ->
                        MyraChip(l, s.speechLocale == k) { vm.updateSettings { it.copy(speechLocale = k) } }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Speak replies to voice input", color = Mx.Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(
                        checked = s.autoSpeak, onCheckedChange = { v -> vm.updateSettings { it.copy(autoSpeak = v) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = Mx.Purple, checkedThumbColor = Mx.Ink)
                    )
                }
                Text("Speech speed: ${String.format(Locale.US, "%.1f", s.speechRate)}×", color = Mx.Dim, fontSize = 12.sp)
                Slider(
                    value = s.speechRate, onValueChange = { v -> vm.updateSettings { it.copy(speechRate = v) } }, valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(thumbColor = Mx.Cyan, activeTrackColor = Mx.Cyan)
                )
                Text("Voice pitch: ${String.format(Locale.US, "%.1f", s.speechPitch)}", color = Mx.Dim, fontSize = 12.sp)
                Slider(
                    value = s.speechPitch, onValueChange = { v -> vm.updateSettings { it.copy(speechPitch = v) } }, valueRange = 0.7f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = Mx.Purple, activeTrackColor = Mx.Purple)
                )
                OutlinedButton(onClick = { vm.testVoice() }) { Text("Test voice", color = Mx.Cyan) }
                Text(
                    if (vstate.ttsReady) "MYRA prefers a female voice when your phone's speech engine provides one; otherwise the default voice is used."
                    else "Text-to-speech engine is still starting or is not installed on this phone.",
                    color = Mx.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)
                )
                vstate.note?.let { Text(it, color = Mx.Warn, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }

                SectionTitle("Features")
                GlassCard(Modifier.fillMaxWidth(), onClick = onMemory) {
                    Text("Memory", color = Mx.Ink, fontSize = 15.sp)
                    Text(if (s.memoryEnabled) "On · tap to manage" else "Off · tap to manage", color = Mx.Dim, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                GlassCard(Modifier.fillMaxWidth(), onClick = onTasks) {
                    Text("Tasks & reminders", color = Mx.Ink, fontSize = 15.sp)
                    Text("Tap to open", color = Mx.Dim, fontSize = 12.sp)
                }

                SectionTitle("Data")
                OutlinedButton(onClick = { confirmChat = true }, modifier = Modifier.fillMaxWidth()) { Text("Clear current chat", color = Mx.Ink) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { confirmHistory = true }, modifier = Modifier.fillMaxWidth()) { Text("Delete all chat history", color = Mx.Ink) }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { confirmMemory = true }, modifier = Modifier.fillMaxWidth()) { Text("Delete memory", color = Mx.Ink) }

                SectionTitle("About")
                Text(
                    "MYRA AI 1.0.0 · Chats, tasks and memory are stored only on this phone. " +
                        "Messages you send are transmitted to the AI provider you configure so it can answer.",
                    color = Mx.Dim, fontSize = 12.sp
                )
                Spacer(Modifier.height(28.dp))
            }
        }
        if (confirmChat) {
            ConfirmDialog("Clear current chat?", "Messages of the open conversation will be deleted.", "Clear",
                { vm.clearCurrentChat(); confirmChat = false }, { confirmChat = false })
        }
        if (confirmHistory) {
            ConfirmDialog("Delete all chat history?", "All conversations will be removed from this phone.", "Delete",
                { vm.deleteAllConversations(); confirmHistory = false }, { confirmHistory = false })
        }
        if (confirmMemory) {
            ConfirmDialog("Delete memory?", "Everything MYRA remembers about you will be removed.", "Delete",
                { vm.deleteAllMemory(); confirmMemory = false }, { confirmMemory = false })
        }
    }
}

@Composable
fun ProviderScreen(vm: MyraViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsState()
    val busy by vm.providerBusy.collectAsState()
    val msg by vm.providerMessage.collectAsState()
    val models by vm.models.collectAsState()
    val ctx = LocalContext.current

    var provider by remember { mutableStateOf(s.provider) }
    var geminiKey by remember { mutableStateOf(s.geminiKey) }
    var openKey by remember { mutableStateOf(s.openAiKey) }
    var gModel by remember { mutableStateOf(s.geminiModel) }
    var oModel by remember { mutableStateOf(s.openAiModel) }
    var baseUrl by remember { mutableStateOf(s.openAiBaseUrl) }
    var show by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.clearProviderMessages() }

    fun candidate() = s.copy(
        provider = provider,
        geminiKey = geminiKey.trim(),
        openAiKey = openKey.trim(),
        geminiModel = gModel.trim(),
        openAiModel = oModel.trim(),
        openAiBaseUrl = baseUrl.trim()
    )

    FuturisticBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            MyraTopBar("AI provider", onBack)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MyraChip("Google Gemini", provider == "gemini") { provider = "gemini"; saved = false }
                    MyraChip("OpenAI-compatible", provider == "openai") { provider = "openai"; saved = false }
                }
                Spacer(Modifier.height(14.dp))

                if (provider == "gemini") {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("About the Gemini free tier", color = Mx.Cyan, fontSize = 13.sp)
                        Text(
                            "Google offers a free tier for the Gemini API through Google AI Studio, where your region and account are eligible. " +
                                "It has rate limits (requests per minute and per day) and a daily quota that Google can change at any time. " +
                                "On the free tier your prompts may be used by Google to improve its products. Availability depends on your country. " +
                                "If you hit the limit MYRA will tell you; just wait or try another model.",
                            color = Mx.Dim, fontSize = 12.sp
                        )
                        OutlinedButton(onClick = { openUrl(ctx, "https://aistudio.google.com/apikey") }) { Text("Get a Gemini API key", color = Mx.Cyan) }
                    }
                    Spacer(Modifier.height(12.dp))
                    MyraTextField(
                        geminiKey, { geminiKey = it; saved = false }, "Gemini API key", Modifier.fillMaxWidth(),
                        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardType = KeyboardType.Password,
                        trailing = {
                            IconButton(onClick = { show = !show }) {
                                Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Show or hide key", tint = Mx.Dim)
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    MyraTextField(gModel, { gModel = it; saved = false }, "Model name", Modifier.fillMaxWidth())
                } else {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text("OpenAI-format providers", color = Mx.Cyan, fontSize = 13.sp)
                        Text(
                            "Works with any service that offers the OpenAI “chat/completions” format, for example OpenAI, OpenRouter, Groq or a self-hosted server. " +
                                "Some of these have free models or free tiers, but plans, models and limits change, and OpenAI itself is paid. " +
                                "MYRA never requires a paid plan; choose a provider whose terms you are happy with.",
                            color = Mx.Dim, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Quick base URL presets", color = Mx.Dim, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MyraChip("OpenAI", baseUrl.contains("api.openai.com")) { baseUrl = "https://api.openai.com/v1"; saved = false }
                        MyraChip("OpenRouter", baseUrl.contains("openrouter.ai")) { baseUrl = "https://openrouter.ai/api/v1"; saved = false }
                        MyraChip("Groq", baseUrl.contains("groq.com")) { baseUrl = "https://api.groq.com/openai/v1"; saved = false }
                    }
                    Spacer(Modifier.height(10.dp))
                    MyraTextField(baseUrl, { baseUrl = it; saved = false }, "Base URL", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Uri)
                    Spacer(Modifier.height(8.dp))
                    MyraTextField(
                        openKey, { openKey = it; saved = false }, "API key", Modifier.fillMaxWidth(),
                        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardType = KeyboardType.Password,
                        trailing = {
                            IconButton(onClick = { show = !show }) {
                                Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Show or hide key", tint = Mx.Dim)
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    MyraTextField(oModel, { oModel = it; saved = false }, "Model name", Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            vm.updateSettings { candidate() }
                            saved = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Mx.Purple, contentColor = Mx.Ink)
                    ) { Text("Save") }
                    OutlinedButton(onClick = { vm.testConnection(candidate()) }, enabled = !busy) { Text("Test connection", color = Mx.Cyan) }
                    OutlinedButton(onClick = { vm.fetchModels(candidate()) }, enabled = !busy) { Text("Fetch models", color = Mx.Cyan) }
                }
                if (saved) Text("Saved. Your key is stored encrypted on this phone only.", color = Mx.Good, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                if (busy) Text("Working…", color = Mx.Cyan, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                msg?.let { Text(it, color = Mx.Ink, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }

                if (models.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Available models (tap to select)", color = Mx.Dim, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        models.take(60).forEach { m ->
                            val current = if (provider == "gemini") gModel else oModel
                            MyraChip(m, current == m) {
                                if (provider == "gemini") gModel = m else oModel = m
                                saved = false
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Your API key is never part of the app's source code or GitHub. It is typed here and stored with AndroidX Security encryption. " +
                        "Messages you send are sent to the provider you choose.",
                    color = Mx.Dim, fontSize = 11.sp
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}
