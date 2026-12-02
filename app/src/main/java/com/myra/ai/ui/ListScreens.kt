package com.myra.ai.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.myra.ai.MyraViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ------------------------------------------------------------------ History

@Composable
fun HistoryScreen(vm: MyraViewModel, onBack: () -> Unit, onOpenChat: () -> Unit) {
    val convs by vm.conversations.collectAsState()
    val current by vm.currentConversationId.collectAsState()
    var confirmAll by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()) }

    FuturisticBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            MyraTopBar("Conversation history", onBack) {
                IconButton(onClick = {
                    vm.newChat()
                    onOpenChat()
                }) { Icon(Icons.Filled.Add, "New chat", tint = Mx.Ink) }
                if (convs.isNotEmpty()) {
                    IconButton(onClick = { confirmAll = true }) { Icon(Icons.Filled.Delete, "Delete all", tint = Mx.Ink) }
                }
            }
            if (convs.isEmpty()) {
                Text(
                    "No conversations yet. Start chatting with MYRA and they will appear here.",
                    color = Mx.Dim, modifier = Modifier.padding(24.dp)
                )
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(convs, key = { it.id }) { c ->
                    GlassCard(Modifier.fillMaxWidth(), onClick = {
                        vm.openConversation(c.id)
                        onOpenChat()
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    c.title.ifBlank { "Conversation" }, color = Mx.Ink, fontSize = 16.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    fmt.format(Date(c.updatedAt)) + if (c.id == current) "  ·  current" else "",
                                    color = Mx.Dim, fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { vm.deleteConversation(c.id) }) {
                                Icon(Icons.Filled.Delete, "Delete conversation", tint = Mx.Dim)
                            }
                        }
                    }
                }
            }
        }
        if (confirmAll) {
            ConfirmDialog(
                "Delete all conversations?", "Every saved conversation and message will be removed from this phone.", "Delete all",
                onConfirm = {
                    vm.deleteAllConversations()
                    confirmAll = false
                },
                onDismiss = { confirmAll = false }
            )
        }
    }
}

// ------------------------------------------------------------------ Tasks

private val reminderOptions = listOf("No reminder", "In 10 min", "In 1 hour", "Tomorrow 9 AM")

private fun dueFor(option: Int): Long? {
    val now = System.currentTimeMillis()
    return when (option) {
        1 -> now + 10 * 60_000L
        2 -> now + 60 * 60_000L
        3 -> {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, 1)
            c.set(Calendar.HOUR_OF_DAY, 9)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.timeInMillis
        }
        else -> null
    }
}

@Composable
fun TasksScreen(vm: MyraViewModel, onBack: () -> Unit) {
    val tasks by vm.tasks.collectAsState()
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var option by remember { mutableIntStateOf(0) }
    val fmt = remember { SimpleDateFormat("EEE d MMM, h:mm a", Locale.getDefault()) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun add() {
        if (title.isBlank()) return
        val due = dueFor(option)
        if (due != null && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.addTask(title, due)
        title = ""
        option = 0
    }

    FuturisticBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            MyraTopBar("Tasks & reminders", onBack)
            Column(Modifier.padding(horizontal = 16.dp)) {
                MyraTextField(title, { title = it }, "New task", Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reminderOptions.size) { i -> MyraChip(reminderOptions[i], option == i) { option = i } }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { add() }, enabled = title.isNotBlank()) {
                    Icon(Icons.Filled.Add, null, tint = Mx.Cyan)
                    Spacer(Modifier.width(6.dp))
                    Text("Add task", color = Mx.Cyan)
                }
                Text(
                    "Reminders appear as notifications. They may not fire after the phone restarts.",
                    color = Mx.Dim, fontSize = 11.sp
                )
            }
            if (tasks.isEmpty()) {
                Text("No tasks yet.", color = Mx.Dim, modifier = Modifier.padding(24.dp))
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tasks, key = { it.id }) { t ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = t.done, onCheckedChange = { vm.toggleTask(t) },
                                colors = CheckboxDefaults.colors(checkedColor = Mx.Cyan, uncheckedColor = Mx.Dim, checkmarkColor = Mx.Black)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    t.title, color = if (t.done) Mx.Dim else Mx.Ink, fontSize = 15.sp,
                                    textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None
                                )
                                val due = t.dueAt
                                if (due != null) {
                                    val overdue = !t.done && due < System.currentTimeMillis()
                                    Text(
                                        (if (overdue) "Due " else "Reminder ") + fmt.format(Date(due)),
                                        color = if (overdue) Mx.Warn else Mx.Dim, fontSize = 12.sp
                                    )
                                }
                            }
                            IconButton(onClick = { vm.deleteTask(t) }) { Icon(Icons.Filled.Delete, "Delete task", tint = Mx.Dim) }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Memory

@Composable
fun MemoryScreen(vm: MyraViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val memories by vm.memories.collectAsState()
    var text by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }

    FuturisticBackground {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            MyraTopBar("Memory", onBack) {
                if (memories.isNotEmpty()) {
                    IconButton(onClick = { confirm = true }) { Icon(Icons.Filled.Delete, "Delete all memory", tint = Mx.Ink) }
                }
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Let MYRA remember things", color = Mx.Ink, fontSize = 16.sp)
                            Text(
                                "When on, saved notes below are sent to your chosen AI provider with each message so MYRA can personalise replies. " +
                                    "MYRA only saves what you add here or ask with “remember that …”. Everything stays on your phone otherwise.",
                                color = Mx.Dim, fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = settings.memoryEnabled,
                            onCheckedChange = { v -> vm.updateSettings { it.copy(memoryEnabled = v) } },
                            colors = SwitchDefaults.colors(checkedTrackColor = Mx.Purple, checkedThumbColor = Mx.Ink)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MyraTextField(text, { text = it }, "e.g. I prefer short answers", Modifier.weight(1f))
                    IconButton(onClick = {
                        vm.addMemory(text)
                        text = ""
                    }, enabled = text.isNotBlank()) { Icon(Icons.Filled.Add, "Add memory", tint = Mx.Cyan) }
                }
                if (!settings.memoryEnabled) {
                    Text("Memory is off: notes are stored but not used until you turn it on.", color = Mx.Warn, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
            if (memories.isEmpty()) {
                Text("Nothing remembered yet.", color = Mx.Dim, modifier = Modifier.padding(24.dp))
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(memories, key = { it.id }) { m ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.text, color = Mx.Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { vm.deleteMemory(m.id) }) { Icon(Icons.Filled.Delete, "Delete memory", tint = Mx.Dim) }
                        }
                    }
                }
            }
        }
        if (confirm) {
            ConfirmDialog(
                "Delete all memory?", "MYRA will forget everything you saved here.", "Delete",
                onConfirm = {
                    vm.deleteAllMemory()
                    confirm = false
                },
                onDismiss = { confirm = false }
            )
        }
    }
}
