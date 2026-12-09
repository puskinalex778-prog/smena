package com.smena.app.data

import android.content.Context
import com.smena.app.alarm.ShiftReminderScheduler
import com.smena.app.model.AdvanceEntry
import com.smena.app.model.AppState
import com.smena.app.model.BuiltInSchedules
import com.smena.app.model.DayOverride
import com.smena.app.model.MonthStats
import com.smena.app.model.ResolvedDay
import com.smena.app.model.SchedulePreset
import com.smena.app.model.ShiftType
import com.smena.app.model.SwapRole
import com.smena.app.widget.SmenaWidgetProvider
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

object ShiftRepository {
    private const val PREFS_NAME = "smena_prefs"
    private const val KEY_STATE = "app_state_json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadState(context: Context): AppState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STATE, null) ?: return AppState()
        return runCatching { json.decodeFromString<AppState>(raw) }.getOrElse { AppState() }
    }

    fun saveState(context: Context, state: AppState) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_STATE, json.encodeToString(state)).apply()
        SmenaWidgetProvider.updateAllWidgets(context)
        ShiftReminderScheduler.reschedule(context, state)
    }

    fun allSchedules(state: AppState): List<SchedulePreset> =
        BuiltInSchedules.all + state.customSchedules

    fun activeSchedule(state: AppState): SchedulePreset =
        allSchedules(state).firstOrNull { it.id == state.activeScheduleId }
            ?: BuiltInSchedules.all.first()

    fun partnerSchedule(state: AppState): SchedulePreset =
        allSchedules(state).firstOrNull { it.id == state.partnerScheduleId }
            ?: BuiltInSchedules.all.first()

    fun partnerShiftFor(state: AppState, date: LocalDate): ShiftType? {
        if (!state.partnerEnabled) return null
        val schedule = partnerSchedule(state)
        if (schedule.pattern.isEmpty()) return ShiftType.DAY_OFF
        val anchor = runCatching { LocalDate.parse(state.partnerAnchorDateIso) }.getOrElse { LocalDate.now() }
        val diff = ChronoUnit.DAYS.between(anchor, date)
        val size = schedule.pattern.size.toLong()
        val index = (((diff % size) + size) % size).toInt()
        return schedule.pattern[index]
    }

    fun baseShiftFor(state: AppState, date: LocalDate): ShiftType {
        val schedule = activeSchedule(state)
        if (schedule.pattern.isEmpty()) return ShiftType.DAY_OFF
        val anchor = runCatching { LocalDate.parse(state.anchorDateIso) }.getOrElse { LocalDate.now() }
        val diff = ChronoUnit.DAYS.between(anchor, date)
        val size = schedule.pattern.size.toLong()
        val index = (((diff % size) + size) % size).toInt()
        return schedule.pattern[index]
    }

    fun resolveDay(state: AppState, date: LocalDate): ResolvedDay {
        val base = baseShiftFor(state, date)
        val override = state.overrides[date.toString()]
        return ResolvedDay(
            date = date,
            baseShift = base,
            effectiveShift = override?.shiftType ?: base,
            override = override
        )
    }

    fun shiftTimeFor(state: AppState, type: ShiftType): String? = when (type) {
        ShiftType.DAY, ShiftType.EXTRA -> state.dayShiftTime
        ShiftType.NIGHT -> state.nightShiftTime
        ShiftType.FULL_24 -> state.full24ShiftTime
        else -> null
    }

    fun parseShiftStartTime(state: AppState, type: ShiftType): LocalTime {
        val raw = shiftTimeFor(state, type)?.substringBefore("–")?.substringBefore("-")?.trim()
        return runCatching { LocalTime.parse(raw) }.getOrElse {
            if (type.isNight && type != ShiftType.FULL_24) LocalTime.of(20, 0) else LocalTime.of(8, 0)
        }
    }

    fun findNearestRest(state: AppState, from: LocalDate = LocalDate.now()): Pair<Long, ResolvedDay>? {
        for (offset in 0L..60L) {
            val d = from.plusDays(offset)
            val r = resolveDay(state, d)
            if (!r.effectiveShift.isWork) {
                return offset to r
            }
        }
        return null
    }

    fun findNextVacation(state: AppState, from: LocalDate = LocalDate.now()): Pair<Long, LocalDate>? {
        for (offset in 0L..365L) {
            val d = from.plusDays(offset)
            val r = resolveDay(state, d)
            if (r.effectiveShift == ShiftType.VACATION) {
                return offset to d
            }
        }
        return null
    }

    fun applySingleOverride(
        state: AppState,
        date: LocalDate,
        shiftType: ShiftType,
        note: String = ""
    ): AppState {
        val updated = state.overrides.toMutableMap()
        val iso = date.toString()
        updated[iso] = DayOverride(
            dateIso = iso,
            shiftType = shiftType,
            swapRole = SwapRole.NONE,
            note = note.trim()
        )
        return state.copy(overrides = updated)
    }

    fun applyRangeOverride(
        state: AppState,
        startDate: LocalDate,
        endDate: LocalDate,
        shiftType: ShiftType,
        note: String = ""
    ): AppState {
        val from = if (!startDate.isAfter(endDate)) startDate else endDate
        val to = if (!startDate.isAfter(endDate)) endDate else startDate
        val updated = state.overrides.toMutableMap()
        var current = from
        var safety = 0
        while (!current.isAfter(to) && safety < 180) {
            val iso = current.toString()
            updated[iso] = DayOverride(
                dateIso = iso,
                shiftType = shiftType,
                swapRole = SwapRole.NONE,
                note = note.trim()
            )
            current = current.plusDays(1)
            safety++
        }
        return state.copy(overrides = updated)
    }

    fun applySwap(
        state: AppState,
        primaryDate: LocalDate,
        primaryNewShift: ShiftType,
        swapRole: SwapRole,
        partnerName: String,
        linkedDate: LocalDate?,
        linkedNewShift: ShiftType?,
        note: String
    ): AppState {
        val updated = state.overrides.toMutableMap()
        val primaryIso = primaryDate.toString()
        val linkedIso = linkedDate?.takeIf { it != primaryDate }?.toString()

        updated[primaryIso] = DayOverride(
            dateIso = primaryIso,
            shiftType = primaryNewShift,
            swapRole = swapRole,
            swapPartnerName = partnerName.trim(),
            swapLinkedDateIso = linkedIso,
            note = note.trim()
        )

        if (linkedDate != null && linkedDate != primaryDate && linkedNewShift != null) {
            val reverseRole = when (swapRole) {
                SwapRole.COVERING_FOR_COLLEAGUE -> SwapRole.COVERED_BY_COLLEAGUE
                SwapRole.COVERED_BY_COLLEAGUE -> SwapRole.COVERING_FOR_COLLEAGUE
                SwapRole.NONE -> SwapRole.NONE
            }
            updated[linkedDate.toString()] = DayOverride(
                dateIso = linkedDate.toString(),
                shiftType = linkedNewShift,
                swapRole = reverseRole,
                swapPartnerName = partnerName.trim(),
                swapLinkedDateIso = primaryIso,
                note = note.trim()
            )
        }
        return state.copy(overrides = updated)
    }

    fun clearOverride(state: AppState, date: LocalDate, clearLinked: Boolean = true): AppState {
        val updated = state.overrides.toMutableMap()
        val existing = updated.remove(date.toString())
        if (clearLinked && existing?.swapLinkedDateIso != null) {
            val linked = updated[existing.swapLinkedDateIso]
            if (linked?.swapLinkedDateIso == date.toString()) {
                updated.remove(existing.swapLinkedDateIso)
            }
        }
        return state.copy(overrides = updated)
    }

    fun addAdvance(state: AppState, month: YearMonth, amount: Int, note: String): AppState {
        if (amount <= 0) return state
        val entry = AdvanceEntry(
            id = "adv_${System.currentTimeMillis()}",
            monthIso = month.toString(),
            dateIso = LocalDate.now().toString(),
            amount = amount,
            note = note.trim().ifEmpty { "Аванс" }
        )
        return state.copy(advances = state.advances + entry)
    }

    fun removeAdvance(state: AppState, id: String): AppState =
        state.copy(advances = state.advances.filterNot { it.id == id })

    fun computeMonthStats(state: AppState, month: YearMonth): MonthStats {
        var dayShifts = 0
        var nightShifts = 0
        var full24Shifts = 0
        var extraShifts = 0
        var sleepOff = 0
        var dayOff = 0
        var vacation = 0
        var sick = 0
        var timeOff = 0
        var swaps = 0
        var hours = 0
        var income = 0.0

        val rate = state.ratePerShift.toDouble()
        val nightMult = 1.0 + (state.nightBonusPercent.coerceIn(0, 100) / 100.0)

        for (dayOfMonth in 1..month.lengthOfMonth()) {
            val resolved = resolveDay(state, month.atDay(dayOfMonth))
            if (resolved.isSwap) swaps++
            when (resolved.effectiveShift) {
                ShiftType.DAY -> {
                    dayShifts++
                    hours += ShiftType.DAY.defaultHours
                    income += rate
                }
                ShiftType.NIGHT -> {
                    nightShifts++
                    hours += ShiftType.NIGHT.defaultHours
                    income += rate * nightMult
                }
                ShiftType.FULL_24 -> {
                    full24Shifts++
                    hours += ShiftType.FULL_24.defaultHours
                    income += rate * (1.0 + nightMult)
                }
                ShiftType.EXTRA -> {
                    extraShifts++
                    hours += ShiftType.EXTRA.defaultHours
                    income += rate * 1.5
                }
                ShiftType.SLEEP_OFF -> sleepOff++
                ShiftType.DAY_OFF -> dayOff++
                ShiftType.VACATION -> vacation++
                ShiftType.SICK -> sick++
                ShiftType.TIME_OFF -> timeOff++
            }
        }

        val monthKey = month.toString()
        val advSum = state.advances.filter { it.monthIso == monthKey }.sumOf { it.amount }

        return MonthStats(
            dayShifts = dayShifts,
            nightShifts = nightShifts,
            full24Shifts = full24Shifts,
            extraShifts = extraShifts,
            sleepOffDays = sleepOff,
            dayOffDays = dayOff,
            vacationDays = vacation,
            sickDays = sick,
            timeOffDays = timeOff,
            swapDays = swaps,
            totalWorkShifts = dayShifts + nightShifts + full24Shifts + extraShifts,
            totalHours = hours,
            estimatedIncome = income.toInt(),
            advancesTotal = advSum
        )
    }

    fun computeYearStats(state: AppState, year: Int): List<Pair<YearMonth, MonthStats>> =
        (1..12).map { m ->
            val ym = YearMonth.of(year, m)
            ym to computeMonthStats(state, ym)
        }
}
