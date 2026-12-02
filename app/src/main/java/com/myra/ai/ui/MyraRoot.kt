package com.myra.ai.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import com.myra.ai.MyraViewModel

enum class Screen { Splash, Home, Chat, Voice, History, Tasks, Settings, Provider, Memory }

@Composable
fun MyraRoot(vm: MyraViewModel) {
    val stack = remember { mutableStateListOf(Screen.Splash) }
    val current = stack.last()

    fun go(s: Screen) {
        stack.add(s)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    BackHandler(enabled = stack.size > 1 && current != Screen.Splash) { back() }

    Crossfade(targetState = current, animationSpec = tween(280), label = "nav") { screen ->
        when (screen) {
            Screen.Splash -> SplashScreen {
                stack.clear()
                stack.add(Screen.Home)
            }
            Screen.Home -> HomeScreen(
                vm,
                onChat = { go(Screen.Chat) },
                onVoice = { go(Screen.Voice) },
                onHistory = { go(Screen.History) },
                onTasks = { go(Screen.Tasks) },
                onMemory = { go(Screen.Memory) },
                onSettings = { go(Screen.Settings) }
            )
            Screen.Chat -> ChatScreen(vm, onBack = { back() }, onOpenProvider = { go(Screen.Provider) })
            Screen.Voice -> VoiceScreen(vm, onBack = { back() }, onOpenProvider = { go(Screen.Provider) })
            Screen.History -> HistoryScreen(vm, onBack = { back() }, onOpenChat = { go(Screen.Chat) })
            Screen.Tasks -> TasksScreen(vm, onBack = { back() })
            Screen.Settings -> SettingsScreen(
                vm,
                onBack = { back() },
                onProvider = { go(Screen.Provider) },
                onMemory = { go(Screen.Memory) },
                onTasks = { go(Screen.Tasks) }
            )
            Screen.Provider -> ProviderScreen(vm, onBack = { back() })
            Screen.Memory -> MemoryScreen(vm, onBack = { back() })
        }
    }
}
