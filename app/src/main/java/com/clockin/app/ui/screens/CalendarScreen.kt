package com.clockin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.DayStatus
import com.clockin.app.domain.model.EvaluatedAttendance
import com.clockin.app.ui.components.ClockInCard
import com.clockin.app.ui.components.StatusPill
import com.clockin.app.ui.components.chineseMonthDay
import com.clockin.app.ui.components.chineseWeekday
import com.clockin.app.ui.components.formatCurrency
import com.clockin.app.ui.components.formatHms
import com.clockin.app.ui.components.statusColors
import com.clockin.app.ui.theme.LocalClockInColors
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    selectedMonth: YearMonth,
    selectedDate: LocalDate,
    monthRecordsMap: Map<LocalDate, EvaluatedAttendance>,
    settings: AppSettings,
    onMonthChange: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onEditDate: (LocalDate) -> Unit
) {
    val ext = LocalClockInColors.current
    val today = LocalDate.now()
    val firstDayOfMonth = selectedMonth.atDay(1)
    val leadingBlanks = firstDayOfMonth.dayOfWeek.value - 1 // Mon=1 -> 0 blanks
    val daysInMonth = selectedMonth.lengthOfMonth()

    val selectedEval = monthRecordsMap[selectedDate]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "考勤日历",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable {
                            onMonthChange(YearMonth.from(today))
                            onSelectDate(today)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "今",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = { onMonthChange(selectedMonth.minusMonths(1)) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "上月", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${selectedMonth.year}年${selectedMonth.monthValue}月",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { onMonthChange(selectedMonth.plusMonths(1)) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "下月", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Monthly Calendar Grid Card
        ClockInCard(cornerRadius = 22.dp, contentPadding = 12.dp) {
            // Weekday headers
            val weekLabels = listOf("一", "二", "三", "四", "五", "六", "日")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekLabels.forEachIndexed { idx, lbl ->
                    Text(
                        text = lbl,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (idx >= 5) ext.amber else ext.textMuted
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            val totalCells = leadingBlanks + daysInMonth
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - leadingBlanks + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f).height(46.dp))
                            } else {
                                val date = selectedMonth.atDay(dayNum)
                                val eval = monthRecordsMap[date]
                                val isSel = date == selectedDate
                                val isToday = date == today
                                val isWeekend = AttendanceSalaryCalculator.isWeekend(date)

                                val dotColor = when (eval?.status) {
                                    DayStatus.NORMAL -> ext.green
                                    DayStatus.OVERTIME -> ext.violet
                                    DayStatus.LATE, DayStatus.EARLY_LEAVE -> ext.amber
                                    DayStatus.MISSING -> ext.red
                                    DayStatus.LEAVE -> ext.cyan
                                    else -> Color.Transparent
                                }

                                val subLabel = when {
                                    isToday -> "今天"
                                    eval?.status == DayStatus.OVERTIME -> "加班"
                                    eval?.status == DayStatus.LEAVE -> "休假"
                                    eval?.status == DayStatus.MISSING -> "漏卡"
                                    eval?.status == DayStatus.LATE -> "迟到"
                                    isWeekend -> "休"
                                    else -> ""
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                isSel -> MaterialTheme.colorScheme.primary
                                                isToday -> MaterialTheme.colorScheme.primaryContainer
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable { onSelectDate(date) }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSel -> Color.White
                                            isWeekend -> ext.textMuted
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (subLabel.isNotEmpty()) {
                                        Text(
                                            text = subLabel,
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            color = if (isSel) Color.White.copy(alpha = 0.9f) else ext.textMuted
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSel && dotColor != Color.Transparent) Color.White else dotColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = ext.cardBorder)
            Spacer(Modifier.height(8.dp))

            // Legend Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendDot("正常", ext.green)
                LegendDot("加班", ext.violet)
                LegendDot("迟到", ext.amber)
                LegendDot("漏卡", ext.red)
                LegendDot("请假", ext.cyan)
            }
        }

        // Selected Day Detail Card
        ClockInCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
            val status = selectedEval?.status
                ?: if (AttendanceSalaryCalculator.isWeekend(selectedDate)) DayStatus.REST
                else if (selectedDate.isAfter(today)) DayStatus.FUTURE
                else DayStatus.REST
            val (fg, bg) = statusColors(status)
            val badgeText = selectedEval?.statusBadge ?: status.label

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${selectedDate.chineseMonthDay()}（${selectedDate.chineseWeekday()}）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val otText = if ((selectedEval?.estimatedOvertimePay ?: 0.0) > 0.0) {
                        "预估加班费 +${formatCurrency(selectedEval!!.estimatedOvertimePay, settings.hideSalaryAmount)}（${selectedEval.effectiveOvertimeRate.label}）"
                    } else {
                        "班次：${settings.shift.shiftName} ${settings.shift.formattedRange}"
                    }
                    Text(
                        text = otText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if ((selectedEval?.estimatedOvertimePay ?: 0.0) > 0.0) ext.violet else ext.textMuted
                    )
                }
                StatusPill(text = badgeText, fgColor = fg, bgColor = bg)
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.subtleSurface)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("上班打卡", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    Text(
                        text = selectedEval?.record?.clockInTime.formatHms(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("下班打卡", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    Text(
                        text = selectedEval?.record?.clockOutTime.formatHms(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("当日有效工时", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    Text(
                        text = "${AttendanceSalaryCalculator.formatHours(selectedEval?.workHours ?: 0.0)} 小时",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedEval?.record?.note?.ifBlank { "点击右侧按钮可手动补录或添加备注" }
                        ?: "当日无打卡记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onEditDate(selectedDate) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (selectedEval == null || selectedEval.status == DayStatus.MISSING) "立即补录" else "编辑记录")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val ext = LocalClockInColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text = label, fontSize = 11.sp, color = ext.textMuted)
    }
}
