package com.clockin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.PayBasisMode
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.ui.theme.LocalClockInColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryConfigBottomSheet(
    current: SalaryConfig,
    onDismiss: () -> Unit,
    onSave: (SalaryConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalClockInColors.current

    var baseSalary by remember(current) { mutableStateOf(formatCleanNumber(current.baseMonthlySalary)) }
    var payBasisMode by remember(current) { mutableStateOf(current.payBasisMode) }
    var payDays by remember(current) { mutableStateOf(formatCleanNumber(current.monthlyPayDays)) }
    var payHours by remember(current) { mutableStateOf(formatCleanNumber(current.monthlyPayHours)) }

    var useCustomOtRate by remember(current) { mutableStateOf(current.useCustomOvertimeRate) }
    var weekdayMult by remember(current) { mutableStateOf(formatCleanNumber(current.weekdayMultiplier)) }
    var weekendMult by remember(current) { mutableStateOf(formatCleanNumber(current.weekendMultiplier)) }
    var holidayMult by remember(current) { mutableStateOf(formatCleanNumber(current.holidayMultiplier)) }

    var customWindowRate by remember(current) { mutableStateOf(formatCleanNumber(current.customOvertimeWindowHourlyRate)) }
    var customWeekdayRate by remember(current) { mutableStateOf(formatCleanNumber(current.customWeekdayHourlyRate)) }
    var customWeekendRate by remember(current) { mutableStateOf(formatCleanNumber(current.customWeekendHourlyRate)) }
    var customHolidayRate by remember(current) { mutableStateOf(formatCleanNumber(current.customHolidayHourlyRate)) }

    var allowance by remember(current) { mutableStateOf(formatCleanNumber(current.monthlyAllowance)) }
    var latePenalty by remember(current) { mutableStateOf(formatCleanNumber(current.latePenaltyPerTime)) }

    val previewConfig = SalaryConfig(
        baseMonthlySalary = baseSalary.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.baseMonthlySalary,
        payBasisMode = payBasisMode,
        monthlyPayDays = payDays.toDoubleOrNull()?.coerceAtLeast(1.0) ?: current.monthlyPayDays,
        monthlyPayHours = payHours.toDoubleOrNull()?.coerceAtLeast(1.0) ?: current.monthlyPayHours,
        dailyStandardHours = current.dailyStandardHours,
        useCustomOvertimeRate = useCustomOtRate,
        weekdayMultiplier = weekdayMult.toDoubleOrNull()?.coerceAtLeast(0.5) ?: current.weekdayMultiplier,
        weekendMultiplier = weekendMult.toDoubleOrNull()?.coerceAtLeast(0.5) ?: current.weekendMultiplier,
        holidayMultiplier = holidayMult.toDoubleOrNull()?.coerceAtLeast(0.5) ?: current.holidayMultiplier,
        customOvertimeWindowHourlyRate = customWindowRate.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.customOvertimeWindowHourlyRate,
        customWeekdayHourlyRate = customWeekdayRate.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.customWeekdayHourlyRate,
        customWeekendHourlyRate = customWeekendRate.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.customWeekendHourlyRate,
        customHolidayHourlyRate = customHolidayRate.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.customHolidayHourlyRate,
        monthlyAllowance = allowance.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.monthlyAllowance,
        latePenaltyPerTime = latePenalty.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.latePenaltyPerTime
    )

    val otWindowRate = previewConfig.effectiveOvertimeHourlyRate(OvertimeRateType.WEEKDAY, inOvertimeWindow = true)
    val wdRate = previewConfig.effectiveOvertimeHourlyRate(OvertimeRateType.WEEKDAY, inOvertimeWindow = false)
    val weRate = previewConfig.effectiveOvertimeHourlyRate(OvertimeRateType.WEEKEND)
    val hdRate = previewConfig.effectiveOvertimeHourlyRate(OvertimeRateType.HOLIDAY)

    val formulaText = when (payBasisMode) {
        PayBasisMode.HOURS -> "公式：¥${formatCleanNumber(previewConfig.baseMonthlySalary)} ÷ ${formatCleanNumber(previewConfig.monthlyPayHours)} 小时"
        PayBasisMode.DAYS -> "公式：¥${formatCleanNumber(previewConfig.baseMonthlySalary)} ÷ (${formatCleanNumber(previewConfig.monthlyPayDays)} 天 × ${formatCleanNumber(previewConfig.dailyStandardHours)}h)"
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
                text = "薪资与加班费算薪规则",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Live Hourly Rate & OT Rate Preview Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "折算标准时薪基数",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "¥%.1f / 小时".format(previewConfig.hourlyRate),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = formulaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RatePreviewCell("加班时段", "¥%.1f".format(otWindowRate), ext.violet)
                    RatePreviewCell("平日加班", "¥%.1f".format(wdRate), MaterialTheme.colorScheme.onPrimaryContainer)
                    RatePreviewCell("休息日", "¥%.1f".format(weRate), MaterialTheme.colorScheme.onPrimaryContainer)
                    RatePreviewCell("节假日", "¥%.1f".format(hdRate), MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            OutlinedTextField(
                value = baseSalary,
                onValueChange = { baseSalary = it },
                label = { Text("基本月薪 (元)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Mutually Exclusive Monthly Pay Basis: Days vs Hours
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
                        Text(
                            text = "月计薪基数（二选一）",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            SegmentPill(
                                label = "计薪天数",
                                selected = payBasisMode == PayBasisMode.DAYS,
                                onClick = { payBasisMode = PayBasisMode.DAYS }
                            )
                            SegmentPill(
                                label = "计薪时数",
                                selected = payBasisMode == PayBasisMode.HOURS,
                                onClick = { payBasisMode = PayBasisMode.HOURS }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = payDays,
                            onValueChange = { payDays = it },
                            enabled = payBasisMode == PayBasisMode.DAYS,
                            label = {
                                Text(if (payBasisMode == PayBasisMode.DAYS) "月计薪天数(生效)" else "月计薪天数(已锁)")
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = payHours,
                            onValueChange = { payHours = it },
                            enabled = payBasisMode == PayBasisMode.HOURS,
                            label = {
                                Text(if (payBasisMode == PayBasisMode.HOURS) "月计薪时数(生效)" else "月计薪时数(已锁)")
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = if (payBasisMode == PayBasisMode.HOURS) {
                            "当前按「基本月薪 ÷ 月计薪时数」折算标准时薪，月计薪天数已锁定。"
                        } else {
                            "当前按「基本月薪 ÷ (月计薪天数 × ${formatCleanNumber(previewConfig.dailyStandardHours)}h)」折算标准时薪，月计薪时数已锁定。"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                }
            }

            // Overtime Multiplier & Custom Hourly Rate Toggle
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "加班倍率设置",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (useCustomOtRate) "已开启自定义时薪（加班时薪仅在加班时间段生效）" else "当前按标准时薪 × 倍率自动计算",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.textMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "自定义",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (useCustomOtRate) MaterialTheme.colorScheme.primary else ext.textMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                            Switch(
                                checked = useCustomOtRate,
                                onCheckedChange = { useCustomOtRate = it }
                            )
                        }
                    }

                    if (!useCustomOtRate) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = weekdayMult,
                                onValueChange = { weekdayMult = it },
                                label = { Text("平日倍数") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = weekendMult,
                                onValueChange = { weekendMult = it },
                                label = { Text("休息日倍数") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = holidayMult,
                                onValueChange = { holidayMult = it },
                                label = { Text("节假日") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        // Highlighted Overtime-Window-Only Hourly Rate
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = ext.violetSoft.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, ext.violet.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "加班时薪 (元/小时)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.violet
                                    )
                                    StatusPill("仅在加班时间段内生效", ext.violet, MaterialTheme.colorScheme.surface)
                                }
                                OutlinedTextField(
                                    value = customWindowRate,
                                    onValueChange = { customWindowRate = it },
                                    label = { Text("标准班加班时间段时薪 (元/h)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "工作日打卡落入「标准班加班时间设置」区间的有效加班，将按此单价独立统计。",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.textMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customWeekdayRate,
                                onValueChange = { customWeekdayRate = it },
                                label = { Text("平日时薪") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customWeekendRate,
                                onValueChange = { customWeekendRate = it },
                                label = { Text("休息日时薪") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customHolidayRate,
                                onValueChange = { customHolidayRate = it },
                                label = { Text("节假日时薪") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = allowance,
                    onValueChange = { allowance = it },
                    label = { Text("月度补贴 (餐/交通)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = latePenalty,
                    onValueChange = { latePenalty = it },
                    label = { Text("迟到扣款/次 (元)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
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
                    onClick = { onSave(previewConfig) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("保存并重算")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RatePreviewCell(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

private fun formatCleanNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
