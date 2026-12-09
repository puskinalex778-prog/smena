package com.smena.opus

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

/** Типы дней. code — буква для записи графика. */
enum class ShiftType(
    val code: Char,
    val title: String,
    val emoji: String,
    val color: Int,
    val hours: Int,
    val isWork: Boolean,
) {
    DAY('Д', "День", "☀️", 0xFFFFB300.toInt(), 12, true),
    NIGHT('Н', "Ночь", "🌙", 0xFF3949AB.toInt(), 12, true),
    FULL('С', "Сутки", "🔥", 0xFF8E24AA.toInt(), 24, true),
    EVENING('Е', "Вечер", "🌆", 0xFFF4511E.toInt(), 8, true),
    WORK8('Р', "Рабочий (8ч)", "💼", 0xFF6D4C41.toInt(), 8, true),
    SLEEP('О', "Отсыпной", "😴", 0xFF26A69A.toInt(), 0, false),
    OFF('В', "Выходной", "🎉", 0xFF90A4AE.toInt(), 0, false),
    SICK('Б', "Больничный", "🤒", 0xFFE53935.toInt(), 0, false),
    VACATION('Т', "Отпуск", "🏖️", 0xFF43A047.toInt(), 0, false),
    OTGUL('Г', "Отгул", "🛋️", 0xFFFB8C00.toInt(), 0, false);

    companion object {
        fun byCode(c: Char): ShiftType? = values().firstOrNull { it.code == c.uppercaseChar() }
        val patternTypes = listOf(DAY, NIGHT, FULL, EVENING, WORK8, SLEEP, OFF)
        val workTypes = listOf(DAY, NIGHT, FULL, EVENING, WORK8)
    }
}

/** Ручная отметка на конкретный день. swap = день связан с заменой. */
data class DayOverride(val type: ShiftType, val swap: Boolean = false, val note: String = "")

data class Preset(val name: String, val pattern: String, val comment: String)

val PRESETS = listOf(
    Preset("День, ночь, отсыпной, выходной", "ДНОВ", "Классика жанра"),
    Preset("Ночь, ночь, отсыпной, выходной", "ННОВ", "Для истинных сов"),
    Preset("День, ночь, отсыпной, 2 выходных", "ДНОВВ", "Почти курорт"),
    Preset("2 дня, 2 ночи, 4 выходных", "ДДННОВВВ", "Четыре дня свободы!"),
    Preset("2 через 2 (дневные)", "ДДВВ", "Баланс как в йоге"),
    Preset("2 через 2 (ночные)", "ННВВ", "Вампирский график"),
    Preset("Сутки через трое", "СВВВ", "Один раз — и как на войне"),
    Preset("Сутки через двое", "СВВ", "Хардкор-режим"),
    Preset("5/2 пятидневка", "РРРРРВВ", "Как у нормальных людей"),
)

class Repo(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("smena", Context.MODE_PRIVATE)

    var pattern: String
        get() = prefs.getString("pattern", "ДНОВ")!!
        set(v) = prefs.edit().putString("pattern", v).apply()

    var startDate: LocalDate
        get() = LocalDate.ofEpochDay(prefs.getLong("start", LocalDate.now().toEpochDay()))
        set(v) = prefs.edit().putLong("start", v.toEpochDay()).apply()

    var configured: Boolean
        get() = prefs.getBoolean("configured", false)
        set(v) = prefs.edit().putBoolean("configured", v).apply()

    var userName: String
        get() = prefs.getString("name", "")!!
        set(v) = prefs.edit().putString("name", v).apply()

    private fun loadOverrides(): JSONObject = JSONObject(prefs.getString("overrides", "{}")!!)

    fun override(date: LocalDate): DayOverride? {
        val o = loadOverrides().optJSONObject(date.toEpochDay().toString()) ?: return null
        val t = ShiftType.byCode(o.optString("t", "В")[0]) ?: return null
        return DayOverride(t, o.optBoolean("s"), o.optString("n"))
    }

    fun setOverride(date: LocalDate, ov: DayOverride?) {
        val all = loadOverrides()
        val key = date.toEpochDay().toString()
        if (ov == null) all.remove(key) else all.put(key, JSONObject().apply {
            put("t", ov.type.code.toString()); put("s", ov.swap); put("n", ov.note)
        })
        prefs.edit().putString("overrides", all.toString()).apply()
    }

    fun clearAllOverrides() = prefs.edit().putString("overrides", "{}").apply()

    fun patternShift(date: LocalDate): ShiftType {
        val p = pattern.mapNotNull { ShiftType.byCode(it) }.ifEmpty { listOf(ShiftType.OFF) }
        val diff = date.toEpochDay() - startDate.toEpochDay()
        val idx = Math.floorMod(diff, p.size.toLong()).toInt()
        return p[idx]
    }

    fun shift(date: LocalDate): ShiftType = override(date)?.type ?: patternShift(date)
}

fun cleanPattern(raw: String): String =
    raw.uppercase().replace('D', 'Д').replace('N', 'Н').replace('O', 'О').replace('B', 'В')
        .filter { c -> ShiftType.patternTypes.any { it.code == c } }
