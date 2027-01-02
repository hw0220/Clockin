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
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.clockin.app.ClockInApplication
import com.clockin.app.MainActivity
import com.clockin.app.ui.components.formatHm
import java.time.LocalDate

class ClockInWidget2x1 : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ClockInApplication
        val today = LocalDate.now()
        val initialRec = app.repository.getRecordOnce(today)

        provideContent {
            val todayRec by app.repository.observeDate(today).collectAsState(initial = initialRec)
            val hasIn = todayRec?.clockInTime != null
            val hasOut = todayRec?.clockOutTime != null

            val inTimeText = todayRec?.clockInTime.formatHm()
            val outTimeText = todayRec?.clockOutTime.formatHm()
            val buttonLabel = when {
                !hasIn -> "上班"
                hasOut -> "更新"
                else -> "下班"
            }
            val accentColor = if (hasOut) Color(0xFF059669) else Color(0xFF2563EB)
            val inDotColor = if (hasIn) Color(0xFF059669) else Color(0xFFCBD5E1)
            val outDotColor = if (hasOut) Color(0xFF2563EB) else Color(0xFFCBD5E1)

            GlanceTheme {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .cornerRadius(16.dp)
                            .background(GlanceTheme.colors.surface)
                            .clickable(actionStartActivity<MainActivity>())
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(6.dp)
                                        .cornerRadius(3.dp)
                                        .background(ColorProvider(inDotColor))
                                ) {}
                                Spacer(GlanceModifier.width(4.dp))
                                Text(
                                    text = "上",
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                                Spacer(GlanceModifier.width(4.dp))
                                Text(
                                    text = inTimeText,
                                    style = TextStyle(
                                        color = if (hasIn) GlanceTheme.colors.onSurface else GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                            Spacer(GlanceModifier.height(3.dp))
                            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(6.dp)
                                        .cornerRadius(3.dp)
                                        .background(ColorProvider(outDotColor))
                                ) {}
                                Spacer(GlanceModifier.width(4.dp))
                                Text(
                                    text = "下",
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                                Spacer(GlanceModifier.width(4.dp))
                                Text(
                                    text = outTimeText,
                                    style = TextStyle(
                                        color = if (hasOut) GlanceTheme.colors.onSurface else GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(GlanceModifier.width(6.dp))

                        Box(
                            modifier = GlanceModifier
                                .height(34.dp)
                                .cornerRadius(10.dp)
                                .background(ColorProvider(accentColor))
                                .clickable(actionRunCallback<QuickPunchAction>())
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = buttonLabel,
                                style = TextStyle(
                                    color = ColorProvider(Color.White),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(GlanceModifier.height(5.dp))

                    Text(
                        text = "考勤打卡",
                        style = TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

class ClockInWidget2x1Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockInWidget2x1()
}
