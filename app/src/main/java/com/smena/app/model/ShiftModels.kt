package com.smena.app.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class ShiftType(
    val title: String,
    val shortLabel: String,
    val isWork: Boolean,
    val isNight: Boolean,
    val defaultHours: Int,
    val colorHex: Long,
    val lightBgHex: Long,
    val textColorHex: Long
) {
    DAY(
        title = "Дневная смена",
        shortLabel = "Д",
        isWork = true,
        isNight = false,
        defaultHours = 12,
        colorHex = 0xFFF59E0B,
        lightBgHex = 0xFFFEF3C7,
        textColorHex = 0xFF92400E
    ),
    NIGHT(
        title = "Ночная смена",
        shortLabel = "Н",
        isWork = true,
        isNight = true,
        defaultHours = 12,
        colorHex = 0xFF4338CA,
        lightBgHex = 0xFFE0E7FF,
        textColorHex = 0xFF312E81
    ),
    FULL_24(
        title = "Сутки",
        shortLabel = "С",
        isWork = true,
        isNight = true,
        defaultHours = 24,
        colorHex = 0xFFEA580C,
        lightBgHex = 0xFFFFEDD5,
        textColorHex = 0xFF9A3412
    ),
    SLEEP_OFF(
        title = "Отсыпной",
        shortLabel = "О",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF64748B,
        lightBgHex = 0xFFE2E8F0,
        textColorHex = 0xFF334155
    ),
    DAY_OFF(
        title = "Выходной",
        shortLabel = "В",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF10B981,
        lightBgHex = 0xFFD1FAE5,
        textColorHex = 0xFF065F46
    ),
    VACATION(
        title = "Отпуск",
        shortLabel = "Отп",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF06B6D4,
        lightBgHex = 0xFFCFFAFE,
        textColorHex = 0xFF155E75
    ),
    SICK(
        title = "Больничный",
        shortLabel = "Бол",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFFE11D48,
        lightBgHex = 0xFFFFE4E6,
        textColorHex = 0xFF9F1239
    ),
    EXTRA(
        title = "Подработка",
        shortLabel = "+",
        isWork = true,
        isNight = false,
        defaultHours = 12,
        colorHex = 0xFFD97706,
        lightBgHex = 0xFFFEF08A,
        textColorHex = 0xFF713F12
    ),
    TIME_OFF(
        title = "Отгул",
        shortLabel = "Отг",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF3B82F6,
        lightBgHex = 0xFFDBEAFE,
        textColorHex = 0xFF1E40AF
    );

    val accentColor: Color get() = Color(colorHex)
    val lightBgColor: Color get() = Color(lightBgHex)
    val onLightColor: Color get() = Color(textColorHex)

    companion object {
        val patternTypes = listOf(DAY, NIGHT, FULL_24, SLEEP_OFF, DAY_OFF)
    }
}

@Serializable
data class SchedulePreset(
    val id: String,
    val name: String,
    val description: String,
    val pattern: List<ShiftType>,
    val isCustom: Boolean = false
)

@Serializable
enum class SwapRole(val title: String) {
    NONE("Без замены"),
    COVERING_FOR_COLLEAGUE("Выхожу за коллегу"),
    COVERED_BY_COLLEAGUE("Меня подменяют")
}

@Serializable
data class DayOverride(
    val dateIso: String,
    val shiftType: ShiftType,
    val swapRole: SwapRole = SwapRole.NONE,
    val swapPartnerName: String = "",
    val swapLinkedDateIso: String? = null,
    val note: String = ""
)

@Serializable
data class AppState(
    val activeScheduleId: String = "preset_dnov",
    val anchorDateIso: String = LocalDate.now().toString(),
    val customSchedules: List<SchedulePreset> = emptyList(),
    val overrides: Map<String, DayOverride> = emptyMap(),
    val dayShiftTime: String = "08:00–20:00",
    val nightShiftTime: String = "20:00–08:00",
    val full24ShiftTime: String = "08:00–08:00",
    val ratePerShift: Int = 3500,
    val nightBonusPercent: Int = 20
)

data class ResolvedDay(
    val date: LocalDate,
    val baseShift: ShiftType,
    val effectiveShift: ShiftType,
    val override: DayOverride?
) {
    val isOverridden: Boolean get() = override != null
    val isSwap: Boolean get() = override != null && override.swapRole != SwapRole.NONE
}

data class MonthStats(
    val dayShifts: Int = 0,
    val nightShifts: Int = 0,
    val full24Shifts: Int = 0,
    val extraShifts: Int = 0,
    val sleepOffDays: Int = 0,
    val dayOffDays: Int = 0,
    val vacationDays: Int = 0,
    val sickDays: Int = 0,
    val timeOffDays: Int = 0,
    val swapDays: Int = 0,
    val totalWorkShifts: Int = 0,
    val totalHours: Int = 0,
    val estimatedIncome: Int = 0
)

object BuiltInSchedules {
    val all: List<SchedulePreset> = listOf(
        SchedulePreset(
            id = "preset_dnov",
            name = "День · Ночь · Отсыпной · Выходной",
            description = "Классика 4-дневного цикла: Д-Н-О-В",
            pattern = listOf(ShiftType.DAY, ShiftType.NIGHT, ShiftType.SLEEP_OFF, ShiftType.DAY_OFF)
        ),
        SchedulePreset(
            id = "preset_nnov",
            name = "Ночь · Ночь · Отсыпной · Выходной",
            description = "Для ночных сов: Н-Н-О-В",
            pattern = listOf(ShiftType.NIGHT, ShiftType.NIGHT, ShiftType.SLEEP_OFF, ShiftType.DAY_OFF)
        ),
        SchedulePreset(
            id = "preset_2_2_day",
            name = "2 через 2 (День)",
            description = "Две дневные, два выходных: Д-Д-В-В",
            pattern = listOf(ShiftType.DAY, ShiftType.DAY, ShiftType.DAY_OFF, ShiftType.DAY_OFF)
        ),
        SchedulePreset(
            id = "preset_2_2_night",
            name = "2 через 2 (Ночь)",
            description = "Две ночные, два выходных: Н-Н-В-В",
            pattern = listOf(ShiftType.NIGHT, ShiftType.NIGHT, ShiftType.DAY_OFF, ShiftType.DAY_OFF)
        ),
        SchedulePreset(
            id = "preset_1_3",
            name = "Сутки через трое",
            description = "Сутки на посту, потом свобода: С-О-В-В",
            pattern = listOf(ShiftType.FULL_24, ShiftType.SLEEP_OFF, ShiftType.DAY_OFF, ShiftType.DAY_OFF)
        ),
        SchedulePreset(
            id = "preset_3_3",
            name = "3 через 3 (День)",
            description = "Три рабочих, три выходных: Д-Д-Д-В-В-В",
            pattern = listOf(
                ShiftType.DAY, ShiftType.DAY, ShiftType.DAY,
                ShiftType.DAY_OFF, ShiftType.DAY_OFF, ShiftType.DAY_OFF
            )
        ),
        SchedulePreset(
            id = "preset_5_2",
            name = "Пятидневка 5/2",
            description = "С понедельника по пятницу, сб-вс отдых",
            pattern = listOf(
                ShiftType.DAY, ShiftType.DAY, ShiftType.DAY, ShiftType.DAY, ShiftType.DAY,
                ShiftType.DAY_OFF, ShiftType.DAY_OFF
            )
        )
    )
}
