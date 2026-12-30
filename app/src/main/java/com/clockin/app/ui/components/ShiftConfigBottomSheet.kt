package com.clockin.app.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.domain.model.TimeRange
import com.clockin.app.ui.theme.LocalClockInColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftConfigBottomSheet(
    current: ShiftConfig,
    onDismiss: () -> Unit,
    onSave: (ShiftConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val ext = LocalClockInColors.current

    var shiftName by remember(current) { mutableStateOf(current.shiftName) }
    var startHour by remember(current) { mutableStateOf(current.startHour) }
    var startMin by remember(current) { mutableStateOf(current.startMinute) }
    var endHour by remember(current) { mutableStateOf(current.endHour) }
    var endMin by remember(current) { mutableStateOf(current.endMinute) }
    val restPeriods = remember(current) {
        mutableStateListOf<TimeRange>().apply { addAll(current.restPeriods) }
    }
    var flexMins by remember(current) { mutableStateOf(current.flexibleLateMinutes.toString()) }
    var otThreshold by remember(current) { mutableStateOf(current.overtimeThresholdMinutes.toString()) }

    val shiftStartTotal = startHour * 60 + startMin
    val shiftEndTotal = endHour * 60 + endMin
    val hasInvalidShift = shiftEndTotal <= shiftStartTotal
    val hasInvalidRest = restPeriods.any { !it.isValid }
    val mergedRest = ShiftConfig.mergeValidRanges(restPeriods)
    val totalRestMinutes = mergedRest.sumOf { it.second - it.first }
    val restInsideShift = if (!hasInvalidShift) {
        AttendanceSalaryCalculator.overlapMinutes(shiftStartTotal, shiftEndTotal, mergedRest)
    } else 0
    val netShiftHours = if (!hasInvalidShift) {
        ((shiftEndTotal - shiftStartTotal - restInsideShift).coerceAtLeast(0)) / 60.0
    } else 0.0

    fun pickTime(initH: Int, initM: Int, onPicked: (Int, Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h, m) }, initH, initM, true).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "上下班班次与规则设置",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = shiftName,
                onValueChange = { shiftName = it },
                label = { Text("班次名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TimePickCard(
                    label = "上班时间",
                    timeText = "%02d:%02d".format(startHour, startMin),
                    modifier = Modifier.weight(1f),
                    onClick = { pickTime(startHour, startMin) { h, m -> startHour = h; startMin = m } }
                )
                TimePickCard(
                    label = "下班时间",
                    timeText = "%02d:%02d".format(endHour, endMin),
                    modifier = Modifier.weight(1f),
                    onClick = { pickTime(endHour, endMin) { h, m -> endHour = h; endMin = m } }
                )
            }

            if (hasInvalidShift) {
                Text(
                    text = "下班时间需晚于上班时间",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.red
                )
            }

            // Multiple Rest Time Periods Section
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "休息时间",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = "共 ${totalRestMinutes} 分钟",
                                fgColor = MaterialTheme.colorScheme.primary,
                                bgColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.clickable {
                                val nextDefault = when (restPeriods.size) {
                                    0 -> TimeRange(12, 0, 13, 0)
                                    1 -> TimeRange(18, 0, 18, 30)
                                    else -> TimeRange(15, 0, 15, 15)
                                }
                                restPeriods.add(nextDefault)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "添加时间段",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "添加时间段",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (restPeriods.isEmpty()) {
                        Text(
                            text = "暂无休息时间段（计算工时时将不扣除休息时长）",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        restPeriods.forEachIndexed { index, range ->
                            TimeRangeEditorRow(
                                index = index,
                                range = range,
                                onPickStart = {
                                    pickTime(range.startHour, range.startMinute) { h, m ->
                                        restPeriods[index] = range.copy(startHour = h, startMinute = m)
                                    }
                                },
                                onPickEnd = {
                                    pickTime(range.endHour.coerceAtMost(23), range.endMinute) { h, m ->
                                        restPeriods[index] = range.copy(endHour = h, endMinute = m)
                                    }
                                },
                                onDelete = { restPeriods.removeAt(index) }
                            )
                        }
                    }

                    if (hasInvalidRest) {
                        Text(
                            text = "存在结束时间早于或等于开始时间的休息段，请修正后再保存。",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.red
                        )
                    } else if (!hasInvalidShift) {
                        Text(
                            text = "班次跨度 %.1fh − 班内休息 %.1fh = 标准净工时 %.1fh".format(
                                (shiftEndTotal - shiftStartTotal) / 60.0,
                                restInsideShift / 60.0,
                                netShiftHours
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = flexMins,
                    onValueChange = { flexMins = it },
                    label = { Text("弹性免迟到(分)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = otThreshold,
                    onValueChange = { otThreshold = it },
                    label = { Text("加班起算(分)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("取消")
                }
                Button(
                    onClick = {
                        onSave(
                            current.copy(
                                shiftName = shiftName.ifBlank { "标准班" },
                                startHour = startHour.coerceIn(0, 23),
                                startMinute = startMin.coerceIn(0, 59),
                                endHour = endHour.coerceIn(0, 23),
                                endMinute = endMin.coerceIn(0, 59),
                                restPeriods = restPeriods.toList(),
                                flexibleLateMinutes = (flexMins.toIntOrNull() ?: 15).coerceIn(0, 120),
                                overtimeThresholdMinutes = (otThreshold.toIntOrNull() ?: 30).coerceIn(0, 180)
                            )
                        )
                    },
                    enabled = !hasInvalidShift && !hasInvalidRest,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("保存班次")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
internal fun TimePickCard(
    label: String,
    timeText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalClockInColors.current
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun TimeRangeEditorRow(
    index: Int,
    range: TimeRange,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalClockInColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "段${index + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = ext.subtleSurface,
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onPickStart)
        ) {
            Text(
                text = range.formattedStart,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
        Text(text = "至", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = ext.subtleSurface,
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onPickEnd)
        ) {
            Text(
                text = range.formattedEnd,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
        Text(
            text = if (range.isValid) "${range.durationMinutes}分" else "无效",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (range.isValid) FontWeight.Medium else FontWeight.Bold,
            color = if (range.isValid) ext.textMuted else ext.red
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "删除时间段",
                tint = ext.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
