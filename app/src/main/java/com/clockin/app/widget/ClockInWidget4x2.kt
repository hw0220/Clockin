package com.clockin.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.clockin.app.ClockInApplication
import com.clockin.app.MainActivity
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.ui.components.chineseMonthDay
import com.clockin.app.ui.components.chineseWeekday
import com.clockin.app.ui.components.formatCurrency
import com.clockin.app.ui.components.formatHm
import java.time.LocalDate
import java.time.YearMonth

class ClockInWidget4x2 : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as ClockInApplication
        val today = LocalDate.now()
        val initialSettings = app.repository.getSettingsOnce()
        val initialRecords = app.repository.getAllRecordsOnce()

        provideContent {
            val settings by app.repository.settingsFlow.collectAsState(initial = initialSettings)
            val allRecords by app.repository.allRecordsFlow.collectAsState(initial = initialRecords)

            val ym = YearMonth.from(today)
            val todayRec = allRecords.firstOrNull { it.date == today }
            val monthRecords = allRecords.filter { YearMonth.from(it.date) == ym }
            val evaluatedMonth = monthRecords.map {
                AttendanceSalaryCalculator.evaluateRecord(it, settings.shift, settings.salary, today)
            }
            val monthSalary = AttendanceSalaryCalculator.calculateSalaryEstimate(1, evaluatedMonth, settings.salary)

            val hasIn = todayRec?.clockInTime != null
            val hasOut = todayRec?.clockOutTime != null
            val buttonLabel = when {
                !hasIn -> "上班打卡"
                hasOut -> "已打卡"
                else -> "下班打卡"
            }
            val buttonColor = when {
                hasOut -> Color(0xFF059669)
                else -> Color(0xFF2563EB)
            }

            GlanceTheme {
                Widget4x2Content(
                    dateLabel = "${today.chineseMonthDay()} ${today.chineseWeekday()}",
                    shiftLabel = settings.shift.shiftName,
                    inTime = todayRec?.clockInTime.formatHm(),
                    outTime = todayRec?.clockOutTime.formatHm(),
                    buttonLabel = buttonLabel,
                    buttonColor = buttonColor,
                    otHours = AttendanceSalaryCalculator.formatHours(monthSalary.totalOtHours),
                    otPayText = formatCurrency(monthSalary.totalOtPay, settings.hideSalaryAmount)
                )
            }
        }
    }
}

@Composable
private fun Widget4x2Content(
    dateLabel: String,
    shiftLabel: String,
    inTime: String,
    outTime: String,
    buttonLabel: String,
    buttonColor: Color,
    otHours: String,
    otPayText: String
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "$dateLabel · $shiftLabel",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(GlanceModifier.height(6.dp))
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Text(
                        text = "上 $inTime",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF059669)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Spacer(GlanceModifier.width(10.dp))
                    Text(
                        text = "下 $outTime",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Box(
                modifier = GlanceModifier
                    .cornerRadius(16.dp)
                    .background(ColorProvider(buttonColor))
                    .clickable(actionRunCallback<QuickPunchAction>())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buttonLabel,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(12.dp)
                .background(GlanceTheme.colors.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "本月加班 ${otHours}h",
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 11.sp
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "预估加班费 +$otPayText",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF7C3AED)),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

class ClockInWidget4x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ClockInWidget4x2()
}
