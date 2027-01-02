package com.clockin.app.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.clockin.app.ClockInApplication
import com.clockin.app.ui.components.formatHm
import java.time.LocalDate
import java.time.LocalTime

class ClockInWidget2x2 : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ClockInApplication
        val today = LocalDate.now()
        val initialRec = app.repository.getRecordOnce(today)

        provideContent {
            val todayRec by app.repository.observeDate(today).collectAsState(initial = initialRec)
            val hasIn = todayRec?.clockInTime != null
            val hasOut = todayRec?.clockOutTime != null

            val actionLabel = when {
                !hasIn -> "一键上班打卡"
                hasOut -> "今日已打卡"
                else -> "一键下班打卡"
            }
            val bgColor = if (hasOut) Color(0xFF059669) else Color(0xFF2563EB)
            val displayTime = (todayRec?.clockOutTime ?: todayRec?.clockInTime ?: LocalTime.now()).formatHm()

            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(24.dp)
                        .background(ColorProvider(bgColor))
                        .clickable(actionRunCallback<QuickPunchAction>())
                        .padding(14.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "极速打卡",
                        style = TextStyle(
                            color = ColorProvider(Color.White.copy(alpha = 0.86f)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        text = displayTime,
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = actionLabel,
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        text = "上 ${todayRec?.clockInTime.formatHm()}",
                        style = TextStyle(
                            color = ColorProvider(Color.White.copy(alpha = 0.86f)),
                            fontSize = 10.sp
                        )
                    )
                }
            }
        }
    }
}

class ClockInWidget2x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockInWidget2x2()
}
