package com.smena.app.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.smena.app.MainActivity
import com.smena.app.R
import com.smena.app.data.ShiftHumor
import com.smena.app.data.ShiftRepository
import com.smena.app.model.AppState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object ShiftReminderScheduler {
    const val CHANNEL_ID = "smena_reminders"
    private const val REQUEST_CODE = 4201
    const val EXTRA_DATE_ISO = "extra_date_iso"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Напоминания о сменах",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Напоминает о предстоящей смене заранее"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun reschedule(context: Context, state: AppState) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, null)
        alarmManager.cancel(pendingIntent)

        if (!state.reminderEnabled) return

        val now = LocalDateTime.now()
        val today = LocalDate.now()

        for (offset in 0L..14L) {
            val date = today.plusDays(offset)
            val resolved = ShiftRepository.resolveDay(state, date)
            if (resolved.effectiveShift.isWork) {
                val startTime = ShiftRepository.parseShiftStartTime(state, resolved.effectiveShift)
                val shiftStart = LocalDateTime.of(date, startTime)
                val triggerAt = shiftStart.minusMinutes(state.reminderMinutesBefore.toLong().coerceAtLeast(15L))
                if (triggerAt.isAfter(now.plusMinutes(1))) {
                    val millis = triggerAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val pi = buildPendingIntent(context, date.toString())
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
                    break
                }
            }
        }
    }

    private fun buildPendingIntent(context: Context, dateIso: String?): PendingIntent {
        val intent = Intent(context, ShiftReminderReceiver::class.java).apply {
            if (dateIso != null) putExtra(EXTRA_DATE_ISO, dateIso)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ShiftReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val state = ShiftRepository.loadState(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ShiftReminderScheduler.reschedule(context, state)
            return
        }

        if (!state.reminderEnabled) return

        val dateIso = intent.getStringExtra(ShiftReminderScheduler.EXTRA_DATE_ISO)
        val date = dateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        val resolved = ShiftRepository.resolveDay(state, date)

        if (resolved.effectiveShift.isWork) {
            ShiftReminderScheduler.ensureChannel(context)
            val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }

            if (canNotify) {
                val timeStr = ShiftRepository.shiftTimeFor(state, resolved.effectiveShift) ?: ""
                val title = "Скоро ${resolved.effectiveShift.title.lowercase()} ${if (timeStr.isNotEmpty()) "($timeStr)" else ""}"
                val body = ShiftHumor.phraseFor(resolved)

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val contentPi = PendingIntent.getActivity(
                    context,
                    1,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, ShiftReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(contentPi)
                    .setAutoCancel(true)
                    .build()

                NotificationManagerCompat.from(context).notify(date.dayOfYear + 100, notification)
            }
        }

        // Schedule next upcoming shift reminder
        ShiftReminderScheduler.reschedule(context, state)
    }
}
