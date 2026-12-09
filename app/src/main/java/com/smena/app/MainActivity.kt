package com.smena.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.smena.app.alarm.ShiftReminderScheduler
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import com.smena.app.ui.CalendarScreen
import com.smena.app.ui.ScheduleScreen
import com.smena.app.ui.SettingsScreen
import com.smena.app.ui.StatsScreen
import com.smena.app.ui.theme.LocalSmenaColors
import com.smena.app.ui.theme.SmenaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialState = ShiftRepository.loadState(this)
        ShiftReminderScheduler.reschedule(this, initialState)
        setContent {
            var state by remember { mutableStateOf(initialState) }
            val context = this
            SmenaTheme(darkTheme = state.darkTheme) {
                SmenaApp(
                    state = state,
                    onUpdateState = { newState ->
                        state = newState
                        ShiftRepository.saveState(context, newState)
                    }
                )
            }
        }
    }
}

private enum class MainTab(val title: String, val icon: ImageVector) {
    CALENDAR("Календарь", Icons.Default.CalendarMonth),
    SCHEDULE("График", Icons.Default.Tune),
    STATS("Копилка", Icons.Default.Savings),
    SETTINGS("Настройки", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmenaApp(
    state: AppState,
    onUpdateState: (AppState) -> Unit
) {
    val colors = LocalSmenaColors.current
    var currentTab by remember { mutableStateOf(MainTab.CALENDAR) }
    var showWidgetTip by remember { mutableStateOf(false) }
    var isPiggyUnlocked by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "СменаОК",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.topBar
                ),
                actions = {
                    IconButton(onClick = { showWidgetTip = true }) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = "Как добавить виджет",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = colors.navBar) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainTab.CALENDAR -> CalendarScreen(state = state, onUpdateState = onUpdateState)
                MainTab.SCHEDULE -> ScheduleScreen(state = state, onUpdateState = onUpdateState)
                MainTab.STATS -> StatsScreen(
                    state = state,
                    isPiggyUnlocked = isPiggyUnlocked,
                    onUnlockPiggy = { isPiggyUnlocked = true },
                    onLockPiggy = { isPiggyUnlocked = false },
                    onUpdateState = onUpdateState
                )
                MainTab.SETTINGS -> SettingsScreen(
                    state = state,
                    onLockPiggy = { isPiggyUnlocked = false },
                    onUpdateState = onUpdateState
                )
            }
        }
    }

    if (showWidgetTip) {
        AlertDialog(
            onDismissRequest = { showWidgetTip = false },
            title = { Text("Виджет на рабочий стол", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Чтобы видеть свою смену и фразу дня прямо на экране телефона:\n\n" +
                        "1. Зажми пустое место на рабочем столе Android.\n" +
                        "2. Нажми «Виджеты».\n" +
                        "3. Найди «СменаОК — Мой график» и перетащи на экран.\n\n" +
                        "Виджет сам обновляется при любых заменах и изменениях графика!"
                )
            },
            confirmButton = {
                TextButton(onClick = { showWidgetTip = false }) {
                    Text("Понятно!")
                }
            }
        )
    }
}
