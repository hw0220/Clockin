package com.clockin.app.reminder

import android.Manifest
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
import com.clockin.app.ClockInApplication
import com.clockin.app.MainActivity
import com.clockin.app.R
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as ClockInApplication
                    val settings = app.repository.getSettingsOnce()
                    ReminderScheduler.syncReminders(context, settings.reminder)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val type = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE) ?: ReminderScheduler.TYPE_MORNING
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as ClockInApplication
                val settings = app.repository.getSettingsOnce()
                if (settings.shift.isRestDay(LocalDate.now())) return@launch

                val (title, text, notifId) = if (type == ReminderScheduler.TYPE_MORNING) {
                    Triple("上班打卡提醒", "快到上班时间啦，点击一键完成今日打卡", 2001)
                } else {
                    Triple("下班打卡提醒", "已到下班时间，别忘了打下班卡哦", 2002)
                }

                ensureChannel(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    return@launch
                }

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val contentPi = PendingIntent.getActivity(
                    context,
                    notifId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(contentPi)
                    .build()

                NotificationManagerCompat.from(context).notify(notifId, notification)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "考勤打卡提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "本地定时上下班打卡提醒通知"
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "clockin_daily_reminder"
    }
}
