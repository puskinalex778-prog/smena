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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smena.app.R
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import com.smena.app.model.SchedulePreset
import com.smena.app.model.ShiftType
import com.smena.app.ui.theme.LocalSmenaColors
import com.smena.app.ui.theme.SmenaBlueBright
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreen(
    state: AppState,
    onUpdateState: (AppState) -> Unit
) {
    val colors = LocalSmenaColors.current
    val activeSchedule = remember(state) { ShiftRepository.activeSchedule(state) }
    val allSchedules = remember(state) { ShiftRepository.allSchedules(state) }
    val today = remember { LocalDate.now() }
    val anchor = remember(state.anchorDateIso) {
        runCatching { LocalDate.parse(state.anchorDateIso) }.getOrElse { today }
    }
    val todayCycleIdx = remember(activeSchedule, anchor, today) {
        if (activeSchedule.pattern.isEmpty()) 0
        else {
            val size = activeSchedule.pattern.size.toLong()
            val diff = ChronoUnit.DAYS.between(anchor, today)
            (((diff % size) + size) % size).toInt()
        }
    }

    // Custom builder state
    var customName by remember { mutableStateOf("") }
    val customPattern = remember {
        mutableStateListOf(ShiftType.DAY, ShiftType.NIGHT, ShiftType.SLEEP_OFF, ShiftType.DAY_OFF)
    }

    var dayTime by remember(state.dayShiftTime) { mutableStateOf(state.dayShiftTime) }
    var nightTime by remember(state.nightShiftTime) { mutableStateOf(state.nightShiftTime) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active cycle sync card: "What shift is TODAY?"
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ill_hero_scrubber),
                        contentDescription = null,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(3.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Синхронизация с сегодня",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Нажми, какой день цикла приходится на сегодня (${DateFormatters.formatDayShort(today)}):",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeSchedule.pattern.forEachIndexed { idx, st ->
                        val isCurrent = idx == todayCycleIdx
                        FilterChip(
                            selected = isCurrent,
                            onClick = {
                                val newAnchor = today.minusDays(idx.toLong())
                                onUpdateState(state.copy(anchorDateIso = newAnchor.toString()))
                            },
                            label = {
                                Text(
                                    text = "${idx + 1}. ${st.title}",
                                    fontSize = 12.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = st.accentColor,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Preset & saved schedules list
        Text(
            text = "Готовые и сохранённые графики",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        allSchedules.forEach { preset ->
            val isSelected = preset.id == activeSchedule.id
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        if (colors.isDark) Color(0xFF1E3A8A) else Color(0xFFEFF6FF)
                    } else colors.card
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSelected) Modifier.border(2.dp, SmenaBlueBright, RoundedCornerShape(18.dp))
                        else Modifier
                    )
                    .clickable {
                        onUpdateState(state.copy(activeScheduleId = preset.id))
                    }
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = preset.description,
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                        if (preset.isCustom) {
                            IconButton(
                                onClick = {
                                    val remaining = state.customSchedules.filterNot { it.id == preset.id }
                                    val nextActive = if (state.activeScheduleId == preset.id) {
                                        "preset_dnov"
                                    } else {
                                        state.activeScheduleId
                                    }
                                    onUpdateState(
                                        state.copy(
                                            activeScheduleId = nextActive,
                                            customSchedules = remaining
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Удалить график",
                                    tint = Color(0xFFE11D48)
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Выбран",
                                tint = SmenaBlueBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        preset.pattern.forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = st.lightBgColor
                            ) {
                                Text(
                                    text = st.shortLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = st.onLightColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Schedule Builder
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Конструктор своего графика",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Собери любую последовательность цикла (до 28 дней) — как душе угодно!",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Название графика") },
                    placeholder = { Text("Например: Мой хитрый 2-1-2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Нажми, чтобы добавить день в цикл:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShiftType.patternTypes.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = st.lightBgColor,
                            modifier = Modifier.clickable {
                                if (customPattern.size < 28) {
                                    customPattern.add(st)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = st.onLightColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = st.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = st.onLightColor
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Твой цикл (${customPattern.size} дн.):",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    if (customPattern.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { customPattern.clear() },
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Очистить", fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (customPattern.isEmpty()) {
                    Text(
                        text = "Пока пусто — нажми на кнопки выше, чтобы собрать цикл.",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customPattern.forEachIndexed { idx, st ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = st.accentColor,
                                modifier = Modifier.clickable { customPattern.removeAt(idx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}:${st.shortLabel}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Удалить",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    enabled = customPattern.size >= 2,
                    onClick = {
                        val patternCopy = customPattern.toList()
                        val autoTitle = patternCopy.joinToString("-") { it.shortLabel }
                        val finalName = customName.trim().ifEmpty { "Свой график ($autoTitle)" }
                        val newPreset = SchedulePreset(
                            id = "custom_${System.currentTimeMillis()}",
                            name = finalName,
                            description = "Свой цикл (${patternCopy.size} дн.): $autoTitle",
                            pattern = patternCopy,
                            isCustom = true
                        )
                        onUpdateState(
                            state.copy(
                                activeScheduleId = newPreset.id,
                                customSchedules = state.customSchedules + newPreset
                            )
                        )
                        customName = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Сохранить и включить график", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Partner schedule comparison card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "График напарника / сравнение",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Показывать второй график на календаре",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = state.partnerEnabled,
                        onCheckedChange = { onUpdateState(state.copy(partnerEnabled = it)) }
                    )
                }

                if (state.partnerEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.partnerName,
                        onValueChange = { onUpdateState(state.copy(partnerName = it)) },
                        label = { Text("Имя (напарник / супруга / друг)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "График напарника:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        allSchedules.forEach { preset ->
                            FilterChip(
                                selected = state.partnerScheduleId == preset.id,
                                onClick = { onUpdateState(state.copy(partnerScheduleId = preset.id)) },
                                label = { Text(preset.name, fontSize = 11.sp) }
                            )
                        }
                    }

                    val pSchedule = remember(state) { ShiftRepository.partnerSchedule(state) }
                    val pAnchor = remember(state.partnerAnchorDateIso) {
                        runCatching { LocalDate.parse(state.partnerAnchorDateIso) }.getOrElse { today }
                    }
                    val pTodayIdx = remember(pSchedule, pAnchor, today) {
                        if (pSchedule.pattern.isEmpty()) 0
                        else {
                            val size = pSchedule.pattern.size.toLong()
                            val diff = ChronoUnit.DAYS.between(pAnchor, today)
                            (((diff % size) + size) % size).toInt()
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Какая смена у ${state.partnerName} сегодня?",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        pSchedule.pattern.forEachIndexed { idx, st ->
                            val isCurrent = idx == pTodayIdx
                            FilterChip(
                                selected = isCurrent,
                                onClick = {
                                    val newAnchor = today.minusDays(idx.toLong())
                                    onUpdateState(state.copy(partnerAnchorDateIso = newAnchor.toString()))
                                },
                                label = {
                                    Text("${idx + 1}. ${st.title}", fontSize = 11.sp)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = st.accentColor,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // Shift hours settings
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.card),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Время смен (для карточки и виджета)",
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
                        value = dayTime,
                        onValueChange = {
                            dayTime = it
                            onUpdateState(state.copy(dayShiftTime = it))
                        },
                        label = { Text("День") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nightTime,
                        onValueChange = {
                            nightTime = it
                            onUpdateState(state.copy(nightShiftTime = it))
                        },
                        label = { Text("Ночь") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
