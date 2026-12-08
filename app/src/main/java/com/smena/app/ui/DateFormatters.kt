package com.smena.app.ui

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

object DateFormatters {
    val weekDayHeaders = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    private val monthNominative = mapOf(
        Month.JANUARY to "Январь",
        Month.FEBRUARY to "Февраль",
        Month.MARCH to "Март",
        Month.APRIL to "Апрель",
        Month.MAY to "Май",
        Month.JUNE to "Июнь",
        Month.JULY to "Июль",
        Month.AUGUST to "Август",
        Month.SEPTEMBER to "Сентябрь",
        Month.OCTOBER to "Октябрь",
        Month.NOVEMBER to "Ноябрь",
        Month.DECEMBER to "Декабрь"
    )

    private val monthGenitive = mapOf(
        Month.JANUARY to "января",
        Month.FEBRUARY to "февраля",
        Month.MARCH to "марта",
        Month.APRIL to "апреля",
        Month.MAY to "мая",
        Month.JUNE to "июня",
        Month.JULY to "июля",
        Month.AUGUST to "августа",
        Month.SEPTEMBER to "сентября",
        Month.OCTOBER to "октября",
        Month.NOVEMBER to "ноября",
        Month.DECEMBER to "декабря"
    )

    private val dowShort = mapOf(
        DayOfWeek.MONDAY to "Пн",
        DayOfWeek.TUESDAY to "Вт",
        DayOfWeek.WEDNESDAY to "Ср",
        DayOfWeek.THURSDAY to "Чт",
        DayOfWeek.FRIDAY to "Пт",
        DayOfWeek.SATURDAY to "Сб",
        DayOfWeek.SUNDAY to "Вс"
    )

    fun formatMonthYear(ym: YearMonth): String =
        "${monthNominative[ym.month] ?: ""} ${ym.year}"

    fun formatDayFull(date: LocalDate): String =
        "${date.dayOfMonth} ${monthGenitive[date.month] ?: ""}, ${dowShort[date.dayOfWeek] ?: ""}"

    fun formatDayShort(date: LocalDate): String =
        "${date.dayOfMonth} ${monthGenitive[date.month]?.take(3) ?: ""}"
}
