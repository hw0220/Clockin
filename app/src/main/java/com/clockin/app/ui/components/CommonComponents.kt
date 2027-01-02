package com.clockin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.model.DayStatus
import com.clockin.app.ui.theme.LocalClockInColors
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val timeHmFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val timeHmsFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

fun LocalTime?.formatHm(): String = this?.format(timeHmFormatter) ?: "--:--"
fun LocalTime?.formatHms(): String = this?.format(timeHmsFormatter) ?: "--:--:--"

fun LocalDate.chineseWeekday(): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "周一"
    DayOfWeek.TUESDAY -> "周二"
    DayOfWeek.WEDNESDAY -> "周三"
    DayOfWeek.THURSDAY -> "周四"
    DayOfWeek.FRIDAY -> "周五"
    DayOfWeek.SATURDAY -> "周六"
    DayOfWeek.SUNDAY -> "周日"
}

fun LocalDate.chineseMonthDay(): String = "${monthValue}月${dayOfMonth}日"

fun formatCurrency(amount: Double, hidden: Boolean = false): String {
    if (hidden) return "¥****"
    val rounded = (amount * 100.0).roundToInt() / 100.0
    val nf = NumberFormat.getNumberInstance(Locale.CHINA)
    nf.minimumFractionDigits = 0
    nf.maximumFractionDigits = 2
    return "¥${nf.format(rounded)}"
}

@Composable
fun ClockInCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalClockInColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 0.5.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun StatusPill(
    text: String,
    fgColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fgColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun statusColors(status: DayStatus): Pair<Color, Color> {
    val ext = LocalClockInColors.current
    return when (status) {
        DayStatus.NORMAL -> ext.green to ext.greenSoft
        DayStatus.OVERTIME -> ext.violet to ext.violetSoft
        DayStatus.LATE, DayStatus.EARLY_LEAVE -> ext.amber to ext.amberSoft
        DayStatus.MISSING -> ext.red to ext.redSoft
        DayStatus.LEAVE -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        DayStatus.REST, DayStatus.FUTURE -> ext.textMuted to ext.subtleSurface
    }
}
