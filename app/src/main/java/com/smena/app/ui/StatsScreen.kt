package com.smena.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smena.app.R
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import com.smena.app.model.ShiftType
import com.smena.app.ui.theme.SmenaBlueBright
import com.smena.app.ui.theme.SmenaTextPrimary
import com.smena.app.ui.theme.SmenaTextSecondary
import java.text.NumberFormat
import java.time.YearMonth
import java.util.Locale

@Composable
fun StatsScreen(
    state: AppState,
    onUpdateState: (AppState) -> Unit
) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    val stats = remember(state, month) { ShiftRepository.computeMonthStats(state, month) }
    var rateText by remember(state.ratePerShift) { mutableStateOf(state.ratePerShift.toString()) }
    var bonusText by remember(state.nightBonusPercent) { mutableStateOf(state.nightBonusPercent.toString()) }

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale("ru", "RU")) }
    val verdict = when {
        stats.vacationDays >= 7 -> "Отпускной режим! Копилка отдыхает вместе с тобой на пляже."
        stats.sickDays >= 3 -> "Главное — здоровье! Копилка подождёт, пока ты поправишься."
        stats.totalWorkShifts >= 18 -> "Ударник труда! Копилка скоро треснет от монеток!"
        stats.extraShifts >= 2 -> "Мастер подработок! Бюджет одобряет и аплодирует!"
        stats.nightShifts >= 8 -> "Повелитель ночных смен — кофе и доплата за ночь в деле!"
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
            colors = CardDefaults.cardColors(containerColor = Color.White),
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
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий месяц")
                    }
                    Text(
                        text = DateFormatters.formatMonthYear(month),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = SmenaTextPrimary
                    )
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Следующий месяц")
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
                            .size(96.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(4.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Примерно в копилку",
                            fontSize = 12.sp,
                            color = SmenaTextSecondary
                        )
                        Text(
                            text = "${numberFormat.format(stats.estimatedIncome)} ₽",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF059669)
                        )
                        Text(
                            text = "${stats.totalWorkShifts} раб. смен · ~${stats.totalHours} ч.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SmenaTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = verdict,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            color = SmenaBlueBright
                        )
                    }
                }
            }
        }

        // Breakdown grid
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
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
                    color = SmenaTextPrimary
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
                                bg = type.lightBgColor,
                                accent = type.accentColor,
                                textColor = type.onLightColor,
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
                            .background(Color(0xFFDBEAFE))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "⇄ Замен в этом месяце: ${stats.swapDays}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1E40AF)
                        )
                    }
                }
            }
        }

        // Rate settings card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Настройки копилки (ориентировочно)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = SmenaTextPrimary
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
