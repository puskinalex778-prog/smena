package com.smena.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smena.app.R
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import com.smena.app.model.ShiftType
import com.smena.app.ui.theme.LocalSmenaColors
import java.text.NumberFormat
import java.time.YearMonth
import java.util.Locale

@Composable
fun StatsScreen(
    state: AppState,
    isPiggyUnlocked: Boolean,
    onUnlockPiggy: () -> Unit,
    onLockPiggy: () -> Unit,
    onUpdateState: (AppState) -> Unit
) {
    val colors = LocalSmenaColors.current

    if (state.piggyPinCode != null && !isPiggyUnlocked) {
        PiggyPinLockScreen(
            expectedPin = state.piggyPinCode,
            onUnlocked = onUnlockPiggy
        )
        return
    }

    var month by remember { mutableStateOf(YearMonth.now()) }
    val stats = remember(state, month) { ShiftRepository.computeMonthStats(state, month) }
    var rateText by remember(state.ratePerShift) { mutableStateOf(state.ratePerShift.toString()) }
    var bonusText by remember(state.nightBonusPercent) { mutableStateOf(state.nightBonusPercent.toString()) }
    var showAdvanceDialog by remember { mutableStateOf(false) }
    var showYearDialog by remember { mutableStateOf(false) }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("ru", "RU")) }
    val monthKey = month.toString()
    val monthAdvances = remember(state.advances, monthKey) {
        state.advances.filter { it.monthIso == monthKey }
    }

    val verdict = when {
        stats.vacationDays >= 7 -> "Отпускной режим! Копилка отдыхает вместе с тобой на пляже."
        stats.sickDays >= 3 -> "Главное — здоровье! Копилка подождёт, пока ты поправишься."
        stats.totalWorkShifts >= 18 -> "Ударник труда! Копилка скоро треснет от монеток!"
        stats.extraShifts >= 2 -> "Мастер подработок! Бюджет одобряет и аплодирует!"
        stats.nightShifts >= 8 -> "Повелитель ночных смен — доплата за ночь в деле!"
        else -> "Отличный баланс работы и отдыха — так держать!"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month switcher + Piggy Bank Hero
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий месяц", tint = colors.textPrimary)
                    }
                    Text(
                        text = DateFormatters.formatMonthYear(month),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.piggyPinCode != null) {
                            IconButton(onClick = onLockPiggy) {
                                Icon(Icons.Default.Lock, contentDescription = "Скрыть копилку", tint = colors.accentBlue)
                            }
                        }
                        IconButton(onClick = { month = month.plusMonths(1) }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Следующий месяц", tint = colors.textPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ill_piggy_bank),
                        contentDescription = "Копилка",
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(4.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (stats.advancesTotal > 0) "Остаток к выплате" else "Примерно в копилку",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "${numberFormat.format(stats.remainingIncome)} ₽",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF10B981)
                        )
                        if (stats.advancesTotal > 0) {
                            Text(
                                text = "Всего: ${numberFormat.format(stats.estimatedIncome)} ₽ · Аванс: -${numberFormat.format(stats.advancesTotal)} ₽",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = "${stats.totalWorkShifts} раб. смен · ~${stats.totalHours} ч.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = verdict,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = colors.accentBlue
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAdvanceDialog = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Разовый аванс", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { showYearDialog = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Годовой обзор", fontSize = 12.sp)
                    }
                }
            }
        }

        // One-time advances list for this month
        if (monthAdvances.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colors.card),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Выплаты и авансы за месяц",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    monthAdvances.forEach { adv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.cardAlt)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${numberFormat.format(adv.amount)} ₽",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                                Text(
                                    text = adv.note,
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(
                                onClick = { onUpdateState(ShiftRepository.removeAdvance(state, adv.id)) }
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Удалить аванс",
                                    tint = Color(0xFFE11D48)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Breakdown grid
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
                    text = "Разбивка по дням месяца",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )

                val items = listOf(
                    Triple("Дневные смены", stats.dayShifts, ShiftType.DAY),
                    Triple("Ночные смены", stats.nightShifts, ShiftType.NIGHT),
                    Triple("Суточные", stats.full24Shifts, ShiftType.FULL_24),
                    Triple("Подработки", stats.extraShifts, ShiftType.EXTRA),
                    Triple("Отсыпные", stats.sleepOffDays, ShiftType.SLEEP_OFF),
                    Triple("Выходные", stats.dayOffDays, ShiftType.DAY_OFF),
                    Triple("Отпуск", stats.vacationDays, ShiftType.VACATION),
                    Triple("Больничный", stats.sickDays, ShiftType.SICK),
                    Triple("Отгулы", stats.timeOffDays, ShiftType.TIME_OFF)
                )

                items.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, count, type) ->
                            StatTile(
                                label = label,
                                count = count,
                                bg = type.bgColor(colors.isDark),
                                accent = type.accentColor,
                                textColor = type.fgColor(colors.isDark),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (stats.swapDays > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (colors.isDark) Color(0xFF1E3A8A) else Color(0xFFDBEAFE))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "⇄ Замен в этом месяце: ${stats.swapDays}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (colors.isDark) Color(0xFFDBEAFE) else Color(0xFF1E40AF)
                        )
                    }
                }
            }
        }

        // Rate settings card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Настройки копилки (ориентировочно)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(6)
                            rateText = digits
                            digits.toIntOrNull()?.let { onUpdateState(state.copy(ratePerShift = it)) }
                        },
                        label = { Text("Ставка за смену, ₽") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = bonusText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            bonusText = digits
                            digits.toIntOrNull()?.let { onUpdateState(state.copy(nightBonusPercent = it.coerceIn(0, 100))) }
                        },
                        label = { Text("Ночные, %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showAdvanceDialog) {
        var amountStr by remember { mutableStateOf("") }
        var noteStr by remember { mutableStateOf("Разовый аванс") }
        AlertDialog(
            onDismissRequest = { showAdvanceDialog = false },
            title = { Text("Добавить разовый аванс", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Месяц: ${DateFormatters.formatMonthYear(month)}", fontSize = 13.sp)
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() }.take(7) },
                        label = { Text("Сумма, ₽") },
                        placeholder = { Text("Например: 15000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteStr,
                        onValueChange = { noteStr = it },
                        label = { Text("Комментарий") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = (amountStr.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        val amt = amountStr.toIntOrNull() ?: 0
                        onUpdateState(ShiftRepository.addAdvance(state, month, amt, noteStr))
                        showAdvanceDialog = false
                    }
                ) {
                    Text("Добавить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdvanceDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showYearDialog) {
        YearOverviewDialog(
            state = state,
            initialYear = month.year,
            onDismiss = { showYearDialog = false }
        )
    }
}

@Composable
private fun YearOverviewDialog(
    state: AppState,
    initialYear: Int,
    onDismiss: () -> Unit
) {
    var year by remember { mutableIntStateOf(initialYear) }
    val yearStats = remember(state, year) { ShiftRepository.computeYearStats(state, year) }
    val totalShifts = yearStats.sumOf { it.second.totalWorkShifts }
    val totalHours = yearStats.sumOf { it.second.totalHours }
    val totalVacation = yearStats.sumOf { it.second.vacationDays }
    val totalSick = yearStats.sumOf { it.second.sickDays }
    val totalIncome = yearStats.sumOf { it.second.estimatedIncome }
    val nf = remember { NumberFormat.getNumberInstance(Locale("ru", "RU")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { year-- }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий год")
                }
                Text("Годовой обзор · $year", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                IconButton(onClick = { year++ }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Следующий год")
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Итого: $totalShifts смен · $totalHours ч. · ${nf.format(totalIncome)} ₽",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF10B981)
                )
                Text(
                    text = "Отпуск: $totalVacation дн. · Больничный: $totalSick дн.",
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    yearStats.forEach { (ym, st) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF64748B).copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateFormatters.formatMonthYear(ym).substringBefore(" "),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier.width(82.dp)
                            )
                            Text(
                                text = "${st.totalWorkShifts} см · ${st.totalHours}ч",
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${nf.format(st.estimatedIncome)} ₽",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFF10B981)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
private fun PiggyPinLockScreen(
    expectedPin: String,
    onUnlocked: () -> Unit
) {
    val colors = LocalSmenaColors.current
    var entered by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = colors.accentBlue,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Копилка скрыта",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Text(
            text = if (isError) "Неверный ПИН-код, попробуй ещё раз" else "Введите 4-значный ПИН-код",
            fontSize = 13.sp,
            color = if (isError) Color(0xFFE11D48) else colors.textSecondary
        )
        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { idx ->
                val filled = idx < entered.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) colors.accentBlue else colors.border)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        val pad = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "⌫")
        )
        pad.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(modifier = Modifier.size(64.dp))
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = colors.card,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(64.dp)
                                .clickable {
                                    isError = false
                                    if (key == "⌫") {
                                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                    } else if (entered.length < 4) {
                                        val next = entered + key
                                        entered = next
                                        if (next.length == 4) {
                                            if (next == expectedPin) {
                                                onUnlocked()
                                            } else {
                                                isError = true
                                                entered = ""
                                            }
                                        }
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Стереть",
                                        tint = colors.textPrimary
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    count: Int,
    bg: Color,
    accent: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
    }
}
