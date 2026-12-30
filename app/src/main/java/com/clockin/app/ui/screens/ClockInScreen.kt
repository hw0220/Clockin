package com.clockin.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.EvaluatedAttendance
import com.clockin.app.domain.model.SalaryEstimate
import com.clockin.app.ui.components.ClockInCard
import com.clockin.app.ui.components.StatusPill
import com.clockin.app.ui.components.chineseMonthDay
import com.clockin.app.ui.components.chineseWeekday
import com.clockin.app.ui.components.formatCurrency
import com.clockin.app.ui.components.formatHm
import com.clockin.app.ui.components.formatHms
import com.clockin.app.ui.theme.BrandBlue
import com.clockin.app.ui.theme.BrandBlueDark
import com.clockin.app.ui.theme.LocalClockInColors
import com.clockin.app.ui.theme.StatusGreen
import com.clockin.app.ui.theme.StatusViolet
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun ClockInScreen(
    todayEvaluated: EvaluatedAttendance?,
    monthSalaryEstimate: SalaryEstimate,
    settings: AppSettings,
    onPunchNow: () -> Unit,
    onOpenQuickLog: (LocalDate) -> Unit,
    onJumpToStats: () -> Unit,
    onJumpToWidgets: () -> Unit
) {
    val ext = LocalClockInColors.current
    val haptic = LocalHapticFeedback.current
    var nowTime by remember { mutableStateOf(LocalTime.now().withNano(0)) }
    var showEarlyLeaveConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowTime = LocalTime.now().withNano(0)
            delay(1000L)
        }
    }

    val today = LocalDate.now()
    val record = todayEvaluated?.record
    val hasIn = record?.clockInTime != null
    val hasOut = record?.clockOutTime != null
    val isRestDay = settings.shift.isRestDay(today)
    val ignore51 = settings.salary.useCustomOvertimeRate
    val liveWorkdayOtMins = if (hasIn && !hasOut && !isRestDay) {
        AttendanceSalaryCalculator.calculateWorkdayOvertimeMinutes(record?.clockInTime, nowTime, settings.shift)
    } else 0
    val isOvertimeNow = hasIn && !hasOut && (
        (isRestDay && !ignore51) || (
            !isRestDay &&
                liveWorkdayOtMins >= settings.shift.overtimeThresholdMinutes &&
                (!ignore51 || (settings.shift.overtimeWindowEnabled && settings.shift.overtimePeriods.isNotEmpty()))
            )
        )

    val buttonLabel = when {
        !hasIn && isRestDay -> if (ignore51) "休息日打卡" else "休息日加班打卡"
        !hasIn -> "上班打卡"
        hasOut -> "更新下班卡"
        isOvertimeNow -> "加班下班打卡"
        else -> "下班打卡"
    }

    val buttonColors = when {
        hasOut -> listOf(Color(0xFF10B981), StatusGreen)
        isOvertimeNow || (isRestDay && !ignore51) -> listOf(StatusViolet, Color(0xFF4F46E5))
        else -> listOf(Color(0xFF3B82F6), BrandBlueDark)
    }

    val haloColor = when {
        hasOut -> StatusGreen
        isOvertimeNow || (isRestDay && !ignore51) -> StatusViolet
        else -> BrandBlue
    }

    val statusHint = when {
        !hasIn && isRestDay -> {
            if (ignore51) {
                "今日休息日 · 无视51 已开启，本次仅计出勤工时，不计加班"
            } else {
                "今日休息日 · 打卡按 ${settings.salary.weekendMultiplier}x 倍率算加班费"
            }
        }
        !hasIn -> "班次 ${settings.shift.formattedRange} · 本地极速记录"
        hasOut -> "今日已完成上下班打卡 · 工时 ${AttendanceSalaryCalculator.formatDuration(todayEvaluated?.workHours ?: 0.0)}"
        isOvertimeNow -> {
            val estHours = if (isRestDay) {
                val mins = Duration.between(record?.clockInTime ?: nowTime, nowTime).toMinutes().coerceAtLeast(0L).toInt()
                AttendanceSalaryCalculator.floorStepMinutes(mins, settings.shift.overtimeStepMinutes) / 60.0
            } else {
                AttendanceSalaryCalculator.floorStepMinutes(liveWorkdayOtMins, settings.shift.overtimeStepMinutes) / 60.0
            }
            val otType = if (isRestDay) com.clockin.app.domain.model.OvertimeRateType.WEEKEND else com.clockin.app.domain.model.OvertimeRateType.WEEKDAY
            val inWindow = !isRestDay && settings.shift.overtimeWindowEnabled && settings.shift.overtimePeriods.isNotEmpty()
            val estPay = estHours * settings.salary.effectiveOvertimeHourlyRate(otType, inOvertimeWindow = inWindow)
            "已进入加班时段 · 预计今日加班费 +${formatCurrency(estPay, settings.hideSalaryAmount)}"
        }
        isRestDay && ignore51 -> "今日休息日出勤中 · 无视51 已开启，不计入周末加班"
        nowTime.isBefore(settings.shift.endTime) -> "未到下班时间 (${settings.shift.endTime.formatHm()}) · 误点将弹窗确认"
        else -> "已到下班时间，辛苦啦！"
    }

    val pulseTransition = rememberInfiniteTransition(label = "punchHalo")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloScale"
    )
    val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${today.year}年${today.chineseMonthDay()} · ${today.chineseWeekday()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
                Text(
                    text = "我的考勤打卡",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            StatusPill(
                text = "${settings.shift.shiftName} ${settings.shift.formattedRange}",
                fgColor = MaterialTheme.colorScheme.onPrimaryContainer,
                bgColor = MaterialTheme.colorScheme.primaryContainer
            )
        }

        // Today's 2-Node Progress Card
        ClockInCard(contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PunchNodeBox(
                    title = "上班 ${settings.shift.startTime.formatHm()}",
                    timeText = record?.clockInTime.formatHm(),
                    badgeText = if (hasIn) "已打卡" else "待打卡",
                    badgeFg = if (hasIn) ext.green else MaterialTheme.colorScheme.onPrimaryContainer,
                    badgeBg = if (hasIn) ext.greenSoft else MaterialTheme.colorScheme.primaryContainer,
                    subText = if (hasIn) "本地已保存" else "点击下方按钮打卡",
                    modifier = Modifier.weight(1f)
                )
                PunchNodeBox(
                    title = "下班 ${settings.shift.endTime.formatHm()}",
                    timeText = record?.clockOutTime.formatHm(),
                    badgeText = when {
                        hasOut -> "已打卡"
                        isOvertimeNow -> "加班中"
                        else -> "待打卡"
                    },
                    badgeFg = when {
                        hasOut -> ext.green
                        isOvertimeNow -> ext.violet
                        else -> ext.amber
                    },
                    badgeBg = when {
                        hasOut -> ext.greenSoft
                        isOvertimeNow -> ext.violetSoft
                        else -> ext.amberSoft
                    },
                    subText = if (hasOut) {
                        "工时 ${AttendanceSalaryCalculator.formatDuration(todayEvaluated?.workHours ?: 0.0)}"
                    } else {
                        "预计 ${settings.shift.endTime.formatHm()} 下班"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Hero Pulsing Punch Card
        ClockInCard(cornerRadius = 24.dp, contentPadding = 20.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier.size(188.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(haloScale)
                            .clip(CircleShape)
                            .background(haloColor.copy(alpha = haloAlpha))
                    )
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(buttonColors))
                            .clickable {
                                if (settings.reminder.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                if (hasIn && !hasOut && !isRestDay && nowTime.isBefore(settings.shift.endTime)) {
                                    showEarlyLeaveConfirm = true
                                } else {
                                    onPunchNow()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = buttonLabel,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = nowTime.formatHms(),
                                color = Color.White,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = when {
                                        isOvertimeNow || (isRestDay && !ignore51) -> "自动算加班费"
                                        isRestDay && ignore51 -> "仅计出勤工时"
                                        else -> "单机极速打卡"
                                    },
                                    color = Color.White,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = statusHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOvertimeNow) ext.violet else ext.textMuted
                )

                Spacer(Modifier.height(16.dp))

                // Monthly Overtime Pay Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ext.subtleSurface)
                        .clickable { onJumpToStats() }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "本月已累计加班 ${AttendanceSalaryCalculator.formatDuration(monthSalaryEstimate.totalOtHours)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "预估加班费 +${formatCurrency(monthSalaryEstimate.totalOtPay, settings.hideSalaryAmount)} · 点此看薪资",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = ext.textMuted
                    )
                }
            }
        }

        // Quick Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickShortcutCard(
                label = "手动补录",
                icon = Icons.Rounded.EditNote,
                iconFg = ext.amber,
                iconBg = ext.amberSoft,
                onClick = { onOpenQuickLog(today) },
                modifier = Modifier.weight(1f)
            )
            QuickShortcutCard(
                label = "记一笔加班",
                icon = Icons.Rounded.Bolt,
                iconFg = ext.violet,
                iconBg = ext.violetSoft,
                onClick = { onOpenQuickLog(today) },
                modifier = Modifier.weight(1f)
            )
            QuickShortcutCard(
                label = "桌面小组件",
                icon = Icons.Rounded.Widgets,
                iconFg = ext.cyan,
                iconBg = ext.cyanSoft,
                onClick = onJumpToWidgets,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
    }

    if (showEarlyLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showEarlyLeaveConfirm = false },
            title = { Text("当前未到下班时间", fontWeight = FontWeight.Bold) },
            text = {
                Text("现在是 ${nowTime.formatHm()}，距离设定下班时间 (${settings.shift.endTime.formatHm()}) 尚未结束。现在打卡将被记为早退，确认记录下班打卡？")
            },
            dismissButton = {
                TextButton(onClick = { showEarlyLeaveConfirm = false }) {
                    Text("暂不打卡")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEarlyLeaveConfirm = false
                        onPunchNow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.amber)
                ) {
                    Text("确认打卡")
                }
            }
        )
    }
}

@Composable
private fun PunchNodeBox(
    title: String,
    timeText: String,
    badgeText: String,
    badgeFg: Color,
    badgeBg: Color,
    subText: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalClockInColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ext.subtleSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            StatusPill(text = badgeText, fgColor = badgeFg, bgColor = badgeBg)
        }
        Text(
            text = timeText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subText,
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickShortcutCard(
    label: String,
    icon: ImageVector,
    iconFg: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ClockInCard(
        modifier = modifier.clickable(onClick = onClick),
        cornerRadius = 18.dp,
        contentPadding = 12.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = iconFg, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
