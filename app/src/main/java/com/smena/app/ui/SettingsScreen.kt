package com.smena.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.smena.app.alarm.ShiftAlarmHelper
import com.smena.app.model.AppState
import com.smena.app.ui.theme.LocalSmenaColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppState,
    onLockPiggy: () -> Unit,
    onUpdateState: (AppState) -> Unit
) {
    val colors = LocalSmenaColors.current
    val context = LocalContext.current

    var showPinDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdateState(state.copy(reminderEnabled = granted))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Appearance card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Внешний вид",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Тёмная тема", fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text("Переключение между светлой и тёмной темой", fontSize = 12.sp, color = colors.textSecondary)
                    }
                    Switch(
                        checked = state.darkTheme,
                        onCheckedChange = { onUpdateState(state.copy(darkTheme = it)) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Иконки на календаре", fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text(
                            text = if (state.calendarUseIcons) "Сейчас: ☀️ 🌙 Zzz 🛋️ 🏖️" else "Сейчас: обычные буквы (Д, Н, О, В)",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = state.calendarUseIcons,
                        onCheckedChange = { onUpdateState(state.copy(calendarUseIcons = it)) }
                    )
                }
            }
        }

        // Shift reminder notifications
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Напоминание о смене",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Уведомление перед сменой", fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text("Пришлёт напоминание на телефон заранее", fontSize = 12.sp, color = colors.textSecondary)
                    }
                    Switch(
                        checked = state.reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!hasPerm) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateState(state.copy(reminderEnabled = true))
                                }
                            } else {
                                onUpdateState(state.copy(reminderEnabled = enabled))
                            }
                        }
                    )
                }

                if (state.reminderEnabled) {
                    Text(
                        text = "За сколько напоминать:",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            60 to "За 1 час",
                            120 to "За 2 часа",
                            180 to "За 3 часа",
                            720 to "За 12 часов"
                        ).forEach { (mins, label) ->
                            FilterChip(
                                selected = state.reminderMinutesBefore == mins,
                                onClick = { onUpdateState(state.copy(reminderMinutesBefore = mins)) },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        }

        // One-time alarm defaults
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Одноразовый будильник в телефон",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Создаётся в приложении «Часы» на 1 раз без повтора.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("На день / сутки:", color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            onUpdateState(state.copy(dayAlarmHour = (state.dayAlarmHour + 23) % 24))
                        }) { Text("-1ч") }
                        Text(
                            text = String.format("%02d:%02d", state.dayAlarmHour, state.dayAlarmMinute),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.textPrimary
                        )
                        OutlinedButton(onClick = {
                            onUpdateState(state.copy(dayAlarmHour = (state.dayAlarmHour + 1) % 24))
                        }) { Text("+1ч") }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("На ночную:", color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            onUpdateState(state.copy(nightAlarmHour = (state.nightAlarmHour + 23) % 24))
                        }) { Text("-1ч") }
                        Text(
                            text = String.format("%02d:%02d", state.nightAlarmHour, state.nightAlarmMinute),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.textPrimary
                        )
                        OutlinedButton(onClick = {
                            onUpdateState(state.copy(nightAlarmHour = (state.nightAlarmHour + 1) % 24))
                        }) { Text("+1ч") }
                    }
                }

                Button(
                    onClick = {
                        ShiftAlarmHelper.createOneTimeAlarm(
                            context = context,
                            hour = state.dayAlarmHour,
                            minute = state.dayAlarmMinute,
                            message = "СменаОК: подъём на смену"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Поставить будильник на 1 раз сейчас")
                }
            }
        }

        // Piggy bank PIN protection
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Защита копилки ПИН-кодом",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = if (state.piggyPinCode != null) {
                        "ПИН-код установлен — данные копилки скрываются и требуют ввод кода."
                    } else {
                        "Можно скрыть данные копилки и доходов 4-значным ПИН-кодом."
                    },
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.piggyPinCode != null) "Изменить / Убрать ПИН" else "Установить ПИН-код")
                    }
                    if (state.piggyPinCode != null) {
                        OutlinedButton(onClick = onLockPiggy) {
                            Text("Скрыть сейчас")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showPinDialog) {
        PinSetupDialog(
            hasExistingPin = state.piggyPinCode != null,
            existingPin = state.piggyPinCode,
            onDismiss = { showPinDialog = false },
            onSavePin = { newPin ->
                onUpdateState(state.copy(piggyPinCode = newPin))
                if (newPin != null) onLockPiggy()
                showPinDialog = false
            }
        )
    }
}

@Composable
private fun PinSetupDialog(
    hasExistingPin: Boolean,
    existingPin: String?,
    onDismiss: () -> Unit,
    onSavePin: (String?) -> Unit
) {
    var currentInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (hasExistingPin) "Управление ПИН-кодом" else "Новый ПИН-код", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasExistingPin) {
                    OutlinedTextField(
                        value = currentInput,
                        onValueChange = { currentInput = it.filter { c -> c.isDigit() }.take(4); errorMsg = null },
                        label = { Text("Текущий ПИН-код (4 цифры)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { newPinInput = it.filter { c -> c.isDigit() }.take(4); errorMsg = null },
                    label = { Text("Новый ПИН-код (4 цифры)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = Color(0xFFE11D48), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (hasExistingPin && currentInput != existingPin) {
                        errorMsg = "Текущий ПИН-код неверный"
                        return@Button
                    }
                    if (newPinInput.length != 4) {
                        errorMsg = "Введите ровно 4 цифры"
                        return@Button
                    }
                    onSavePin(newPinInput)
                }
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            Row {
                if (hasExistingPin) {
                    TextButton(
                        onClick = {
                            if (currentInput != existingPin) {
                                errorMsg = "Введите текущий ПИН-код для отключения"
                            } else {
                                onSavePin(null)
                            }
                        }
                    ) {
                        Text("Отключить", color = Color(0xFFE11D48))
                    }
                }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        }
    )
}
