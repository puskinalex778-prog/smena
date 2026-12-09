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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smena.app.alarm.ShiftAlarmHelper
import com.smena.app.data.ShiftHumor
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import com.smena.app.model.ResolvedDay
import com.smena.app.model.ShiftType
import com.smena.app.model.SwapRole
import com.smena.app.ui.theme.LocalSmenaColors
import com.smena.app.ui.theme.SmenaBlueBright
import com.smena.app.ui.theme.SmenaTextPrimary
import com.smena.app.ui.theme.SmenaTextSecondary
import java.time.LocalDate
import java.time.YearMonth

private enum class DaySheetTab(val label: String) {
    SWAP("Замена"),
    ABSENCE("Отпуск/Бол."),
    SINGLE("Смена")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayActionSheet(
    state: AppState,
    resolved: ResolvedDay,
    onDismiss: () -> Unit,
    onUpdateState: (AppState) -> Unit
) {
    val colors = LocalSmenaColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember {
        mutableStateOf(
            when {
                resolved.isSwap -> DaySheetTab.SWAP
                resolved.effectiveShift == ShiftType.VACATION || resolved.effectiveShift == ShiftType.SICK -> DaySheetTab.ABSENCE
                else -> DaySheetTab.SWAP
            }
        )
    }

    // Swap form state
    val defaultSwapRole = if (resolved.baseShift.isWork) {
        SwapRole.COVERED_BY_COLLEAGUE
    } else {
        SwapRole.COVERING_FOR_COLLEAGUE
    }
    var swapRole by remember {
        mutableStateOf(
            resolved.override?.swapRole?.takeIf { it != SwapRole.NONE } ?: defaultSwapRole
        )
    }
    var primarySwapShift by remember {
        mutableStateOf(
            if (swapRole == SwapRole.COVERING_FOR_COLLEAGUE) {
                resolved.override?.shiftType?.takeIf { it.isWork } ?: ShiftType.DAY
            } else {
                ShiftType.DAY_OFF
            }
        )
    }
    var partnerName by remember { mutableStateOf(resolved.override?.swapPartnerName ?: "") }
    var swapNote by remember { mutableStateOf(resolved.override?.note ?: "") }
    var linkedDate by remember {
        mutableStateOf(
            resolved.override?.swapLinkedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        )
    }
    var linkedShift by remember {
        mutableStateOf(
            if (swapRole == SwapRole.COVERING_FOR_COLLEAGUE) ShiftType.DAY_OFF else ShiftType.DAY
        )
    }
    var pickerMonth by remember { mutableStateOf(YearMonth.from(linkedDate ?: resolved.date)) }

    // Absence (Vacation / Sick) state
    var absenceType by remember {
        mutableStateOf(
            if (resolved.effectiveShift == ShiftType.SICK) ShiftType.SICK else ShiftType.VACATION
        )
    }
    var absenceDays by remember { mutableIntStateOf(7) }
    var absenceNote by remember { mutableStateOf(resolved.override?.note ?: "") }

    // Single day override state
    var singleShift by remember { mutableStateOf(resolved.effectiveShift) }
    var singleNote by remember { mutableStateOf(resolved.override?.note ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = ShiftHumor.drawableFor(resolved)),
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(resolved.effectiveShift.lightBgColor)
                        .padding(4.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateFormatters.formatDayFull(resolved.date),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SmenaTextPrimary
                    )
                    Text(
                        text = if (resolved.isSwap) {
                            "Замена → ${resolved.effectiveShift.title}"
                        } else {
                            resolved.effectiveShift.title
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = resolved.effectiveShift.accentColor
                    )
                    if (resolved.isOverridden) {
                        Text(
                            text = "По графику было: ${resolved.baseShift.title}",
                            fontSize = 12.sp,
                            color = SmenaTextSecondary
                        )
                    }
                    if (resolved.override?.swapLinkedDateIso != null) {
                        val linked = runCatching { LocalDate.parse(resolved.override.swapLinkedDateIso) }.getOrNull()
                        if (linked != null) {
                            Text(
                                text = "⇄ Связано с ${DateFormatters.formatDayShort(linked)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SmenaBlueBright
                            )
                        }
                    }
                    val partnerShift = ShiftRepository.partnerShiftFor(state, resolved.date)
                    if (partnerShift != null) {
                        Text(
                            text = "👥 ${state.partnerName}: ${partnerShift.title}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = partnerShift.accentColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode switcher
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                DaySheetTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index, DaySheetTab.entries.size)
                    ) {
                        Text(tab.label, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (activeTab) {
                DaySheetTab.SWAP -> {
                    Text(
                        text = "Кто кого подменяет?",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = SmenaTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            SwapRole.COVERING_FOR_COLLEAGUE to "Выхожу я",
                            SwapRole.COVERED_BY_COLLEAGUE to "Меняют меня"
                        ).forEach { (role, label) ->
                            val selected = swapRole == role
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    swapRole = role
                                    if (role == SwapRole.COVERING_FOR_COLLEAGUE) {
                                        primarySwapShift = ShiftType.DAY
                                        linkedShift = ShiftType.DAY_OFF
                                    } else {
                                        primarySwapShift = ShiftType.DAY_OFF
                                        linkedShift = ShiftType.DAY
                                    }
                                },
                                label = { Text(label) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Смена ${DateFormatters.formatDayShort(resolved.date)} станет:",
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = SmenaTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(ShiftType.DAY, ShiftType.NIGHT, ShiftType.FULL_24, ShiftType.DAY_OFF, ShiftType.TIME_OFF).forEach { st ->
                            FilterChip(
                                selected = primarySwapShift == st,
                                onClick = { primarySwapShift = st },
                                label = { Text(st.title, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = st.lightBgColor,
                                    selectedLabelColor = st.onLightColor
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = partnerName,
                        onValueChange = { partnerName = it },
                        label = { Text("С кем поменялись? (необязательно)") },
                        placeholder = { Text("Например: Серёга") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Выбрать второй день (отработка/отдых)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = SmenaTextPrimary
                            )
                            Text(
                                text = if (linkedDate != null) {
                                    "Выбрано: ${DateFormatters.formatDayFull(linkedDate!!)}"
                                } else {
                                    "Нажмите на число ниже, если обмен в другой день"
                                },
                                fontSize = 12.sp,
                                color = if (linkedDate != null) SmenaBlueBright else SmenaTextSecondary
                            )
                        }
                        if (linkedDate != null) {
                            OutlinedButton(
                                onClick = { linkedDate = null },
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Убрать", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Inline mini calendar to pick the linked swap date
                    MiniDatePicker(
                        state = state,
                        month = pickerMonth,
                        primaryDate = resolved.date,
                        selectedDate = linkedDate,
                        onMonthChange = { pickerMonth = it },
                        onSelectDate = { picked ->
                            linkedDate = if (picked == linkedDate) null else picked
                        }
                    )

                    if (linkedDate != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Смена ${DateFormatters.formatDayShort(linkedDate!!)} станет:",
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = SmenaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(ShiftType.DAY, ShiftType.NIGHT, ShiftType.FULL_24, ShiftType.DAY_OFF, ShiftType.TIME_OFF).forEach { st ->
                                FilterChip(
                                    selected = linkedShift == st,
                                    onClick = { linkedShift = st },
                                    label = { Text(st.title, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = st.lightBgColor,
                                        selectedLabelColor = st.onLightColor
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = swapNote,
                        onValueChange = { swapNote = it },
                        label = { Text("Комментарий (необязательно)") },
                        placeholder = { Text("Например: просил отпустить на дачу") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val newState = ShiftRepository.applySwap(
                                state = state,
                                primaryDate = resolved.date,
                                primaryNewShift = primarySwapShift,
                                swapRole = swapRole,
                                partnerName = partnerName,
                                linkedDate = linkedDate,
                                linkedNewShift = if (linkedDate != null) linkedShift else null,
                                note = swapNote
                            )
                            onUpdateState(newState)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Сохранить замену", fontWeight = FontWeight.Bold)
                    }
                }

                DaySheetTab.ABSENCE -> {
                    Text(
                        text = "Что отмечаем?",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(ShiftType.VACATION, ShiftType.SICK).forEach { type ->
                            FilterChip(
                                selected = absenceType == type,
                                onClick = { absenceType = type },
                                label = { Text(type.title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = type.lightBgColor,
                                    selectedLabelColor = type.onLightColor
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val endDate = resolved.date.plusDays((absenceDays - 1).toLong())
                    Text(
                        text = "Длительность: $absenceDays дн. (${DateFormatters.formatDayShort(resolved.date)} — ${DateFormatters.formatDayShort(endDate)})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SmenaTextPrimary
                    )
                    Slider(
                        value = absenceDays.toFloat(),
                        onValueChange = { absenceDays = it.toInt().coerceIn(1, 30) },
                        valueRange = 1f..30f,
                        steps = 28
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 3, 5, 7, 14).forEach { quick ->
                            OutlinedButton(
                                onClick = { absenceDays = quick },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) {
                                Text("${quick}д", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = absenceNote,
                        onValueChange = { absenceNote = it },
                        label = { Text("Заметка (необязательно)") },
                        placeholder = {
                            Text(if (absenceType == ShiftType.VACATION) "Море, пальмы, тишина!" else "Пью чай с лимоном")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val newState = ShiftRepository.applyRangeOverride(
                                state = state,
                                startDate = resolved.date,
                                endDate = endDate,
                                shiftType = absenceType,
                                note = absenceNote
                            )
                            onUpdateState(newState)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Отметить ${absenceType.title.lowercase()} ($absenceDays дн.)", fontWeight = FontWeight.Bold)
                    }
                }

                DaySheetTab.SINGLE -> {
                    Text(
                        text = "Выбери статус для ${DateFormatters.formatDayShort(resolved.date)}:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShiftType.entries.forEach { st ->
                            FilterChip(
                                selected = singleShift == st,
                                onClick = { singleShift = st },
                                label = { Text("${st.shortLabel} · ${st.title}", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = st.lightBgColor,
                                    selectedLabelColor = st.onLightColor
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = singleNote,
                        onValueChange = { singleNote = it },
                        label = { Text("Заметка к дню") },
                        placeholder = { Text("Например: взять термос побольше") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val newState = ShiftRepository.applySingleOverride(
                                state = state,
                                date = resolved.date,
                                shiftType = singleShift,
                                note = singleNote
                            )
                            onUpdateState(newState)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Применить на этот день", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (resolved.effectiveShift.isWork) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val (h, m) = ShiftAlarmHelper.defaultAlarmTimeFor(state, resolved.effectiveShift)
                        ShiftAlarmHelper.createOneTimeAlarm(
                            context = context,
                            hour = h,
                            minute = m,
                            message = "СменаОК: ${resolved.effectiveShift.title}"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val (h, m) = ShiftAlarmHelper.defaultAlarmTimeFor(state, resolved.effectiveShift)
                    Text("Будильник на 1 раз (${String.format("%02d:%02d", h, m)})")
                }
            }

            if (resolved.isOverridden) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onUpdateState(ShiftRepository.clearOverride(state, resolved.date, clearLinked = true))
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE11D48)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Вернуть по основному графику")
                }
            }
        }
    }
}

@Composable
private fun MiniDatePicker(
    state: AppState,
    month: YearMonth,
    primaryDate: LocalDate,
    selectedDate: LocalDate?,
    onMonthChange: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий месяц")
            }
            Text(
                text = DateFormatters.formatMonthYear(month),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Следующий месяц")
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            DateFormatters.weekDayHeaders.forEach { d ->
                Text(
                    text = d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 10.sp,
                    color = SmenaTextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        val firstDay = month.atDay(1)
        val leadingBlanks = firstDay.dayOfWeek.value - 1
        val totalDays = month.lengthOfMonth()
        val cells = leadingBlanks + totalDays
        val rows = (cells + 6) / 7

        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c
                    val dayNum = idx - leadingBlanks + 1
                    if (dayNum in 1..totalDays) {
                        val date = month.atDay(dayNum)
                        val res = ShiftRepository.resolveDay(state, date)
                        val isPrimary = date == primaryDate
                        val isSelected = date == selectedDate
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> SmenaBlueBright
                                        isPrimary -> Color(0xFFCBD5E1)
                                        else -> res.effectiveShift.lightBgColor
                                    }
                                )
                                .clickable(enabled = !isPrimary) { onSelectDate(date) }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dayNum.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else SmenaTextPrimary
                                )
                                Text(
                                    text = res.effectiveShift.shortLabel,
                                    fontSize = 9.sp,
                                    color = if (isSelected) Color.White else res.effectiveShift.onLightColor
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
