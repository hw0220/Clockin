package com.clockin.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.PayBasisMode
import com.clockin.app.domain.model.ThemeMode
import com.clockin.app.ui.components.ClockInCard
import com.clockin.app.ui.components.StatusPill
import com.clockin.app.ui.components.formatCurrency
import com.clockin.app.ui.theme.BrandBlue
import com.clockin.app.ui.theme.LocalClockInColors

enum class WidgetSizeOption(val title: String, val subtitle: String) {
    SIZE_4X2("4×2 全功能卡", "上下班状态 + 本月加班费 + 一键打卡"),
    SIZE_2X1("2×1 极简胶囊", "超省空间单行一键打卡"),
    SIZE_2X2("2×2 方形磁贴", "大字号实时极速打卡")
}

@Composable
fun OtherScreen(
    totalRecordCount: Int,
    settings: AppSettings,
    onOpenSalaryConfig: () -> Unit,
    onOpenShiftConfig: () -> Unit,
    onOpenOvertimeWindowConfig: () -> Unit,
    onOpenWorkdaysConfig: () -> Unit,
    onPinWidget: (WidgetSizeOption) -> Unit,
    onToggleMorningRemind: (Boolean) -> Unit,
    onToggleEveningRemind: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onCycleThemeMode: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onSeedDemoData: () -> Unit,
    onClearAllData: () -> Unit
) {
    val ext = LocalClockInColors.current
    var showWidgetSheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "其他与设置",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // Personal Local Profile Card
        ClockInCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(BrandBlue, Color(0xFF4F46E5)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("勤", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("本地个人考勤档案", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill("纯单机离线", ext.green, ext.greenSoft)
                    }
                    Text(
                        text = "数据仅存于本机 · 已记录 $totalRecordCount 天考勤",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }
        }

        // Featured Banner: Android Desktop One-Tap Widget
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showWidgetSheet = !showWidgetSheet },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Android 桌面一键打卡小组件",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "免开 APP 桌面直接打卡 · 支持 4×2 / 2×1 / 2×2",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Expandable One-Tap Pin Panel
                if (showWidgetSheet) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetSizeOption.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(option.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(option.subtitle, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                                }
                                Button(
                                    onClick = { onPinWidget(option) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("添加", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 1: Salary & Shift Rules
        val payBasisSummary = if (settings.salary.payBasisMode == PayBasisMode.HOURS) {
            "${settings.salary.monthlyPayHours.toInt()}时/月"
        } else {
            "${settings.salary.monthlyPayDays}天/月"
        }
        val otRuleSummary = if (settings.salary.useCustomOvertimeRate) {
            "无视51 · 加班时薪 ¥${settings.salary.customOvertimeWindowHourlyRate.toInt()}/h"
        } else {
            "${settings.salary.weekdayMultiplier}x / ${settings.salary.weekendMultiplier}x / ${settings.salary.holidayMultiplier}x"
        }

        SectionTitle("薪资与班次规则")
        ClockInCard(cornerRadius = 20.dp, contentPadding = 0.dp) {
            SettingsActionRow(
                icon = Icons.Rounded.AccountBalanceWallet,
                iconFg = ext.violet,
                iconBg = ext.violetSoft,
                title = "薪资与加班费参数",
                subtitle = "月薪 ${formatCurrency(settings.salary.baseMonthlySalary, settings.hideSalaryAmount)} · $payBasisSummary · $otRuleSummary",
                onClick = onOpenSalaryConfig
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.Tune,
                iconFg = MaterialTheme.colorScheme.primary,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                title = "上下班班次设置",
                subtitle = "${settings.shift.shiftName} ${settings.shift.formattedRange} · ${settings.shift.formattedRestSummary} · 弹性 ${settings.shift.flexibleLateMinutes}分",
                onClick = onOpenShiftConfig
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.Schedule,
                iconFg = ext.cyan,
                iconBg = ext.cyanSoft,
                title = "标准班加班时间设置",
                subtitle = settings.shift.formattedOvertimeWindowSummary,
                onClick = onOpenOvertimeWindowConfig
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.CalendarMonth,
                iconFg = ext.green,
                iconBg = ext.greenSoft,
                title = "工作日设置",
                subtitle = "${settings.shift.formattedWorkdaysSummary} · 每周 ${settings.shift.workdays.size} 天工作日",
                onClick = onOpenWorkdaysConfig
            )
        }

        // Section 2: Local Reminders
        SectionTitle("本地定时提醒")
        ClockInCard(cornerRadius = 20.dp, contentPadding = 0.dp) {
            SettingsSwitchRow(
                icon = Icons.Rounded.NotificationsActive,
                iconFg = ext.amber,
                iconBg = ext.amberSoft,
                title = "上班打卡闹钟",
                subtitle = "工作日 %02d:%02d 本地定时提醒".format(settings.reminder.morningHour, settings.reminder.morningMinute),
                checked = settings.reminder.morningEnabled,
                onCheckedChange = onToggleMorningRemind
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsSwitchRow(
                icon = Icons.Rounded.NotificationsActive,
                iconFg = ext.green,
                iconBg = ext.greenSoft,
                title = "下班准点提醒",
                subtitle = "工作日 %02d:%02d 准点提醒".format(settings.reminder.eveningHour, settings.reminder.eveningMinute),
                checked = settings.reminder.eveningEnabled,
                onCheckedChange = onToggleEveningRemind
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsSwitchRow(
                icon = Icons.Rounded.Bolt,
                iconFg = MaterialTheme.colorScheme.primary,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                title = "打卡震动反馈",
                subtitle = "首页与桌面小组件打卡时提供触觉反馈",
                checked = settings.reminder.hapticFeedbackEnabled,
                onCheckedChange = onToggleHaptic
            )
        }

        // Section 3: Data, Backup & Appearance
        SectionTitle("本地数据与外观")
        ClockInCard(cornerRadius = 20.dp, contentPadding = 0.dp) {
            SettingsActionRow(
                icon = Icons.Rounded.Download,
                iconFg = ext.green,
                iconBg = ext.greenSoft,
                title = "导出考勤与薪资表 (CSV/Excel)",
                subtitle = "通过系统文件选择器保存至本地存储",
                onClick = onExportCsv
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.Backup,
                iconFg = MaterialTheme.colorScheme.primary,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                title = "导出本地 JSON 备份",
                subtitle = "完整备份全部历史打卡记录，换机无忧",
                onClick = onExportJsonBackup
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.Restore,
                iconFg = ext.cyan,
                iconBg = ext.cyanSoft,
                title = "从 JSON 文件恢复数据",
                subtitle = "导入先前导出的本地备份文件",
                onClick = onImportJsonBackup
            )
            HorizontalDivider(color = ext.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsActionRow(
                icon = Icons.Rounded.DarkMode,
                iconFg = MaterialTheme.colorScheme.onSurface,
                iconBg = ext.subtleSurface,
                title = "外观主题",
                subtitle = "当前：${settings.themeMode.label}（点击切换）",
                trailingText = settings.themeMode.label,
                onClick = onCycleThemeMode
            )
        }

        // Section 4: Demo Data & Maintenance
        SectionTitle("体验与数据维护")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onSeedDemoData,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("填充本月演示数据", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.red)
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("清空全部记录", fontSize = 12.sp)
            }
        }

        Text(
            text = "考勤打卡 单机版 v1.4.0 · Kotlin + Jetpack Compose + Glance",
            style = MaterialTheme.typography.labelSmall,
            color = ext.textMuted,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("确认清空所有本地记录？", fontWeight = FontWeight.Bold) },
            text = { Text("清空后无法恢复，建议先点击「导出本地 JSON 备份」保存数据。") },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.red)
                ) {
                    Text("确认清空")
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = LocalClockInColors.current.textMuted,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconFg: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    val ext = LocalClockInColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null, tint = ext.textMuted)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconFg: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalClockInColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
