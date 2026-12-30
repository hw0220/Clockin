package com.clockin.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.clockin.app.domain.model.ReminderConfig
import java.util.Calendar

object ReminderScheduler {
    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    const val TYPE_MORNING = "morning"
    const val TYPE_EVENING = "evening"

    private const val REQ_MORNING = 1001
    private const val REQ_EVENING = 1002

    fun syncReminders(context: Context, config: ReminderConfig) {
        if (config.morningEnabled) {
            scheduleDaily(context, REQ_MORNING, TYPE_MORNING, config.morningHour, config.morningMinute)
        } else {
            cancel(context, REQ_MORNING, TYPE_MORNING)
        }

        if (config.eveningEnabled) {
            scheduleDaily(context, REQ_EVENING, TYPE_EVENING, config.eveningHour, config.eveningMinute)
        } else {
            cancel(context, REQ_EVENING, TYPE_EVENING)
        }
    }

    private fun scheduleDaily(
        context: Context,
        requestCode: Int,
        type: String,
        hour: Int,
        minute: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    private fun cancel(context: Context, requestCode: Int, type: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}
