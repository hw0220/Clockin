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
    val today = LocalDate.now()
    val firstDayOfMonth = selectedMonth.atDay(1)
    val leadingBlanks = firstDayOfMonth.dayOfWeek.value - 1 // Mon=1 -> 0 blanks
    val daysInMonth = selectedMonth.lengthOfMonth()

    var showMonthPicker by remember { mutableStateOf(false) }
    var selectedStatuses by remember { mutableStateOf(setOf<CalendarFilterStatus>()) }

    fun statusColor(filter: CalendarFilterStatus): Color = when (filter) {
        CalendarFilterStatus.NORMAL -> ext.green
        CalendarFilterStatus.OVERTIME -> ext.violet
        CalendarFilterStatus.LATE -> ext.amber
        CalendarFilterStatus.MISSING -> ext.red
        CalendarFilterStatus.LEAVE -> ext.cyan
    }

    fun filterForDayStatus(status: DayStatus?): CalendarFilterStatus? =
        CalendarFilterStatus.entries.firstOrNull { it.matches(status) }

    val hasStatusFilter = selectedStatuses.isNotEmpty()
    val matchedEntries = remember(selectedMonth, monthRecordsMap, selectedStatuses) {
        if (selectedStatuses.isEmpty()) {
            emptyList()
        } else {
            (1..daysInMonth).mapNotNull { day ->
                val date = selectedMonth.atDay(day)
                val eval = monthRecordsMap[date]
                val matchedFilter = filterForDayStatus(eval?.status)
                if (matchedFilter != null && matchedFilter in selectedStatuses) {
                    Triple(date, eval!!, matchedFilter)
                } else null
            }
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
                // Capsule "今天" button
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.clickable {
                        selectedStatuses = emptySet()
                        onMonthChange(YearMonth.from(today))
                        onSelectDate(today)
                    }
                ) {
                    Text(
                        text = "今天",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }

                // Clickable Year-Month Selector Capsule
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder)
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
                                .padding(horizontal = 6.dp, vertical = 6.dp)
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
                                Spacer(modifier = Modifier.weight(1f).height(48.dp))
                            } else {
                                val date = selectedMonth.atDay(dayNum)
                                val eval = monthRecordsMap[date]
                                val matchedFilter = filterForDayStatus(eval?.status)
                                val isMultiHit = hasStatusFilter && matchedFilter != null && matchedFilter in selectedStatuses
                                val isSel = !hasStatusFilter && date == selectedDate
                                val isToday = date == today
                                val isRestDay = settings.shift.isRestDay(date)

                                val dotColor = matchedFilter?.let { statusColor(it) } ?: Color.Transparent

                                val subLabel = when {
                                    isToday -> "今天"
                                    eval?.status == DayStatus.OVERTIME -> "加班"
                                    eval?.status == DayStatus.LEAVE -> "休假"
                                    eval?.status == DayStatus.MISSING -> "漏卡"
                                    eval?.status == DayStatus.LATE -> "迟到"
                                    eval?.status == DayStatus.EARLY_LEAVE -> "早退"
                                    isRestDay -> "休"
                                    else -> ""
                                }

                                val cellBg = when {
                                    isSel -> MaterialTheme.colorScheme.primary
                                    isMultiHit -> dotColor.copy(alpha = 0.20f)
                                    !hasStatusFilter && isToday -> MaterialTheme.colorScheme.primaryContainer
                                    else -> Color.Transparent
                                }
                                val cellBorderMod = if (isMultiHit) {
                                    Modifier.border(1.5.dp, dotColor, RoundedCornerShape(12.dp))
                                } else Modifier

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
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
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSel -> Color.White
                                            isMultiHit -> dotColor
                                            isRestDay -> ext.textMuted
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (subLabel.isNotEmpty()) {
                                        Text(
                                            text = subLabel,
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            color = when {
                                                isSel -> Color.White.copy(alpha = 0.9f)
                                                isMultiHit -> dotColor
                                                else -> ext.textMuted
                                            }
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

            if (hasStatusFilter) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已选 ${selectedStatuses.size} 种状态 · 共命中 ${matchedEntries.size} 天",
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
                    val count = monthRecordsMap.values.count { filter.matches(it.status) }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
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

        // Bottom Card: Multi-Select Summary OR Single Day Detail
        if (hasStatusFilter) {
            ClockInCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
                val filterTags = CalendarFilterStatus.entries
                    .filter { it in selectedStatuses }
                    .joinToString(" + ") { it.label }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "状态筛选：$filterTags",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedMonth.year}年${selectedMonth.monthValue}月 共选中 ${matchedEntries.size} 天（点击日期看详情）",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                    }
                    TextButton(onClick = { selectedStatuses = emptySet() }) {
                        Text("清空")
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (matchedEntries.isEmpty()) {
                    Text(
                        text = "本月暂无所选状态的考勤记录",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        matchedEntries.forEach { (date, _, filter) ->
                            val c = statusColor(filter)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = c.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, c.copy(alpha = 0.65f)),
                                modifier = Modifier.clickable {
                                    selectedStatuses = emptySet()
                                    onSelectDate(date)
                                }
                            ) {
                                Text(
                                    text = "${date.monthValue}/${date.dayOfMonth} · ${filter.label}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Selected Day Detail Card
            ClockInCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
                val status = selectedEval?.status
                    ?: if (settings.shift.isRestDay(selectedDate)) DayStatus.REST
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
                            text = AttendanceSalaryCalculator.formatDuration(selectedEval?.workHours ?: 0.0),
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
private fun YearMonthPickerDialog(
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
