package com.clockin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.ui.theme.LocalClockInColors

private data class DayOption(val iso: Int, val shortLabel: String, val fullLabel: String)

private val WEEK_DAYS = listOf(
    DayOption(1, "一", "周一"),
    DayOption(2, "二", "周二"),
    DayOption(3, "三", "周三"),
    DayOption(4, "四", "周四"),
    DayOption(5, "五", "周五"),
    DayOption(6, "六", "周六"),
    DayOption(7, "日", "周日")
)

private val WORKDAY_PRESETS = listOf(
    "双休（周一~五）" to setOf(1, 2, 3, 4, 5),
    "单休（周一~六）" to setOf(1, 2, 3, 4, 5, 6),
    "周二~周六" to setOf(2, 3, 4, 5, 6),
    "全周（7天）" to setOf(1, 2, 3, 4, 5, 6, 7)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkdaysConfigBottomSheet(
    current: ShiftConfig,
    onDismiss: () -> Unit,
    onSave: (ShiftConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalClockInColors.current

    var selectedDays by remember(current) { mutableStateOf(current.workdays) }

    val workDayNames = WEEK_DAYS.filter { it.iso in selectedDays }.joinToString("、") { it.fullLabel }.ifEmpty { "无" }
    val restDayNames = WEEK_DAYS.filter { it.iso !in selectedDays }.joinToString("、") { it.fullLabel }.ifEmpty { "无" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "工作日设置",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "点击选择每周正常出勤的工作日，未选中的日期将视为休息日。",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
            }

            // Quick Presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "快捷预设",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.textMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WORKDAY_PRESETS.forEach { (label, presetSet) ->
                        val active = selectedDays == presetSet
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else ext.subtleSurface,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else ext.cardBorder
                            ),
                            modifier = Modifier.clickable { selectedDays = presetSet }
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 7-Day Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "自定义一周工作日",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                    Text(
                        text = "已选 ${selectedDays.size} 天",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WEEK_DAYS.forEach { day ->
                        val isSelected = day.iso in selectedDays
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else ext.subtleSurface
                                )
                                .clickable {
                                    selectedDays = if (isSelected) {
                                        selectedDays - day.iso
                                    } else {
                                        selectedDays + day.iso
                                    }
                                }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = day.shortLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isSelected) "班" else "休",
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White.copy(alpha = 0.9f) else ext.textMuted
                            )
                        }
                    }
                }

                if (selectedDays.isEmpty()) {
                    Text(
                        text = "请至少选择 1 个工作日",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.red
                    )
                }
            }

            // Summary & Rule Impact Preview
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("工作日", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        Text(workDayNames, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("休息日", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        Text(restDayNames, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                    }
                    HorizontalDivider(color = ext.cardBorder)
                    Text(
                        text = "• 考勤统计仅将工作日计入应出勤天数与出勤率\n• 休息日打卡自动按休息日加班规则核算\n• 本地定时上下班提醒仅在已选工作日触发",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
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
                    onClick = { onSave(current.copy(workdays = selectedDays)) },
                    enabled = selectedDays.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("保存工作日")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
