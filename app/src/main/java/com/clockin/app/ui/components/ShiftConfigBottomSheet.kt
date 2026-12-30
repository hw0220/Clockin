package com.clockin.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.clockin.app.domain.model.ShiftConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftConfigBottomSheet(
    current: ShiftConfig,
    onDismiss: () -> Unit,
    onSave: (ShiftConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var shiftName by remember(current) { mutableStateOf(current.shiftName) }
    var startHour by remember(current) { mutableStateOf(current.startHour.toString()) }
    var startMin by remember(current) { mutableStateOf(current.startMinute.toString()) }
    var endHour by remember(current) { mutableStateOf(current.endHour.toString()) }
    var endMin by remember(current) { mutableStateOf(current.endMinute.toString()) }
    var lunchMins by remember(current) { mutableStateOf(current.lunchBreakMinutes.toString()) }
    var flexMins by remember(current) { mutableStateOf(current.flexibleLateMinutes.toString()) }
    var otThreshold by remember(current) { mutableStateOf(current.overtimeThresholdMinutes.toString()) }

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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = startHour,
                    onValueChange = { startHour = it },
                    label = { Text("上班(时)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = startMin,
                    onValueChange = { startMin = it },
                    label = { Text("上班(分)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endHour,
                    onValueChange = { endHour = it },
                    label = { Text("下班(时)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endMin,
                    onValueChange = { endMin = it },
                    label = { Text("下班(分)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = lunchMins,
                    onValueChange = { lunchMins = it },
                    label = { Text("午休(分)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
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
                            ShiftConfig(
                                shiftName = shiftName.ifBlank { "标准班" },
                                startHour = (startHour.toIntOrNull() ?: 9).coerceIn(0, 23),
                                startMinute = (startMin.toIntOrNull() ?: 0).coerceIn(0, 59),
                                endHour = (endHour.toIntOrNull() ?: 18).coerceIn(0, 23),
                                endMinute = (endMin.toIntOrNull() ?: 0).coerceIn(0, 59),
                                lunchBreakMinutes = (lunchMins.toIntOrNull() ?: 60).coerceIn(0, 180),
                                flexibleLateMinutes = (flexMins.toIntOrNull() ?: 15).coerceIn(0, 120),
                                overtimeThresholdMinutes = (otThreshold.toIntOrNull() ?: 30).coerceIn(0, 180)
                            )
                        )
                    },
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
