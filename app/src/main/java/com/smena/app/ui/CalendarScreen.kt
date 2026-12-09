package com.smena.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smena.app.alarm.ShiftAlarmHelper
import com.smena.app.data.ShiftHumor
import com.smena.app.data.ShiftRepository
import com.smena.app.export.PdfScheduleExporter
import com.smena.app.model.AppState
import com.smena.app.model.ResolvedDay
import com.smena.app.model.ShiftType
import com.smena.app.ui.theme.LocalSmenaColors
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    state: AppState,
    onUpdateState: (AppState) -> Unit
) {
    val colors = LocalSmenaColors.current
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var showVacationDialog by remember { mutableStateOf(false) }
    var showPlansDialog by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }

    val resolvedToday = remember(state, today) { ShiftRepository.resolveDay(state, today) }
    val resolvedTomorrow = remember(state, today) { ShiftRepository.resolveDay(state, today.plusDays(1)) }
    val activeSchedule = remember(state) { ShiftRepository.activeSchedule(state) }
    val monthStats = remember(state, currentMonth) { ShiftRepository.computeMonthStats(state, currentMonth) }
    val nearestRest = remember(state, today) { ShiftRepository.findNearestRest(state, today) }
    val nextVacation = remember(state, today) { ShiftRepository.findNextVacation(state, today) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Today Card
        TodayHeroCard(
            state = state,
            resolvedToday = resolvedToday,
            resolvedTomorrow = resolvedTomorrow,
            scheduleName = activeSchedule.name,
            onClickToday = { selectedDay = today }
        )

        // Quick Actions Row: Vacation, Plans & Notes, One-time Alarm
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionTile(
                icon = Icons.Default.BeachAccess,
                label = "Отпуск",
                tint = Color(0xFF0891B2),
                modifier = Modifier.weight(1f),
                onClick = { showVacationDialog = true }
            )
            QuickActionTile(
                icon = Icons.Default.EventNote,
                label = "Планы (${state.overrides.count { it.value.note.isNotBlank() || it.value.swapRole.name != "NONE" }})",
                tint = Color(0xFF7C3AED),
                modifier = Modifier.weight(1f),
                onClick = { showPlansDialog = true }
            )
            QuickActionTile(
                icon = Icons.Default.Alarm,
                label = "Будильник",
                tint = Color(0xFFD97706),
                modifier = Modifier.weight(1f),
                onClick = { showAlarmDialog = true }
            )
        }

        // Nearest Rest + Month Summary Bar
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ближайший отдых",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary
                    )
                    val restText = when {
                        nearestRest == null -> "Не найден в ближайшие 60 дн."
                        nearestRest.first == 0L -> "Сегодня (${nearestRest.second.effectiveShift.title})"
                        nearestRest.first == 1L -> "Завтра · ${DateFormatters.formatDayShort(nearestRest.second.date)}"
                        else -> "Через ${nearestRest.first} дн. · ${DateFormatters.formatDayShort(nearestRest.second.date)}"
                    }
                    Text(
                        text = restText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                    if (nextVacation != null) {
                        Text(
                            text = if (nextVacation.first == 0L) "🏖️ Отпуск уже идёт!" else "🏖️ До отпуска: ${nextVacation.first} дн.",
                            fontSize = 11.sp,
                            color = Color(0xFF0891B2),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(colors.border)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Сводка за месяц",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "${monthStats.totalWorkShifts} смен · ${monthStats.totalHours} ч.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Отдых: ${monthStats.sleepOffDays + monthStats.dayOffDays + monthStats.vacationDays + monthStats.timeOffDays} дн.",
                        fontSize = 11.sp,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Month Calendar Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий месяц", tint = colors.textPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = DateFormatters.formatMonthYear(currentMonth),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (currentMonth != YearMonth.from(today)) {
                            TextButton(
                                onClick = { currentMonth = YearMonth.from(today) },
                                modifier = Modifier.height(26.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("К сегодня", fontSize = 11.sp)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                PdfScheduleExporter.exportAndShareMonth(context, state, currentMonth)
                            }
                        ) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = "Экспорт в PDF",
                                tint = Color(0xFFE11D48)
                            )
                        }
                        IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Следующий месяц", tint = colors.textPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    DateFormatters.weekDayHeaders.forEachIndexed { idx, label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (idx >= 5) Color(0xFFE11D48) else colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val firstDay = currentMonth.atDay(1)
                val leadingBlanks = firstDay.dayOfWeek.value - 1
                val totalDays = currentMonth.lengthOfMonth()
                val rows = (leadingBlanks + totalDays + 6) / 7

                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (col in 0 until 7) {
                            val dayNum = row * 7 + col - leadingBlanks + 1
                            if (dayNum in 1..totalDays) {
                                val date = currentMonth.atDay(dayNum)
                                val resolved = ShiftRepository.resolveDay(state, date)
                                val partnerShift = ShiftRepository.partnerShiftFor(state, date)
                                CalendarDayCell(
                                    resolved = resolved,
                                    partnerShift = partnerShift,
                                    isToday = date == today,
                                    useIcons = state.calendarUseIcons,
                                    isDark = colors.isDark,
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectedDay = date }
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Нажми на день для замены, больничного, отпуска, заметки или будильника",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Legend card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Обозначения",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShiftType.entries.forEach { st ->
                        val marker = if (state.calendarUseIcons) st.iconEmoji else st.shortLabel
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = st.bgColor(colors.isDark)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(st.accentColor)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "$marker — ${st.title}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = st.fgColor(colors.isDark)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }

    selectedDay?.let { date ->
        val resolved = ShiftRepository.resolveDay(state, date)
        DayActionSheet(
            state = state,
            resolved = resolved,
            onDismiss = { selectedDay = null },
            onUpdateState = onUpdateState
        )
    }

    if (showVacationDialog) {
        VacationPlannerDialog(
            initialStart = today.plusDays(1),
            onDismiss = { showVacationDialog = false },
            onSave = { start, end, note ->
                onUpdateState(
                    ShiftRepository.applyRangeOverride(
                        state = state,
                        startDate = start,
                        endDate = end,
                        shiftType = ShiftType.VACATION,
                        note = note
                    )
                )
                showVacationDialog = false
            }
        )
    }

    if (showPlansDialog) {
        NotesAndPlansDialog(
            state = state,
            onDismiss = { showPlansDialog = false },
            onSelectDate = { date ->
                showPlansDialog = false
                selectedDay = date
            },
            onDeleteOverride = { date ->
                onUpdateState(ShiftRepository.clearOverride(state, date, clearLinked = true))
            }
        )
    }

    if (showAlarmDialog) {
        val nextWorkDay = remember(state, today) {
            (0L..14L)
                .map { ShiftRepository.resolveDay(state, today.plusDays(it)) }
                .firstOrNull { it.effectiveShift.isWork }
        }
        OneTimeAlarmDialog(
            state = state,
            targetDay = nextWorkDay,
            onDismiss = { showAlarmDialog = false },
            onCreateAlarm = { h, m, msg ->
                ShiftAlarmHelper.createOneTimeAlarm(context, h, m, msg)
                showAlarmDialog = false
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSmenaColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TodayHeroCard(
    state: AppState,
    resolvedToday: ResolvedDay,
    resolvedTomorrow: ResolvedDay,
    scheduleName: String,
    onClickToday: () -> Unit
) {
    val shift = resolvedToday.effectiveShift
    val timeStr = ShiftRepository.shiftTimeFor(state, shift)
    val phrase = remember(resolvedToday) { ShiftHumor.phraseFor(resolvedToday) }

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClickToday() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF1E3A8A), Color(0xFF2563EB))
                    )
                )
                .padding(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = ShiftHumor.drawableFor(resolvedToday)),
                        contentDescription = shift.title,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(4.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "СЕГОДНЯ · ${DateFormatters.formatDayFull(resolvedToday.date).uppercase()}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFBFDBFE)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (resolvedToday.isSwap) "Замена: ${shift.title}" else shift.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (timeStr != null) {
                            Text(
                                text = "Часы смены: $timeStr",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFFDE68A)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = phrase,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "График: $scheduleName",
                        fontSize = 11.sp,
                        color = Color(0xFFDBEAFE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "Завтра: ${resolvedTomorrow.effectiveShift.title}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                val partnerToday = ShiftRepository.partnerShiftFor(state, resolvedToday.date)
                if (partnerToday != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "👥 ${state.partnerName}: сегодня ${partnerToday.title.lowercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFEF08A)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    resolved: ResolvedDay,
    partnerShift: ShiftType?,
    isToday: Boolean,
    useIcons: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shift = resolved.effectiveShift
    val isWork = shift.isWork
    val hasNote = !resolved.override?.note.isNullOrBlank()
    val colors = LocalSmenaColors.current

    // Work shifts are vivid and saturated; non-working days are soft & muted
    val cellBg = if (isWork) {
        shift.accentColor.copy(alpha = if (isDark) 0.38f else 0.24f)
    } else {
        shift.bgColor(isDark).copy(alpha = if (isDark) 0.55f else 0.75f)
    }

    val borderColor = when {
        isToday -> colors.accentBlue
        resolved.isSwap -> Color(0xFF2563EB)
        isWork -> shift.accentColor.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val borderWidth = when {
        isToday -> 2.dp
        resolved.isSwap -> 1.5.dp
        isWork -> 1.dp
        else -> 0.dp
    }

    Box(
        modifier = modifier
            .height(if (partnerShift != null) 66.dp else 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cellBg)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable { onClick() }
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = resolved.date.dayOfMonth.toString(),
                    fontSize = 13.sp,
                    fontWeight = if (isToday || isWork) FontWeight.ExtraBold else FontWeight.Medium,
                    color = when {
                        isToday -> colors.accentBlue
                        isWork -> shift.fgColor(isDark)
                        else -> colors.textSecondary
                    }
                )
                if (resolved.isSwap) {
                    Text(
                        text = "⇄",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentBlue,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                } else if (hasNote) {
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(shift.accentColor)
                    )
                }
            }

            if (useIcons) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (isWork) shift.accentColor else Color.Transparent
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shift.iconEmoji,
                        fontSize = if (shift == ShiftType.SLEEP_OFF) 10.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isWork) Color.White else shift.fgColor(isDark),
                        maxLines = 1
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isWork) shift.accentColor else shift.accentColor.copy(alpha = 0.25f)
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shift.shortLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isWork) Color.White else shift.fgColor(isDark),
                        maxLines = 1
                    )
                }
            }

            if (partnerShift != null) {
                Text(
                    text = if (useIcons) partnerShift.iconEmoji else partnerShift.shortLabel,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = partnerShift.accentColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun VacationPlannerDialog(
    initialStart: LocalDate,
    onDismiss: () -> Unit,
    onSave: (LocalDate, LocalDate, String) -> Unit
) {
    var startDate by remember { mutableStateOf(initialStart) }
    var daysCount by remember { mutableIntStateOf(14) }
    var note by remember { mutableStateOf("Отпуск") }
    val endDate = startDate.plusDays((daysCount - 1).toLong())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Запланировать отпуск", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Дата начала:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = { startDate = startDate.minusDays(1) }) { Text("-1 д") }
                    Text(
                        text = DateFormatters.formatDayFull(startDate),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    OutlinedButton(onClick = { startDate = startDate.plusDays(1) }) { Text("+1 д") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { startDate = startDate.plusDays(7) },
                        modifier = Modifier.weight(1f)
                    ) { Text("+1 нед", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { startDate = startDate.plusMonths(1) },
                        modifier = Modifier.weight(1f)
                    ) { Text("+1 мес", fontSize = 11.sp) }
                }

                Text(
                    text = "Длительность: $daysCount дн. (по ${DateFormatters.formatDayShort(endDate)})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = daysCount.toFloat(),
                    onValueChange = { daysCount = it.toInt().coerceIn(1, 30) },
                    valueRange = 1f..30f,
                    steps = 28
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Заметка") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(startDate, endDate, note) }) {
                Text("Сохранить отпуск")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun NotesAndPlansDialog(
    state: AppState,
    onDismiss: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onDeleteOverride: (LocalDate) -> Unit
) {
    val sorted = remember(state.overrides) {
        state.overrides.values
            .sortedBy { it.dateIso }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Заметки и планы", fontWeight = FontWeight.Bold) },
        text = {
            if (sorted.isEmpty()) {
                Text("Пока нет заметок, замен или запланированных отпусков. Нажмите на любой день в календаре, чтобы добавить.")
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sorted.forEach { ov ->
                        val date = runCatching { LocalDate.parse(ov.dateIso) }.getOrNull()
                        if (date != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ov.shiftType.lightBgColor)
                                    .clickable { onSelectDate(date) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${DateFormatters.formatDayFull(date)} · ${ov.shiftType.title}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ov.shiftType.onLightColor
                                    )
                                    if (ov.swapRole != com.smena.app.model.SwapRole.NONE) {
                                        Text(
                                            text = "⇄ ${ov.swapRole.title}${if (ov.swapPartnerName.isNotBlank()) " (${ov.swapPartnerName})" else ""}",
                                            fontSize = 11.sp,
                                            color = ov.shiftType.onLightColor
                                        )
                                    }
                                    if (ov.note.isNotBlank()) {
                                        Text(
                                            text = ov.note,
                                            fontSize = 12.sp,
                                            color = ov.shiftType.onLightColor
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteOverride(date) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Удалить",
                                        tint = Color(0xFFE11D48)
                                    )
                                }
                            }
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
private fun OneTimeAlarmDialog(
    state: AppState,
    targetDay: ResolvedDay?,
    onDismiss: () -> Unit,
    onCreateAlarm: (Int, Int, String) -> Unit
) {
    val shift = targetDay?.effectiveShift ?: ShiftType.DAY
    val defaultTime = ShiftAlarmHelper.defaultAlarmTimeFor(state, shift)
    var hour by remember { mutableIntStateOf(defaultTime.first) }
    var minute by remember { mutableIntStateOf(defaultTime.second) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Будильник на 1 раз", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (targetDay != null) {
                        "Ближайшая смена: ${DateFormatters.formatDayFull(targetDay.date)} (${shift.title})"
                    } else {
                        "Одноразовый будильник без повтора"
                    },
                    fontSize = 13.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedButton(onClick = { hour = (hour + 1) % 24 }) { Text("+") }
                        Text(String.format("%02d", hour), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { hour = (hour + 23) % 24 }) { Text("-") }
                    }
                    Text(":", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedButton(onClick = { minute = (minute + 5) % 60 }) { Text("+") }
                        Text(String.format("%02d", minute), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { minute = (minute + 55) % 60 }) { Text("-") }
                    }
                }
                Text(
                    text = "Откроется системное приложение «Часы» и создастся разовый будильник без повтора.",
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val label = "СменаОК: ${shift.title}"
                    onCreateAlarm(hour, minute, label)
                }
            ) {
                Text("Поставить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
