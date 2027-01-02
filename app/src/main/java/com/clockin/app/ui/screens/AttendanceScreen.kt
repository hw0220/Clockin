package com.clockin.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
    val currentMonth = YearMonth.now()
    var activeFilter by remember { mutableStateOf(AttendanceFilter.ALL) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var expandedDate by remember(selectedMonth, activeFilter) { mutableStateOf<LocalDate?>(null) }

    val filtered = remember(monthRecords, activeFilter) {
        when (activeFilter) {
            AttendanceFilter.ALL -> monthRecords
            AttendanceFilter.OVERTIME -> monthRecords.filter { it.overtimeHours > 0.0 || it.status == DayStatus.OVERTIME }
            AttendanceFilter.ABNORMAL -> monthRecords.filter {
                it.status == DayStatus.LATE || it.status == DayStatus.EARLY_LEAVE ||
                    it.status == DayStatus.MISSING || it.lateMinutes > 0 || it.earlyLeaveMinutes > 0
            }
            AttendanceFilter.LEAVE -> monthRecords.filter { it.status == DayStatus.LEAVE || it.leaveHours > 0.0 }
        }
    }

    val abnormalCount = monthSummary.lateCount + monthSummary.earlyLeaveCount + monthSummary.missingCount

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fixed Sticky Top Section: Header + KPI Summary + 4 Filters
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header + 本月 + Clickable Month Picker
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .width(56.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onMonthChange(currentMonth) }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "本月",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                IconButton(
                                    onClick = { onMonthChange(selectedMonth.minusMonths(1)) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "上月", modifier = Modifier.size(18.dp))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { showMonthPicker = true }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${selectedMonth.year}年${selectedMonth.monthValue}月",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "选择月份",
                                        modifier = Modifier.size(16.dp),
                                        tint = ext.textMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onMonthChange(selectedMonth.plusMonths(1)) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "下月", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // 4-KPI Summary Card
                ClockInCard(contentPadding = 12.dp) {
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
                            value = AttendanceSalaryCalculator.formatDuration(monthSummary.totalOvertimeHours),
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

                // 4 Filter Pills (正常 removed, clipped to pill shape without square corners)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendanceFilter.entries.forEach { filter ->
                        val active = activeFilter == filter
                        val suffix = when (filter) {
                            AttendanceFilter.ABNORMAL -> if (abnormalCount > 0) " ($abnormalCount)" else ""
                            else -> ""
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { activeFilter = filter },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else ext.cardBorder
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${filter.label}$suffix",
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ext.cardBorder, thickness = 1.dp)

            // Independently Scrollable Compact Collapsible Records List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                        val isExpanded = expandedDate == item.record.date
                        CompactAttendanceRecordCard(
                            evaluated = item,
                            hideSalary = settings.hideSalaryAmount,
                            expanded = isExpanded,
                            onToggleExpand = {
                                expandedDate = if (isExpanded) null else item.record.date
                            },
                            onEdit = { onEditDate(item.record.date) }
                        )
                    }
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

    if (showMonthPicker) {
        YearMonthPickerDialog(
            currentMonth = selectedMonth,
            todayMonth = currentMonth,
            onDismiss = { showMonthPicker = false },
            onConfirm = { picked ->
                showMonthPicker = false
                onMonthChange(picked)
            }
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
            fontWeight = FontWeight.ExtraBold,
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
private fun CompactAttendanceRecordCard(
    evaluated: EvaluatedAttendance,
    hideSalary: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit
) {
    val ext = LocalClockInColors.current
    val (badgeFg, badgeBg) = statusColors(evaluated.status)
    val inStr = evaluated.record.clockInTime.formatHm()
    val outStr = evaluated.record.clockOutTime.formatHm()
    val workStr = AttendanceSalaryCalculator.formatDuration(evaluated.workHours)

    ClockInCard(
        cornerRadius = 16.dp,
        contentPadding = 0.dp
    ) {
        // Collapsed Summary Row (always visible, click to toggle expand/collapse)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = evaluated.record.date.chineseMonthDay(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = evaluated.record.date.chineseWeekday(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
                Text(
                    text = "$inStr - $outStr · $workStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusPill(
                    text = evaluated.statusBadge,
                    fgColor = badgeFg,
                    bgColor = badgeBg,
                    modifier = Modifier.height(34.dp)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = ext.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Expanded Details (Accordion)
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.subtleSurface.copy(alpha = 0.65f))
            ) {
                HorizontalDivider(color = ext.cardBorder)
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("上班打卡", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            Text(inStr, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("下班打卡", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            Text(outStr, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("当日工时", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            Text(
                                workStr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (evaluated.record.note.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("备注", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = evaluated.record.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (evaluated.estimatedOvertimePay > 0.0) {
                            StatusPill(
                                text = "加班费 +${formatCurrency(evaluated.estimatedOvertimePay, hideSalary)}",
                                fgColor = ext.violet,
                                bgColor = ext.violetSoft
                            )
                        } else {
                            Text(
                                text = evaluated.record.recordType.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textMuted
                            )
                        }
                        Button(
                            onClick = onEdit,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                text = if (evaluated.status == DayStatus.MISSING) "立即补录" else "编辑记录",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
