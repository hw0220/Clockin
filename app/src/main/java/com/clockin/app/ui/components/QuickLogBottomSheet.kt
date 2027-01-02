package com.clockin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.RecordType
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickLogBottomSheet(
    targetDate: LocalDate,
    existingRecord: AttendanceRecord?,
    ignore51Enabled: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (AttendanceRecord) -> Unit,
    onDelete: ((LocalDate) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unifiedFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.primary
    )
    val visibleRecordTypes = if (ignore51Enabled) {
        listOf(RecordType.WORK)
    } else {
        RecordType.entries
    }
    val visibleOvertimeRates = if (ignore51Enabled) {
        listOf(OvertimeRateType.NONE)
    } else {
        OvertimeRateType.entries
    }

    var recordType by remember(existingRecord, ignore51Enabled) {
        val initial = existingRecord?.recordType ?: RecordType.WORK
        mutableStateOf(if (ignore51Enabled) RecordType.WORK else initial)
    }
    var inTimeDigits by remember(existingRecord) {
        mutableStateOf(existingRecord?.clockInTime?.toFourDigits() ?: "0900")
    }
    var outTimeDigits by remember(existingRecord) {
        mutableStateOf(existingRecord?.clockOutTime?.toFourDigits() ?: "1800")
    }
    var overtimeHoursText by remember(existingRecord) {
        mutableStateOf(
            if ((existingRecord?.manualOvertimeHours ?: 0.0) > 0.0) {
                existingRecord!!.manualOvertimeHours.toString()
            } else ""
        )
    }
    var leaveHoursText by remember(existingRecord) {
        val isExistingLeave = existingRecord?.recordType == RecordType.PAID_LEAVE ||
            existingRecord?.recordType == RecordType.UNPAID_LEAVE
        mutableStateOf(
            when {
                (existingRecord?.leaveHours ?: 0.0) > 0.0 -> {
                    val lh = existingRecord!!.leaveHours
                    if (lh % 1.0 == 0.0) lh.toInt().toString() else lh.toString()
                }
                isExistingLeave -> "8"
                else -> ""
            }
        )
    }
    var overtimeRateType by remember(existingRecord, ignore51Enabled) {
        val initial = existingRecord?.overtimeRateType ?: OvertimeRateType.NONE
        mutableStateOf(if (ignore51Enabled) OvertimeRateType.NONE else initial)
    }
    var note by remember(existingRecord) {
        mutableStateOf(existingRecord?.note ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "本地补录 / 考勤编辑",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${targetDate}（${targetDate.chineseWeekday()}）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (existingRecord != null && onDelete != null) {
                    TextButton(onClick = { onDelete(targetDate) }) {
                        Text("删除记录", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Record Type Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("记录类型", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleRecordTypes.forEach { type ->
                        FilterChip(
                            selected = recordType == type,
                            onClick = {
                                val wasLeave = recordType == RecordType.PAID_LEAVE || recordType == RecordType.UNPAID_LEAVE
                                val nextIsLeave = type == RecordType.PAID_LEAVE || type == RecordType.UNPAID_LEAVE
                                recordType = type
                                if (type == RecordType.OVERTIME_ONLY && overtimeRateType == OvertimeRateType.NONE) {
                                    overtimeRateType = OvertimeRateType.WEEKEND
                                }
                                if (nextIsLeave && leaveHoursText.isBlank()) {
                                    leaveHoursText = "8"
                                } else if (wasLeave && !nextIsLeave && (existingRecord?.leaveHours ?: 0.0) <= 0.0) {
                                    leaveHoursText = ""
                                }
                            },
                            label = { Text(type.label) }
                        )
                    }
                }
            }

            // Leave Hours input (shown for PAID_LEAVE and UNPAID_LEAVE)
            if (recordType == RecordType.PAID_LEAVE || recordType == RecordType.UNPAID_LEAVE) {
                AlwaysFloatingOutlinedField(
                    value = leaveHoursText,
                    onValueChange = { leaveHoursText = it },
                    label = "请假/调休时长（小时，默认 8）",
                    placeholder = "如 8 或 4",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Punch Times (shown for WORK and OVERTIME_ONLY)
            if (recordType == RecordType.WORK || recordType == RecordType.OVERTIME_ONLY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FourDigitTimeField(
                        label = "上班时间 (4位数字)",
                        digits = inTimeDigits,
                        onDigitsChange = { inTimeDigits = it },
                        placeholder = "如 0856",
                        allowBlank = true,
                        colors = unifiedFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    FourDigitTimeField(
                        label = "下班时间 (4位数字)",
                        digits = outTimeDigits,
                        onDigitsChange = { outTimeDigits = it },
                        placeholder = "如 2107",
                        allowBlank = true,
                        colors = unifiedFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Overtime Settings
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("加班倍率与手动时长（留空则按打卡时间自动算）", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleOvertimeRates.forEach { rate ->
                            val label = if (rate == OvertimeRateType.NONE) {
                                "自动/无"
                            } else {
                                "${rate.label} ${rate.defaultMultiplier}x"
                            }
                            FilterChip(
                                selected = overtimeRateType == rate,
                                onClick = { overtimeRateType = rate },
                                label = { Text(label) }
                            )
                        }
                    }

                    AlwaysFloatingOutlinedField(
                        value = overtimeHoursText,
                        onValueChange = { overtimeHoursText = it },
                        label = "手动加班小时数（可选，如 2.5）",
                        placeholder = "留空按打卡自动算",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AlwaysFloatingOutlinedField(
                        value = leaveHoursText,
                        onValueChange = { leaveHoursText = it },
                        label = "当日请假/调休小时数（可选，如半天填 4）",
                        placeholder = "留空表示无请假",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            AlwaysFloatingOutlinedField(
                value = note,
                onValueChange = { note = it },
                label = "备注说明（可选）",
                placeholder = "例如：版本上线加班 / 漏打卡补录",
                keyboardType = KeyboardType.Text,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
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
                        val isLeave = recordType == RecordType.PAID_LEAVE || recordType == RecordType.UNPAID_LEAVE
                        val parsedIn = if (isLeave || inTimeDigits.isBlank()) null else parseFourDigitLocalTime(inTimeDigits)
                        val parsedOut = if (isLeave || outTimeDigits.isBlank()) null else parseFourDigitLocalTime(outTimeDigits)
                        if (!isLeave && inTimeDigits.isNotBlank() && parsedIn == null) {
                            validationError = "上班时间格式错误，请输入 4 位数字（如 0856）"
                            return@Button
                        }
                        if (!isLeave && outTimeDigits.isNotBlank() && parsedOut == null) {
                            validationError = "下班时间格式错误，请输入 4 位数字（如 2107）"
                            return@Button
                        }
                        val parsedLeaveHours = if (isLeave) {
                            leaveHoursText.trim().toDoubleOrNull()?.coerceAtLeast(0.5) ?: 8.0
                        } else {
                            leaveHoursText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        }
                        val otHours = overtimeHoursText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        validationError = null
                        onSave(
                            AttendanceRecord(
                                date = targetDate,
                                clockInTime = parsedIn,
                                clockOutTime = parsedOut,
                                recordType = recordType,
                                manualOvertimeHours = otHours,
                                overtimeRateType = overtimeRateType,
                                leaveHours = parsedLeaveHours,
                                note = note.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("保存本地记录")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlwaysFloatingOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val sheetBg = BottomSheetDefaults.ContainerColor
    val textColor = MaterialTheme.colorScheme.onSurface
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    Box(modifier = modifier.padding(top = 8.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = sheetBg,
            border = BorderStroke(1.2.dp, borderColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = placeholderColor,
                        fontSize = 14.sp,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 15.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Always-floating blue label sitting neatly on the top border
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 12.dp, y = (-8).dp)
                .background(sheetBg)
                .padding(horizontal = 4.dp)
        )
    }
}
