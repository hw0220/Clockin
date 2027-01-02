package com.clockin.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.clockin.app.domain.model.TimeRange
import com.clockin.app.ui.theme.LocalClockInColors
import java.time.LocalTime

internal data class EditableTimeRange(
    val startDigits: String,
    val endDigits: String
) {
    fun toTimeRangeOrNull(): TimeRange? {
        val s = parseFourDigitTime(startDigits) ?: return null
        val e = parseFourDigitTime(endDigits) ?: return null
        return TimeRange(s.first, s.second, e.first, e.second)
    }

    val isValid: Boolean
        get() = toTimeRangeOrNull()?.isValid == true

    companion object {
        fun from(range: TimeRange): EditableTimeRange = EditableTimeRange(
            startDigits = toFourDigits(range.startHour, range.startMinute),
            endDigits = toFourDigits(range.endHour.coerceAtMost(23), range.endMinute)
        )
    }
}

internal fun toFourDigits(hour: Int, minute: Int): String =
    "%02d%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

internal fun LocalTime.toFourDigits(): String = toFourDigits(hour, minute)

internal fun sanitizeTimeDigits(input: String): String =
    input.filter { it.isDigit() }.take(4)

internal fun parseFourDigitTime(digits: String): Pair<Int, Int>? {
    val clean = digits.filter { it.isDigit() }
    if (clean.length != 4) return null
    val h = clean.substring(0, 2).toIntOrNull() ?: return null
    val m = clean.substring(2, 4).toIntOrNull() ?: return null
    return if (h in 0..23 && m in 0..59) h to m else null
}

internal fun parseFourDigitLocalTime(digits: String): LocalTime? {
    val pair = parseFourDigitTime(digits) ?: return null
    return LocalTime.of(pair.first, pair.second, 0)
}

internal val FourDigitTimeVisualTransformation = VisualTransformation { text ->
    val raw = text.text
    val out = if (raw.length <= 2) raw else "${raw.substring(0, 2)}:${raw.substring(2)}"
    val mapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int {
            val clamped = offset.coerceIn(0, raw.length)
            return if (clamped <= 2) clamped else (clamped + 1).coerceAtMost(out.length)
        }

        override fun transformedToOriginal(offset: Int): Int {
            val clamped = offset.coerceIn(0, out.length)
            return if (clamped <= 2) clamped else (clamped - 1).coerceAtMost(raw.length)
        }
    }
    TransformedText(AnnotatedString(out), mapping)
}

@Composable
internal fun FourDigitTimeField(
    label: String,
    digits: String,
    onDigitsChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "如 0900",
    allowBlank: Boolean = false,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors()
) {
    val isInvalid = when {
        digits.isEmpty() -> !allowBlank
        digits.length == 4 -> parseFourDigitTime(digits) == null
        else -> false
    }
    OutlinedTextField(
        value = digits,
        onValueChange = { onDigitsChange(sanitizeTimeDigits(it)) },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        visualTransformation = FourDigitTimeVisualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        isError = isInvalid,
        colors = colors,
        modifier = modifier
    )
}

@Composable
internal fun FourDigitTimeRangeRow(
    index: Int,
    item: EditableTimeRange,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    val ext = LocalClockInColors.current
    val parsed = item.toTimeRangeOrNull()
    val valid = parsed?.isValid == true

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "段${index + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted
        )
        FourDigitTimeField(
            label = "开始",
            digits = item.startDigits,
            onDigitsChange = onStartChange,
            placeholder = "1200",
            modifier = Modifier.weight(1f)
        )
        Text(text = "至", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
        FourDigitTimeField(
            label = "结束",
            digits = item.endDigits,
            onDigitsChange = onEndChange,
            placeholder = "1300",
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (valid) "${parsed!!.durationMinutes}分" else "无效",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (valid) FontWeight.Medium else FontWeight.Bold,
            color = if (valid) ext.textMuted else ext.red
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
