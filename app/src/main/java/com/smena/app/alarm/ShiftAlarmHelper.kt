package com.smena.app.alarm

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.widget.Toast
import com.smena.app.model.AppState
import com.smena.app.model.ShiftType

object ShiftAlarmHelper {

    fun defaultAlarmTimeFor(state: AppState, shiftType: ShiftType): Pair<Int, Int> {
        return if (shiftType.isNight && shiftType != ShiftType.FULL_24) {
            state.nightAlarmHour to state.nightAlarmMinute
        } else {
            state.dayAlarmHour to state.dayAlarmMinute
        }
    }

    /**
     * Создаёт одноразовый будильник без повтора в стандартном приложении «Часы» телефона.
     * EXTRA_DAYS не передаётся, поэтому будильник срабатывает ровно 1 раз.
     */
    fun createOneTimeAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        message: String
    ) {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val resolved = intent.resolveActivity(context.packageManager)
        if (resolved != null) {
            context.startActivity(intent)
        } else {
            Toast.makeText(
                context,
                "На устройстве не найдено приложение «Часы» для создания будильника",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
