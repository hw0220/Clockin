package com.clockin.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.clockin.app.domain.model.SalaryConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryConfigBottomSheet(
    current: SalaryConfig,
    onDismiss: () -> Unit,
    onSave: (SalaryConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var baseSalary by remember(current) { mutableStateOf(current.baseMonthlySalary.toInt().toString()) }
    var payDays by remember(current) { mutableStateOf(current.monthlyPayDays.toString()) }
    var allowance by remember(current) { mutableStateOf(current.monthlyAllowance.toInt().toString()) }
    var weekdayMult by remember(current) { mutableStateOf(current.weekdayMultiplier.toString()) }
    var weekendMult by remember(current) { mutableStateOf(current.weekendMultiplier.toString()) }
    var holidayMult by remember(current) { mutableStateOf(current.holidayMultiplier.toString()) }
    var latePenalty by remember(current) { mutableStateOf(current.latePenaltyPerTime.toInt().toString()) }

    val previewConfig = SalaryConfig(
        baseMonthlySalary = baseSalary.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.baseMonthlySalary,
        monthlyPayDays = payDays.toDoubleOrNull()?.coerceAtLeast(1.0) ?: current.monthlyPayDays,
        dailyStandardHours = current.dailyStandardHours,
        weekdayMultiplier = weekdayMult.toDoubleOrNull()?.coerceAtLeast(1.0) ?: current.weekdayMultiplier,
        weekendMultiplier = weekendMult.toDoubleOrNull()?.coerceAtLeast(1.0) ?: current.weekendMultiplier,
        holidayMultiplier = holidayMult.toDoubleOrNull()?.coerceAtLeast(1.0) ?: current.holidayMultiplier,
        monthlyAllowance = allowance.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.monthlyAllowance,
        latePenaltyPerTime = latePenalty.toDoubleOrNull()?.coerceAtLeast(0.0) ?: current.latePenaltyPerTime
    )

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

            // Live Hourly Rate Preview Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = baseSalary,
                    onValueChange = { baseSalary = it },
                    label = { Text("基本月薪 (元)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = payDays,
                    onValueChange = { payDays = it },
                    label = { Text("月计薪天数") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            Text("加班倍率设置", style = MaterialTheme.typography.labelMedium)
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
                    label = { Text("周末倍数") },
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = allowance,
                    onValueChange = { allowance = it },
                    label = { Text("月度补贴 (餐/交通)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = latePenalty,
                    onValueChange = { latePenalty = it },
                    label = { Text("迟到扣款/次 (元)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
