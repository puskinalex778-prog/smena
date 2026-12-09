package com.smena.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.smena.app.MainActivity
import com.smena.app.R
import com.smena.app.data.ShiftHumor
import com.smena.app.data.ShiftRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month

class SmenaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> updateAllWidgets(context)
        }
    }

    companion object {
        private val dowShort = mapOf(
            DayOfWeek.MONDAY to "Пн",
            DayOfWeek.TUESDAY to "Вт",
            DayOfWeek.WEDNESDAY to "Ср",
            DayOfWeek.THURSDAY to "Чт",
            DayOfWeek.FRIDAY to "Пт",
            DayOfWeek.SATURDAY to "Сб",
            DayOfWeek.SUNDAY to "Вс"
        )

        private val monthShort = mapOf(
            Month.JANUARY to "янв",
            Month.FEBRUARY to "фев",
            Month.MARCH to "мар",
            Month.APRIL to "апр",
            Month.MAY to "мая",
            Month.JUNE to "июн",
            Month.JULY to "июл",
            Month.AUGUST to "авг",
            Month.SEPTEMBER to "сен",
            Month.OCTOBER to "окт",
            Month.NOVEMBER to "ноя",
            Month.DECEMBER to "дек"
        )

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SmenaWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val state = ShiftRepository.loadState(context)
            val isDark = state.darkTheme
            val today = LocalDate.now()
            val resolvedToday = ShiftRepository.resolveDay(state, today)

            val views = RemoteViews(context.packageName, R.layout.widget_smena)

            // Theme colors for widget
            val rootBgRes = if (isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg
            val pillBgRes = if (isDark) R.drawable.widget_day_pill_bg_dark else R.drawable.widget_day_pill_bg
            val secondaryTextColor = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")
            val bodyTextColor = if (isDark) Color.parseColor("#E2E8F0") else Color.parseColor("#475569")
            val dividerColor = if (isDark) Color.parseColor("#334155") else Color.parseColor("#E2E8F0")

            views.setInt(R.id.widget_root, "setBackgroundResource", rootBgRes)
            views.setInt(R.id.widget_divider, "setBackgroundColor", dividerColor)
            views.setTextColor(R.id.widget_date_label, secondaryTextColor)
            views.setTextColor(R.id.widget_humor, bodyTextColor)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            val dateStr = "Сегодня, ${today.dayOfMonth} ${monthShort[today.month] ?: ""}"
            val timeSuffix = ShiftRepository.shiftTimeFor(state, resolvedToday.effectiveShift)
                ?.let { " · $it" } ?: ""
            val titlePrefix = if (resolvedToday.isSwap) "Замена: " else ""

            views.setImageViewResource(R.id.widget_mascot, ShiftHumor.drawableFor(resolvedToday))
            views.setTextViewText(R.id.widget_date_label, "$dateStr$timeSuffix")
            views.setTextViewText(
                R.id.widget_shift_title,
                "$titlePrefix${resolvedToday.effectiveShift.title}"
            )
            views.setTextColor(
                R.id.widget_shift_title,
                resolvedToday.effectiveShift.colorHex.toInt()
            )
            views.setTextViewText(R.id.widget_humor, ShiftHumor.phraseFor(resolvedToday))

            val slots = listOf(
                Triple(R.id.widget_d1_box, R.id.widget_d1_dow, R.id.widget_d1_badge),
                Triple(R.id.widget_d2_box, R.id.widget_d2_dow, R.id.widget_d2_badge),
                Triple(R.id.widget_d3_box, R.id.widget_d3_dow, R.id.widget_d3_badge),
                Triple(R.id.widget_d4_box, R.id.widget_d4_dow, R.id.widget_d4_badge),
                Triple(R.id.widget_d5_box, R.id.widget_d5_dow, R.id.widget_d5_badge)
            )

            slots.forEachIndexed { idx, (boxId, dowId, badgeId) ->
                val d = today.plusDays((idx + 1).toLong())
                val r = ShiftRepository.resolveDay(state, d)
                val dowLabel = "${dowShort[d.dayOfWeek] ?: ""} ${d.dayOfMonth}"
                val badge = if (r.isSwap) "Зам" else if (state.calendarUseIcons) r.effectiveShift.iconEmoji else r.effectiveShift.shortLabel
                views.setInt(boxId, "setBackgroundResource", pillBgRes)
                views.setTextViewText(dowId, dowLabel)
                views.setTextColor(dowId, secondaryTextColor)
                views.setTextViewText(badgeId, badge)
                views.setTextColor(badgeId, r.effectiveShift.colorHex.toInt())
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
