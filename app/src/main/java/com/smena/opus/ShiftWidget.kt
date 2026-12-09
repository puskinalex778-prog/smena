package com.smena.opus

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class ShiftWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { mgr.updateAppWidget(it, build(context)) }
        scheduleMidnight(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_MIDNIGHT || intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            updateAll(context)
        }
    }

    companion object {
        const val ACTION_MIDNIGHT = "com.smena.opus.MIDNIGHT"
        private val cellIds = intArrayOf(R.id.w_d1, R.id.w_d2, R.id.w_d3, R.id.w_d4, R.id.w_d5)

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ShiftWidget::class.java))
            ids.forEach { mgr.updateAppWidget(it, build(context)) }
            if (ids.isNotEmpty()) scheduleMidnight(context)
        }

        private fun build(context: Context): RemoteViews {
            val repo = Repo(context)
            val ru = Locale("ru")
            val today = LocalDate.now()
            val t = repo.shift(today)
            val ov = repo.override(today)
            val v = RemoteViews(context.packageName, R.layout.widget_shift)
            v.setTextViewText(R.id.w_date, today.format(DateTimeFormatter.ofPattern("d MMMM, EEEE", ru)))
            v.setTextViewText(R.id.w_shift, "${t.emoji} ${t.title}" + if (ov?.swap == true) " 🔁" else "")
            v.setTextColor(R.id.w_shift, t.color or 0xFF000000.toInt())
            v.setTextViewText(R.id.w_joke, Jokes.forDay(t, today))
            cellIds.forEachIndexed { i, id ->
                val d = today.plusDays(i + 1L)
                val s = repo.shift(d)
                val wd = d.dayOfWeek.getDisplayName(TextStyle.SHORT, ru)
                v.setTextViewText(id, "$wd ${d.dayOfMonth}\n${s.emoji}")
                v.setInt(id, "setBackgroundColor", s.color)
            }
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.w_root, open)
            return v
        }

        private fun scheduleMidnight(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(context, 1,
                Intent(context, ShiftWidget::class.java).setAction(ACTION_MIDNIGHT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 60_000
            am.set(AlarmManager.RTC, at, pi)
        }
    }
}
