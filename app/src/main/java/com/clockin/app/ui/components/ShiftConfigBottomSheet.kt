package com.clockin.app.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
    val ext = LocalClockInColors.current

    var shiftName by remember(current) { mutableStateOf(current.shiftName) }
    var startDigits by remember(current) { mutableStateOf(toFourDigits(current.startHour, current.startMinute)) }
    var endDigits by remember(current) { mutableStateOf(toFourDigits(current.endHour, current.endMinute)) }
    val restRanges = remember(current) {
        mutableStateListOf<EditableTimeRange>().apply {
            addAll(current.restPeriods.map { EditableTimeRange.from(it) })
        }
    }
    var flexMins by remember(current) { mutableStateOf(current.flexibleLateMinutes.toString()) }
    var otThreshold by remember(current) { mutableStateOf(current.overtimeThresholdMinutes.toString()) }

    val parsedStart = parseFourDigitTime(startDigits)
    val parsedEnd = parseFourDigitTime(endDigits)
    val shiftStartTotal = parsedStart?.let { it.first * 60 + it.second }
    val shiftEndTotal = parsedEnd?.let { it.first * 60 + it.second }
    val hasInvalidShiftTime = parsedStart == null || parsedEnd == null
    val hasInvalidShiftOrder = shiftStartTotal != null && shiftEndTotal != null && shiftEndTotal <= shiftStartTotal
    val parsedRestPeriods = restRanges.mapNotNull { it.toTimeRangeOrNull() }
    val hasInvalidRest = restRanges.any { !it.isValid }
    val mergedRest = ShiftConfig.mergeValidRanges(parsedRestPeriods)
    val totalRestMinutes = mergedRest.sumOf { it.second - it.first }
    val restInsideShift = if (shiftStartTotal != null && shiftEndTotal != null && shiftEndTotal > shiftStartTotal) {
        AttendanceSalaryCalculator.overlapMinutes(shiftStartTotal, shiftEndTotal, mergedRest)
    } else 0
    val netShiftHours = if (shiftStartTotal != null && shiftEndTotal != null && shiftEndTotal > shiftStartTotal) {
        ((shiftEndTotal - shiftStartTotal - restInsideShift).coerceAtLeast(0)) / 60.0
    } else 0.0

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
                FourDigitTimeField(
                    label = "上班时间 (4位数字)",
                    digits = startDigits,
                    onDigitsChange = { startDigits = it },
                    placeholder = "如 0900",
                    modifier = Modifier.weight(1f)
                )
                FourDigitTimeField(
                    label = "下班时间 (4位数字)",
                    digits = endDigits,
                    onDigitsChange = { endDigits = it },
                    placeholder = "如 1800",
                    modifier = Modifier.weight(1f)
                )
            }

            if (hasInvalidShiftTime) {
                Text(
                    text = "请输入有效 4 位时间数字（小时 00–23，分钟 00–59），例如 0900、1800",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.red
                )
            } else if (hasInvalidShiftOrder) {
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
                                val nextDefault = when (restRanges.size) {
                                    0 -> TimeRange(12, 0, 13, 0)
                                    1 -> TimeRange(18, 0, 18, 30)
                                    else -> TimeRange(15, 0, 15, 15)
                                }
                                restRanges.add(EditableTimeRange.from(nextDefault))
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

                    if (restRanges.isEmpty()) {
                        Text(
                            text = "暂无休息时间段（计算工时时将不扣除休息时长）",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        restRanges.forEachIndexed { index, item ->
                            FourDigitTimeRangeRow(
                                index = index,
                                item = item,
                                onStartChange = { restRanges[index] = item.copy(startDigits = it) },
                                onEndChange = { restRanges[index] = item.copy(endDigits = it) },
                                onDelete = { restRanges.removeAt(index) }
                            )
                        }
                    }

                    if (hasInvalidRest) {
                        Text(
                            text = "存在格式无效或结束时间早于开始时间的休息段，请修正后再保存。",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.red
                        )
                    } else if (!hasInvalidShiftTime && !hasInvalidShiftOrder && shiftStartTotal != null && shiftEndTotal != null) {
                        Text(
                            text = "班次跨度 ${AttendanceSalaryCalculator.formatDuration((shiftEndTotal - shiftStartTotal) / 60.0)} − 班内休息 ${AttendanceSalaryCalculator.formatDuration(restInsideShift / 60.0)} = 标准净工时 ${AttendanceSalaryCalculator.formatDuration(netShiftHours)}",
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
                    label = { Text("弹性免迟到(分, 0=不免)") },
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
                        val s = parsedStart ?: return@Button
                        val e = parsedEnd ?: return@Button
                        onSave(
                            current.copy(
                                shiftName = shiftName.ifBlank { "标准班" },
                                startHour = s.first,
                                startMinute = s.second,
                                endHour = e.first,
                                endMinute = e.second,
                                restPeriods = parsedRestPeriods,
                                flexibleLateMinutes = (flexMins.toIntOrNull() ?: 0).coerceIn(0, 120),
                                overtimeThresholdMinutes = (otThreshold.toIntOrNull() ?: 30).coerceIn(0, 180)
                            )
                        )
                    },
                    enabled = !hasInvalidShiftTime && !hasInvalidShiftOrder && !hasInvalidRest,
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
