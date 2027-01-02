package com.clockin.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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

private enum class CalendarFilterStatus(val label: String) {
    NORMAL("正常"),
    OVERTIME("加班"),
    LATE("迟到"),
    MISSING("漏卡"),
    LEAVE("请假");

    fun matches(status: DayStatus?): Boolean = when (this) {
        NORMAL -> status == DayStatus.NORMAL
        OVERTIME -> status == DayStatus.OVERTIME
        LATE -> status == DayStatus.LATE || status == DayStatus.EARLY_LEAVE
        MISSING -> status == DayStatus.MISSING
        LEAVE -> status == DayStatus.LEAVE
    }
}

private fun chinaStatutoryHoliday(date: LocalDate): String? {
    // Fixed solar statutory holidays
    when (date.monthValue to date.dayOfMonth) {
        1 to 1 -> return "元旦"
        5 to 1 -> return "劳动"
        10 to 1, 10 to 2, 10 to 3 -> return "国庆"
    }
    // Lunar & solar-term statutory holidays (2025-2028)
    return when (date.toString()) {
        // 2025
        "2025-01-28" -> "除夕"
        "2025-01-29", "2025-01-30", "2025-01-31" -> "春节"
        "2025-04-04" -> "清明"
        "2025-05-31" -> "端午"
        "2025-10-06" -> "中秋"
        // 2026
        "2026-02-16" -> "除夕"
        "2026-02-17", "2026-02-18", "2026-02-19" -> "春节"
        "2026-04-05" -> "清明"
        "2026-06-19" -> "端午"
        "2026-09-25" -> "中秋"
        // 2027
        "2027-02-05" -> "除夕"
        "2027-02-06", "2027-02-07", "2027-02-08" -> "春节"
        "2027-04-05" -> "清明"
        "2027-06-09" -> "端午"
        "2027-09-15" -> "中秋"
        // 2028
        "2028-01-25" -> "除夕"
        "2028-01-26", "2028-01-27", "2028-01-28" -> "春节"
        "2028-04-04" -> "清明"
        "2028-05-28" -> "端午"
        "2028-10-03" -> "中秋"
        else -> null
    }
}

private fun dayCategoryBlocks(
    eval: EvaluatedAttendance?,
    standardHours: Double
): List<CalendarFilterStatus> {
    if (eval == null) return emptyList()
    val others = mutableListOf<CalendarFilterStatus>()
    if (eval.overtimeHours > 0.0 || eval.status == DayStatus.OVERTIME) {
        others.add(CalendarFilterStatus.OVERTIME)
    }
    if (eval.lateMinutes > 0 || eval.earlyLeaveMinutes > 0 ||
        eval.status == DayStatus.LATE || eval.status == DayStatus.EARLY_LEAVE
    ) {
        others.add(CalendarFilterStatus.LATE)
    }
    if (eval.status == DayStatus.MISSING) {
        others.add(CalendarFilterStatus.MISSING)
    }
    if (eval.leaveHours > 0.0 || eval.status == DayStatus.LEAVE) {
        others.add(CalendarFilterStatus.LEAVE)
    }
    if (others.isNotEmpty()) {
        return others.take(4)
    }
    return if (AttendanceSalaryCalculator.isPureNormalAttendance(eval, standardHours)) {
        listOf(CalendarFilterStatus.NORMAL)
    } else {
        emptyList()
    }
}

private fun dayCategoryBadges(
    eval: EvaluatedAttendance,
    standardHours: Double
): List<Pair<CalendarFilterStatus, String>> {
    val cats = dayCategoryBlocks(eval, standardHours)
    return cats.map { cat ->
        val label = when (cat) {
            CalendarFilterStatus.NORMAL -> "正常出勤"
            CalendarFilterStatus.OVERTIME -> "加班 ${AttendanceSalaryCalculator.formatDuration(eval.overtimeHours)}"
            CalendarFilterStatus.LATE -> buildList {
                if (eval.lateMinutes > 0) add("迟到 ${eval.lateMinutes}分")
                if (eval.earlyLeaveMinutes > 0) add("早退 ${eval.earlyLeaveMinutes}分")
            }.joinToString(" / ").ifEmpty { "迟到/早退" }
            CalendarFilterStatus.MISSING -> if (eval.record.clockOutTime == null) "下班漏打卡" else "上班漏打卡"
            CalendarFilterStatus.LEAVE -> "请假 ${AttendanceSalaryCalculator.formatDuration(eval.leaveHours)}"
        }
        cat to label
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    val leaveBlue = MaterialTheme.colorScheme.primary
    val leaveBlueSoft = MaterialTheme.colorScheme.primaryContainer
    val today = LocalDate.now()
    val firstDayOfMonth = selectedMonth.atDay(1)
    val leadingBlanks = firstDayOfMonth.dayOfWeek.value - 1 // Mon=1 -> 0 blanks
    val daysInMonth = selectedMonth.lengthOfMonth()
    val standardHours = settings.salary.dailyStandardHours

    var showMonthPicker by remember { mutableStateOf(false) }
    var selectedStatuses by remember { mutableStateOf(setOf<CalendarFilterStatus>()) }

    fun statusColor(filter: CalendarFilterStatus): Color = when (filter) {
        CalendarFilterStatus.NORMAL -> ext.green
        CalendarFilterStatus.OVERTIME -> ext.violet
        CalendarFilterStatus.LATE -> ext.amber
        CalendarFilterStatus.MISSING -> ext.red
        CalendarFilterStatus.LEAVE -> leaveBlue
    }

    fun statusSoftColor(filter: CalendarFilterStatus): Color = when (filter) {
        CalendarFilterStatus.NORMAL -> ext.greenSoft
        CalendarFilterStatus.OVERTIME -> ext.violetSoft
        CalendarFilterStatus.LATE -> ext.amberSoft
        CalendarFilterStatus.MISSING -> ext.redSoft
        CalendarFilterStatus.LEAVE -> leaveBlueSoft
    }

    val hasStatusFilter = selectedStatuses.isNotEmpty()
    val matchedCount = remember(selectedMonth, monthRecordsMap, selectedStatuses, standardHours) {
        if (selectedStatuses.isEmpty()) 0
        else (1..daysInMonth).count { day ->
            val cats = dayCategoryBlocks(monthRecordsMap[selectedMonth.atDay(day)], standardHours)
            cats.any { it in selectedStatuses }
        }
    }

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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Capsule "今天" button (unified 56.dp x 34.dp, clipped to pill)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .width(56.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            selectedStatuses = emptySet()
                            onMonthChange(YearMonth.from(today))
                            onSelectDate(today)
                        }
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "今天",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Clickable Year-Month Selector Capsule (unified 34.dp height)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - leadingBlanks + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f).height(54.dp))
                            } else {
                                val date = selectedMonth.atDay(dayNum)
                                val eval = monthRecordsMap[date]
                                val categories = dayCategoryBlocks(eval, standardHours)
                                val matchedCategory = if (hasStatusFilter) {
                                    categories.firstOrNull { it in selectedStatuses }
                                } else null
                                val isMultiHit = matchedCategory != null
                                val isSel = !hasStatusFilter && date == selectedDate
                                val isToday = date == today
                                val isRestDay = settings.shift.isRestDay(date)
                                val holidayName = chinaStatutoryHoliday(date)

                                val highlightColor = matchedCategory?.let { statusColor(it) } ?: MaterialTheme.colorScheme.primary

                                val cellBg = when {
                                    isSel -> MaterialTheme.colorScheme.primary
                                    isMultiHit -> highlightColor.copy(alpha = 0.20f)
                                    !hasStatusFilter && isToday -> MaterialTheme.colorScheme.primaryContainer
                                    else -> Color.Transparent
                                }
                                val cellBorderMod = when {
                                    isMultiHit -> Modifier.border(1.5.dp, highlightColor, RoundedCornerShape(12.dp))
                                    !hasStatusFilter && isToday && !isSel -> Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    else -> Modifier
                                }

                                // Uniform 3-slot layout: identical height & date-number size across all days
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .alpha(if (hasStatusFilter && !isMultiHit) 0.32f else 1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(cellBg)
                                        .then(cellBorderMod)
                                        .clickable {
                                            selectedStatuses = emptySet()
                                            onSelectDate(date)
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Slot 1: Uniform date number
                                    Box(
                                        modifier = Modifier.height(18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 14.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isSel -> Color.White
                                                isMultiHit -> highlightColor
                                                isRestDay -> ext.textMuted
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }

                                    // Slot 2: National statutory holiday ONLY
                                    Box(
                                        modifier = Modifier.height(13.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (holidayName != null) {
                                            Text(
                                                text = holidayName,
                                                fontSize = 9.sp,
                                                lineHeight = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSel) Color.White.copy(alpha = 0.95f) else ext.red,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // Slot 3: Up to 4 simultaneous 6x4dp rounded color blocks (keep true colors on frosted capsule when selected)
                                    Box(
                                        modifier = Modifier.height(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (categories.isNotEmpty()) {
                                            val pillMod = if (isSel) {
                                                Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(Color.White.copy(alpha = 0.92f))
                                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                                            } else Modifier
                                            Row(
                                                modifier = pillMod,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                categories.forEach { cat ->
                                                    Box(
                                                        modifier = Modifier
                                                            .width(6.dp)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(statusColor(cat))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = ext.cardBorder)
            Spacer(Modifier.height(8.dp))

            if (hasStatusFilter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已选 ${selectedStatuses.size} 种状态 · 共命中 ${matchedCount} 天",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "清空筛选",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedStatuses = emptySet() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // 5 Interactive Multi-Select Status Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CalendarFilterStatus.entries.forEach { filter ->
                    val active = filter in selectedStatuses
                    val color = statusColor(filter)
                    val count = monthRecordsMap.values.count { filter in dayCategoryBlocks(it, standardHours) }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                selectedStatuses = if (active) {
                                    selectedStatuses - filter
                                } else {
                                    selectedStatuses + filter
                                }
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) color.copy(alpha = 0.16f) else ext.subtleSurface,
                        border = BorderStroke(
                            width = if (active) 1.2.dp else 1.dp,
                            color = if (active) color else ext.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (active) "${filter.label}$count" else filter.label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) color else ext.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Selected Day Detail Card (always shown, with all active category badges)
        ClockInCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
            val status = selectedEval?.status
                ?: if (settings.shift.isRestDay(selectedDate)) DayStatus.REST
                else if (selectedDate.isAfter(today)) DayStatus.FUTURE
                else DayStatus.REST
            val (fg, bg) = statusColors(status)
            val fallbackBadge = selectedEval?.statusBadge ?: status.label
            val activeBadges = selectedEval?.let { dayCategoryBadges(it, standardHours) }.orEmpty()

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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
                    if (activeBadges.size <= 1) {
                        val pill = activeBadges.firstOrNull()
                        if (pill != null) {
                            StatusPill(
                                text = pill.second,
                                fgColor = statusColor(pill.first),
                                bgColor = statusSoftColor(pill.first),
                                modifier = Modifier.height(34.dp)
                            )
                        } else {
                            StatusPill(
                                text = fallbackBadge,
                                fgColor = fg,
                                bgColor = bg,
                                modifier = Modifier.height(34.dp)
                            )
                        }
                    }
                }
                if (activeBadges.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeBadges.forEach { (cat, label) ->
                            StatusPill(
                                text = label,
                                fgColor = statusColor(cat),
                                bgColor = statusSoftColor(cat),
                                modifier = Modifier.height(34.dp)
                            )
                        }
                    }
                }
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
                        text = AttendanceSalaryCalculator.formatDuration(selectedEval?.workHours ?: 0.0),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if ((selectedEval?.leaveHours ?: 0.0) > 0.0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("当日请假/调休", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        Text(
                            text = AttendanceSalaryCalculator.formatDuration(selectedEval!!.leaveHours),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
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

    if (showMonthPicker) {
        YearMonthPickerDialog(
            currentMonth = selectedMonth,
            todayMonth = YearMonth.from(today),
            onDismiss = { showMonthPicker = false },
            onConfirm = { picked ->
                showMonthPicker = false
                onMonthChange(picked)
            }
        )
    }
}

@Composable
internal fun YearMonthPickerDialog(
    currentMonth: YearMonth,
    todayMonth: YearMonth,
    onDismiss: () -> Unit,
    onConfirm: (YearMonth) -> Unit
) {
    val ext = LocalClockInColors.current
    var pickerYear by remember(currentMonth) { mutableIntStateOf(currentMonth.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "选择年月",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { pickerYear-- }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "上一年")
                        }
                        Text(
                            text = "${pickerYear}年",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { pickerYear++ }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "下一年")
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (row in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0 until 4) {
                                val m = row * 4 + col + 1
                                val ym = YearMonth.of(pickerYear, m)
                                val isSel = ym == currentMonth
                                val isThisMonth = ym == todayMonth
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onConfirm(ym) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSel -> MaterialTheme.colorScheme.primary
                                        isThisMonth -> MaterialTheme.colorScheme.primaryContainer
                                        else -> ext.subtleSurface
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSel || isThisMonth) MaterialTheme.colorScheme.primary else ext.cardBorder
                                    )
                                ) {
                                    Text(
                                        text = "${m}月",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = when {
                                            isSel -> Color.White
                                            isThisMonth -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onConfirm(todayMonth) }) {
                Text("回到本月")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
