package com.clockin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.DayStatus
import com.clockin.app.domain.model.EvaluatedAttendance
import com.clockin.app.domain.model.PeriodStatsSummary
import com.clockin.app.domain.model.SalaryEstimate
import com.clockin.app.ui.components.ClockInCard
import com.clockin.app.ui.components.StatusPill
import com.clockin.app.ui.components.chineseMonthDay
import com.clockin.app.ui.components.chineseWeekday
import com.clockin.app.ui.components.formatCurrency
import com.clockin.app.ui.components.formatHm
import com.clockin.app.ui.components.statusColors
import com.clockin.app.ui.theme.LocalClockInColors
import java.time.LocalDate
import java.time.YearMonth

private enum class AttendanceFilter(val label: String) {
    ALL("全部"),
    OVERTIME("加班"),
    ABNORMAL("异常"),
    NORMAL("正常"),
    LEAVE("请假")
}

@Composable
fun AttendanceScreen(
    selectedMonth: YearMonth,
    monthRecords: List<EvaluatedAttendance>,
    monthSummary: PeriodStatsSummary,
    monthSalary: SalaryEstimate,
    settings: AppSettings,
    onMonthChange: (YearMonth) -> Unit,
    onEditDate: (LocalDate) -> Unit
) {
    val ext = LocalClockInColors.current
    var activeFilter by remember { mutableStateOf(AttendanceFilter.ALL) }

    val filtered = remember(monthRecords, activeFilter) {
        when (activeFilter) {
            AttendanceFilter.ALL -> monthRecords
            AttendanceFilter.OVERTIME -> monthRecords.filter { it.overtimeHours > 0.0 || it.status == DayStatus.OVERTIME }
            AttendanceFilter.ABNORMAL -> monthRecords.filter {
                it.status == DayStatus.LATE || it.status == DayStatus.EARLY_LEAVE || it.status == DayStatus.MISSING
            }
            AttendanceFilter.NORMAL -> monthRecords.filter { it.status == DayStatus.NORMAL }
            AttendanceFilter.LEAVE -> monthRecords.filter { it.status == DayStatus.LEAVE }
        }
    }

    val abnormalCount = monthSummary.lateCount + monthSummary.earlyLeaveCount + monthSummary.missingCount

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Month Switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "考勤记录",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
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

            // 4-KPI Summary Card
            item {
                ClockInCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        KpiMetricItem(
                            value = "${monthSummary.attendedDays}天",
                            label = "已出勤",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricItem(
                            value = "${AttendanceSalaryCalculator.formatHours(monthSummary.totalOvertimeHours)}h",
                            label = "加班",
                            color = ext.violet,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricItem(
                            value = "${abnormalCount}次",
                            label = "异常",
                            color = if (abnormalCount > 0) ext.red else ext.green,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricItem(
                            value = formatCurrency(monthSalary.totalOtPay, settings.hideSalaryAmount),
                            label = "加班费",
                            color = ext.green,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendanceFilter.entries.forEach { filter ->
                        val suffix = when (filter) {
                            AttendanceFilter.ABNORMAL -> if (abnormalCount > 0) " ($abnormalCount)" else ""
                            else -> ""
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text("${filter.label}$suffix") }
                        )
                    }
                }
            }

            // Empty State
            if (filtered.isEmpty()) {
                item {
                    ClockInCard(contentPadding = 28.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("暂无匹配的本地考勤记录", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "可点击右下角「补录 / 记加班」，或在「其他」中一键加载演示数据",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.record.date.toString() }) { item ->
                    AttendanceRecordCard(
                        evaluated = item,
                        hideSalary = settings.hideSalaryAmount,
                        onEdit = { onEditDate(item.record.date) }
                    )
                }
            }
        }

        // Extended FAB
        ExtendedFloatingActionButton(
            onClick = { onEditDate(LocalDate.now()) },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("补录 / 记加班", fontWeight = FontWeight.Bold) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }
}

@Composable
private fun KpiMetricItem(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalClockInColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted
        )
    }
}

@Composable
private fun AttendanceRecordCard(
    evaluated: EvaluatedAttendance,
    hideSalary: Boolean,
    onEdit: () -> Unit
) {
    val ext = LocalClockInColors.current
    val (fg, bg) = statusColors(evaluated.status)
    val rec = evaluated.record
    val isAbnormal = evaluated.status == DayStatus.MISSING ||
        evaluated.status == DayStatus.LATE ||
        evaluated.status == DayStatus.EARLY_LEAVE

    ClockInCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = rec.date.chineseMonthDay(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${rec.date.chineseWeekday()} · ${rec.recordType.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
            }
            StatusPill(text = evaluated.statusBadge, fgColor = fg, bgColor = bg)
        }

        Spacer(Modifier.height(10.dp))

        // Time Details Box
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ext.subtleSurface)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(ext.green))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "上班 ${rec.clockInTime.formatHm()}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (rec.note.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = rec.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val outDot = if (evaluated.status == DayStatus.MISSING) ext.red else MaterialTheme.colorScheme.primary
                Box(Modifier.size(7.dp).clip(CircleShape).background(outDot))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "下班 ${rec.clockOutTime.formatHm()}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (evaluated.status == DayStatus.MISSING) ext.red else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "当日工时：${AttendanceSalaryCalculator.formatHours(evaluated.workHours)}h",
                style = MaterialTheme.typography.bodySmall,
                color = ext.textMuted
            )
            when {
                evaluated.estimatedOvertimePay > 0.0 -> {
                    StatusPill(
                        text = "加班费 +${formatCurrency(evaluated.estimatedOvertimePay, hideSalary)}",
                        fgColor = ext.violet,
                        bgColor = ext.violetSoft
                    )
                }
                isAbnormal -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ext.redSoft)
                            .clickable(onClick = onEdit)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (evaluated.status == DayStatus.MISSING) "立即补录" else "手动修正",
                            color = ext.red,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    Text(
                        text = "点击编辑",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
            }
        }
    }
}
