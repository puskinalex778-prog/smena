package com.smena.app.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class ShiftType(
    val title: String,
    val shortLabel: String,
    val iconEmoji: String,
    val isWork: Boolean,
    val isNight: Boolean,
    val defaultHours: Int,
    val colorHex: Long,
    val lightBgHex: Long,
    val darkBgHex: Long,
    val textColorHex: Long,
    val darkTextColorHex: Long
) {
    DAY(
        title = "Дневная смена",
        shortLabel = "Д",
        iconEmoji = "☀️",
        isWork = true,
        isNight = false,
        defaultHours = 12,
        colorHex = 0xFFD97706,
        lightBgHex = 0xFFFDE68A,
        darkBgHex = 0xFF78350F,
        textColorHex = 0xFF78350F,
        darkTextColorHex = 0xFFFEF3C7
    ),
    NIGHT(
        title = "Ночная смена",
        shortLabel = "Н",
        iconEmoji = "🌙",
        isWork = true,
        isNight = true,
        defaultHours = 12,
        colorHex = 0xFF4338CA,
        lightBgHex = 0xFFC7D2FE,
        darkBgHex = 0xFF312E81,
        textColorHex = 0xFF1E1B4B,
        darkTextColorHex = 0xFFE0E7FF
    ),
    FULL_24(
        title = "Сутки",
        shortLabel = "С",
        iconEmoji = "⏰",
        isWork = true,
        isNight = true,
        defaultHours = 24,
        colorHex = 0xFFEA580C,
        lightBgHex = 0xFFFED7AA,
        darkBgHex = 0xFF7C2D12,
        textColorHex = 0xFF7C2D12,
        darkTextColorHex = 0xFFFFEDD5
    ),
    SLEEP_OFF(
        title = "Отсыпной",
        shortLabel = "О",
        iconEmoji = "Zzz",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF64748B,
        lightBgHex = 0xFFF1F5F9,
        darkBgHex = 0xFF1E293B,
        textColorHex = 0xFF475569,
        darkTextColorHex = 0xFF94A3B8
    ),
    DAY_OFF(
        title = "Выходной",
        shortLabel = "В",
        iconEmoji = "🛋️",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF10B981,
        lightBgHex = 0xFFECFDF5,
        darkBgHex = 0xFF064E3B,
        textColorHex = 0xFF047857,
        darkTextColorHex = 0xFF6EE7B7
    ),
    VACATION(
        title = "Отпуск",
        shortLabel = "Отп",
        iconEmoji = "🏖️",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF0891B2,
        lightBgHex = 0xFFECFEFF,
        darkBgHex = 0xFF164E63,
        textColorHex = 0xFF0E7490,
        darkTextColorHex = 0xFF67E8F9
    ),
    SICK(
        title = "Больничный",
        shortLabel = "Бол",
        iconEmoji = "🤒",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFFE11D48,
        lightBgHex = 0xFFFFF1F2,
        darkBgHex = 0xFF881337,
        textColorHex = 0xFFBE123C,
        darkTextColorHex = 0xFFFDA4AF
    ),
    EXTRA(
        title = "Подработка",
        shortLabel = "+",
        iconEmoji = "💰",
        isWork = true,
        isNight = false,
        defaultHours = 12,
        colorHex = 0xFFCA8A04,
        lightBgHex = 0xFFFEF08A,
        darkBgHex = 0xFF713F12,
        textColorHex = 0xFF713F12,
        darkTextColorHex = 0xFFFEF08A
    ),
    TIME_OFF(
        title = "Отгул",
        shortLabel = "Отг",
        iconEmoji = "☕",
        isWork = false,
        isNight = false,
        defaultHours = 0,
        colorHex = 0xFF3B82F6,
        lightBgHex = 0xFFEFF6FF,
        darkBgHex = 0xFF1E3A8A,
        textColorHex = 0xFF1D4ED8,
        darkTextColorHex = 0xFF93C5FD
    );

    val accentColor: Color get() = Color(colorHex)
    val lightBgColor: Color get() = Color(lightBgHex)
    val darkBgColor: Color get() = Color(darkBgHex)
    val onLightColor: Color get() = Color(textColorHex)
    val onDarkColor: Color get() = Color(darkTextColorHex)

    fun bgColor(isDark: Boolean): Color = if (isDark) darkBgColor else lightBgColor
    fun fgColor(isDark: Boolean): Color = if (isDark) onDarkColor else onLightColor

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
data class AdvanceEntry(
    val id: String,
    val monthIso: String, // YYYY-MM
    val dateIso: String,
    val amount: Int,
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
    val nightBonusPercent: Int = 20,
    val advances: List<AdvanceEntry> = emptyList(),
    val calendarUseIcons: Boolean = true,
    val darkTheme: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderMinutesBefore: Int = 60,
    val dayAlarmHour: Int = 6,
    val dayAlarmMinute: Int = 30,
    val nightAlarmHour: Int = 18,
    val nightAlarmMinute: Int = 30,
    val piggyPinCode: String? = null,
    val partnerEnabled: Boolean = false,
    val partnerName: String = "Напарник",
    val partnerScheduleId: String = "preset_dnov",
    val partnerAnchorDateIso: String = LocalDate.now().plusDays(1).toString()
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
    val estimatedIncome: Int = 0,
    val advancesTotal: Int = 0
) {
    val remainingIncome: Int get() = (estimatedIncome - advancesTotal).coerceAtLeast(0)
}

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
