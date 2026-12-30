package com.clockin.app.ui.components

import android.app.TimePickerDialog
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.domain.model.TimeRange
import com.clockin.app.ui.theme.LocalClockInColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OvertimeWindowConfigBottomSheet(
    current: ShiftConfig,
    onDismiss: () -> Unit,
    onSave: (ShiftConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val ext = LocalClockInColors.current

    var enabled by remember(current) { mutableStateOf(current.overtimeWindowEnabled) }
    val periods = remember(current) {
        mutableStateListOf<TimeRange>().apply {
            if (current.overtimePeriods.isNotEmpty()) {
                addAll(current.overtimePeriods)
            } else {
                addAll(ShiftConfig.DEFAULT_OVERTIME_PERIODS)
            }
        }
    }

    val hasInvalid = enabled && (periods.isEmpty() || periods.any { !it.isValid })
    val totalMinutes = ShiftConfig.mergeValidRanges(periods).sumOf { it.second - it.first }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "标准班加班时间设置",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "设定工作日允许统计加班的时间段，「无视51」开启后仅在区间内按加班时薪统计",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it }
                )
            }

            if (enabled) {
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
                                    text = "加班时间段",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusPill(
                                    text = "总计 %.1fh".format(totalMinutes / 60.0),
                                    fgColor = ext.violet,
                                    bgColor = ext.violetSoft
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.clickable {
                                    val next = when (periods.size) {
                                        0 -> TimeRange(18, 30, 22, 0)
                                        1 -> TimeRange(7, 0, 8, 30)
                                        else -> TimeRange(19, 0, 21, 0)
                                    }
                                    periods.add(next)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "添加加班段",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "添加加班段",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (periods.isEmpty()) {
                            Text(
                                text = "请至少添加 1 个加班时间段",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.red
                            )
                        } else {
                            periods.forEachIndexed { index, range ->
                                TimeRangeEditorRow(
                                    index = index,
                                    range = range,
                                    onPickStart = {
                                        pickTime(range.startHour, range.startMinute) { h, m ->
                                            periods[index] = range.copy(startHour = h, startMinute = m)
                                        }
                                    },
                                    onPickEnd = {
                                        pickTime(range.endHour.coerceAtMost(23), range.endMinute) { h, m ->
                                            periods[index] = range.copy(endHour = h, endMinute = m)
                                        }
                                    },
                                    onDelete = { periods.removeAt(index) }
                                )
                            }
                        }

                        if (periods.any { !it.isValid }) {
                            Text(
                                text = "存在结束时间早于或等于开始时间的加班段，请调整后再保存。",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.red
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "• 仅统计打卡区间落入「加班时间段」内的时长（自动扣除重叠休息段）。",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                        Text(
                            text = "• 若开启「无视51」，仅落入该区间的加班时长按「加班时薪」核算，区间外及非工作日不计加班。",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Text(
                        text = "当前未限定标准班加班时间段：工作日下班打卡超出「加班起算」分钟数后自动计入平日加班。",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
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
                                overtimeWindowEnabled = enabled,
                                overtimePeriods = periods.toList()
                            )
                        )
                    },
                    enabled = !hasInvalid,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("保存加班时间")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
