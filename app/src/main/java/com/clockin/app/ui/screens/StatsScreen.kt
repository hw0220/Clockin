package com.clockin.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.DayStatus
import com.clockin.app.domain.model.PeriodStatsSummary
import com.clockin.app.domain.model.SalaryEstimate
import com.clockin.app.domain.model.StatsPeriod
import com.clockin.app.ui.components.ClockInCard
import com.clockin.app.ui.components.StatusPill
import com.clockin.app.ui.components.formatCurrency
import com.clockin.app.ui.theme.BrandBlue
import com.clockin.app.ui.theme.LocalClockInColors

@Composable
fun StatsScreen(
    period: StatsPeriod,
    summary: PeriodStatsSummary,
    salaryEstimate: SalaryEstimate,
    settings: AppSettings,
    onPeriodChange: (StatsPeriod) -> Unit,
    onToggleHideSalary: () -> Unit,
    onOpenSalaryConfig: () -> Unit,
    onExportCsv: () -> Unit
) {
    val ext = LocalClockInColors.current
    var selectedBarIdx by remember(summary.dailyTrend) {
        mutableIntStateOf((summary.dailyTrend.size - 1).coerceAtLeast(0))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Export Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "统计与薪资估算",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onExportCsv)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "导出",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "导出表",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // M3 Segmented Period Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ext.subtleSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatsPeriod.entries.forEach { p ->
                val active = period == p
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { onPeriodChange(p) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = p.label,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.primary else ext.textMuted
                    )
                }
            }
        }

        // HERO CARD: Salary & Overtime Pay Estimator
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(BrandBlue, Color(0xFF1E40AF), Color(0xFF4338CA))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${summary.periodLabel} · 预估总收入",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable(onClick = onToggleHideSalary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (settings.hideSalaryAmount) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "显示或隐藏金额",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                            .clickable(onClick = onOpenSalaryConfig)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "算薪规则",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = formatCurrency(salaryEstimate.estimatedTotal, settings.hideSalaryAmount),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    val rateTxt = if (settings.hideSalaryAmount) "**" else "%.1f".format(salaryEstimate.hourlyRate)
                    Text(
                        text = "时薪基数 ¥$rateTxt/h",
                        color = Color.White,
                        fontSize = 11.sp
                    )
                }
            }

            // 3 Breakdown Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SalaryBreakdownTile(
                    label = "基本底薪",
                    value = formatCurrency(salaryEstimate.baseSalary, settings.hideSalaryAmount),
                    valueColor = Color.White,
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SalaryBreakdownTile(
                    label = "加班费(${AttendanceSalaryCalculator.formatHours(salaryEstimate.totalOtHours)}h)",
                    value = "+${formatCurrency(salaryEstimate.totalOtPay, settings.hideSalaryAmount)}",
                    valueColor = Color(0xFFFDE68A),
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                val netAdj = salaryEstimate.totalAllowance - salaryEstimate.totalDeduction
                SalaryBreakdownTile(
                    label = "补贴/扣款",
                    value = (if (netAdj >= 0) "+" else "-") + formatCurrency(kotlin.math.abs(netAdj), settings.hideSalaryAmount),
                    valueColor = Color.White,
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "平日 ${settings.salary.weekdayMultiplier}x: ${AttendanceSalaryCalculator.formatHours(salaryEstimate.weekdayOtHours)}h (${formatCurrency(salaryEstimate.weekdayOtPay, settings.hideSalaryAmount)})",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 11.sp
                )
                Text(
                    text = "周末 ${settings.salary.weekendMultiplier}x: ${AttendanceSalaryCalculator.formatHours(salaryEstimate.weekendOtHours)}h (${formatCurrency(salaryEstimate.weekendOtPay, settings.hideSalaryAmount)})",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 11.sp
                )
            }
        }

        // Attendance Rate Ring + Hours Card
        ClockInCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val trackColor = ext.subtleSurface
                val ringColor = MaterialTheme.colorScheme.primary
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 9.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        val sweep = (summary.attendanceRatePercent.coerceIn(0.0, 100.0) / 100.0 * 360.0).toFloat()
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${summary.attendanceRatePercent}%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(text = "出勤率", fontSize = 10.sp, color = ext.textMuted)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "出勤 ${summary.attendedDays}/${summary.expectedWorkDays}天 · 均值 ${summary.averageClockInText}-${summary.averageClockOutText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniStatTile("总工时", "${AttendanceSalaryCalculator.formatHours(summary.totalWorkHours)}h", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        MiniStatTile("日均", "${AttendanceSalaryCalculator.formatHours(summary.averageWorkHours)}h", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        MiniStatTile("加班", "${AttendanceSalaryCalculator.formatHours(summary.totalOvertimeHours)}h", ext.violet, Modifier.weight(1f))
                    }
                }
            }
        }

        // 2x3 Breakdown Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BreakdownSmallCard("正常出勤", "${summary.normalDays}天", ext.green, Modifier.weight(1f))
                BreakdownSmallCard("平日加班", "${AttendanceSalaryCalculator.formatHours(summary.weekdayOvertimeHours)}h", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                BreakdownSmallCard("周末加班", "${AttendanceSalaryCalculator.formatHours(summary.weekendOvertimeHours)}h", ext.violet, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BreakdownSmallCard("迟到/早退", "${summary.lateCount + summary.earlyLeaveCount}次", ext.amber, Modifier.weight(1f))
                BreakdownSmallCard("漏打卡", "${summary.missingCount}次", ext.red, Modifier.weight(1f))
                BreakdownSmallCard("请假/调休", "${summary.leaveDays}天", ext.cyan, Modifier.weight(1f))
            }
        }

        // Daily Work Hours & OT Bar Chart
        ClockInCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
            val trend = summary.dailyTrend
            val activePoint = trend.getOrNull(selectedBarIdx.coerceIn(0, (trend.size - 1).coerceAtLeast(0)))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("近期工时与加班趋势", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (activePoint != null) {
                    val otSuffix = if (activePoint.overtimePay > 0) {
                        " · +${formatCurrency(activePoint.overtimePay, settings.hideSalaryAmount)}"
                    } else ""
                    StatusPill(
                        text = "${activePoint.label} · ${AttendanceSalaryCalculator.formatHours(activePoint.hours)}h$otSuffix",
                        fgColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        bgColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (trend.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("打卡后自动生成每日工时趋势图", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                }
            } else {
                val maxH = (trend.maxOfOrNull { it.hours } ?: 10.0).coerceAtLeast(10.0)
                val dashColor = ext.textMuted.copy(alpha = 0.45f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                ) {
                    // 8h dashed standard line
                    val lineRatio = (1.0 - (8.0 / maxH)).toFloat().coerceIn(0.1f, 0.9f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    ) {
                        val y = size.height * lineRatio
                        drawLine(
                            color = dashColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        trend.forEachIndexed { idx, pt ->
                            val isSel = idx == selectedBarIdx
                            val heightFraction = (pt.hours / maxH).toFloat().coerceIn(0.08f, 1f)
                            val barColor = when (pt.status) {
                                DayStatus.MISSING -> ext.red
                                DayStatus.OVERTIME -> ext.violet
                                DayStatus.LEAVE -> ext.cyan
                                else -> MaterialTheme.colorScheme.primary
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { selectedBarIdx = idx },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .fillMaxHeight(heightFraction)
                                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                            .background(barColor.copy(alpha = if (isSel) 1f else 0.55f))
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = pt.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) MaterialTheme.colorScheme.onSurface else ext.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SalaryBreakdownTile(
    label: String,
    value: String,
    valueColor: Color,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = if (highlight) 0.22f else 0.13f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val ext = LocalClockInColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ext.subtleSurface)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = valueColor, maxLines = 1)
        Text(text = label, fontSize = 10.sp, color = ext.textMuted)
    }
}

@Composable
private fun BreakdownSmallCard(label: String, value: String, dotColor: Color, modifier: Modifier = Modifier) {
    val ext = LocalClockInColors.current
    ClockInCard(modifier = modifier, cornerRadius = 16.dp, contentPadding = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            Text(text = label, fontSize = 11.sp, color = ext.textMuted, maxLines = 1)
        }
        Spacer(Modifier.height(4.dp))
        Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
