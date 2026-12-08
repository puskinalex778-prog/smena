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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smena.app.data.ShiftHumor
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import com.smena.app.model.ResolvedDay
import com.smena.app.model.ShiftType
import com.smena.app.ui.theme.SmenaBlue
import com.smena.app.ui.theme.SmenaBlueBright
import com.smena.app.ui.theme.SmenaTextPrimary
import com.smena.app.ui.theme.SmenaTextSecondary
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    state: AppState,
    onUpdateState: (AppState) -> Unit
) {
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    var jokeOffset by remember { mutableIntStateOf(0) }

    val resolvedToday = remember(state, today) { ShiftRepository.resolveDay(state, today) }
    val resolvedTomorrow = remember(state, today) { ShiftRepository.resolveDay(state, today.plusDays(1)) }
    val activeSchedule = remember(state) { ShiftRepository.activeSchedule(state) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Today Card
        TodayHeroCard(
            state = state,
            resolvedToday = resolvedToday,
            resolvedTomorrow = resolvedTomorrow,
            scheduleName = activeSchedule.name,
            jokeOffset = jokeOffset,
            onNextJoke = { jokeOffset++ },
            onClickToday = { selectedDay = today }
        )

        // Month Calendar Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Month navigation header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий месяц")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = DateFormatters.formatMonthYear(currentMonth),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SmenaTextPrimary
                        )
                        if (currentMonth != YearMonth.from(today)) {
                            TextButton(
                                onClick = { currentMonth = YearMonth.from(today) },
                                modifier = Modifier.height(26.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("К сегодня", fontSize = 11.sp)
                            }
                        }
                    }
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Следующий месяц")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    DateFormatters.weekDayHeaders.forEachIndexed { idx, label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (idx >= 5) Color(0xFFE11D48) else SmenaTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Calendar grid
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
                                CalendarDayCell(
                                    resolved = resolved,
                                    isToday = date == today,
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
                    text = "Нажми на любой день, чтобы поставить замену, больничный, отпуск или заметку",
                    fontSize = 11.sp,
                    color = SmenaTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Legend card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Обозначения",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = SmenaTextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShiftType.entries.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = st.lightBgColor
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
                                    text = "${st.shortLabel} — ${st.title}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = st.onLightColor
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFDBEAFE)
                    ) {
                        Text(
                            text = "⇄ — Замена смены",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = SmenaBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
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
}

@Composable
private fun TodayHeroCard(
    state: AppState,
    resolvedToday: ResolvedDay,
    resolvedTomorrow: ResolvedDay,
    scheduleName: String,
    jokeOffset: Int,
    onNextJoke: () -> Unit,
    onClickToday: () -> Unit
) {
    val shift = resolvedToday.effectiveShift
    val timeStr = ShiftRepository.shiftTimeFor(state, shift)
    val phrase = remember(resolvedToday, jokeOffset) { ShiftHumor.phraseFor(resolvedToday, jokeOffset) }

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
                            .size(94.dp)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { onNextJoke() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = phrase,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Другая шутка",
                                tint = Color(0xFFFEF08A),
                                modifier = Modifier.size(16.dp)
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
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    resolved: ResolvedDay,
    isToday: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shift = resolved.effectiveShift
    val hasNote = !resolved.override?.note.isNullOrBlank()
    val borderColor = when {
        isToday -> SmenaBlueBright
        resolved.isSwap -> Color(0xFF2563EB)
        else -> Color.Transparent
    }
    val borderWidth = if (isToday) 2.dp else if (resolved.isSwap) 1.5.dp else 0.dp

    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(shift.lightBgColor)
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
                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isToday) SmenaBlueBright else SmenaTextPrimary
                )
                if (resolved.isSwap) {
                    Text(
                        text = "⇄",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SmenaBlueBright,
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

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(shift.accentColor)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shift.shortLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}
