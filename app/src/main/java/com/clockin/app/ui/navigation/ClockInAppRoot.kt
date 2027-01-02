package com.clockin.app.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.clockin.app.ui.components.OvertimeWindowConfigBottomSheet
import com.clockin.app.ui.components.QuickLogBottomSheet
import com.clockin.app.ui.components.SalaryConfigBottomSheet
import com.clockin.app.ui.components.ShiftConfigBottomSheet
import com.clockin.app.ui.components.WorkdaysConfigBottomSheet
import com.clockin.app.ui.screens.AttendanceScreen
import com.clockin.app.ui.screens.CalendarScreen
import com.clockin.app.ui.screens.ClockInScreen
import com.clockin.app.ui.screens.OtherScreen
import com.clockin.app.ui.screens.StatsScreen
import com.clockin.app.ui.state.ClockInViewModel
import com.clockin.app.ui.theme.ClockInTheme
import com.clockin.app.widget.WidgetUpdater
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CLOCK_IN("打卡", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    ATTENDANCE("考勤", Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
    CALENDAR("日历", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    STATS("统计", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    OTHER("其他", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard)
}

@Composable
fun ClockInAppRoot(
    viewModel: ClockInViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(AppTab.CLOCK_IN) }
    var editingDate by remember { mutableStateOf<LocalDate?>(null) }
    var showSalarySheet by remember { mutableStateOf(false) }
    var showShiftSheet by remember { mutableStateOf(false) }
    var showOvertimeWindowSheet by remember { mutableStateOf(false) }
    var showWorkdaysSheet by remember { mutableStateOf(false) }

    // SAF File Launchers (zero storage permissions needed on Android 10-15)
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvToUri(uri)
    }

    val jsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportJsonBackupToUri(uri)
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importJsonBackupFromUri(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    ClockInTheme(themeMode = uiState.settings.themeMode) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    AppTab.CLOCK_IN -> ClockInScreen(
                        todayEvaluated = uiState.todayEvaluated,
                        monthSalaryEstimate = uiState.selectedMonthSalary,
                        settings = uiState.settings,
                        onPunchNow = { viewModel.punchNow() },
                        onOpenQuickLog = { date -> editingDate = date },
                        onJumpToStats = { currentTab = AppTab.STATS },
                        onJumpToWidgets = { currentTab = AppTab.OTHER }
                    )

                    AppTab.ATTENDANCE -> AttendanceScreen(
                        selectedMonth = uiState.selectedMonth,
                        monthRecords = uiState.selectedMonthRecords,
                        monthSummary = uiState.selectedMonthSummary,
                        monthSalary = uiState.selectedMonthSalary,
                        settings = uiState.settings,
                        onMonthChange = { viewModel.setSelectedMonth(it) },
                        onEditDate = { date -> editingDate = date }
                    )

                    AppTab.CALENDAR -> CalendarScreen(
                        selectedMonth = uiState.selectedMonth,
                        selectedDate = uiState.selectedCalendarDate,
                        monthRecordsMap = uiState.selectedMonthMap,
                        settings = uiState.settings,
                        onMonthChange = { viewModel.setSelectedMonth(it) },
                        onSelectDate = { viewModel.setSelectedCalendarDate(it) },
                        onEditDate = { date -> editingDate = date }
                    )

                    AppTab.STATS -> StatsScreen(
                        selectedMonth = uiState.selectedMonth,
                        period = uiState.statsPeriod,
                        summary = uiState.periodStatsSummary,
                        salaryEstimate = uiState.periodSalaryEstimate,
                        settings = uiState.settings,
                        onMonthChange = { viewModel.setSelectedMonth(it) },
                        onPeriodChange = { viewModel.setStatsPeriod(it) },
                        onToggleHideSalary = { viewModel.toggleHideSalary() },
                        onOpenSalaryConfig = { showSalarySheet = true },
                        onExportCsv = {
                            csvExportLauncher.launch("考勤与薪资报表_${uiState.selectedMonth}.csv")
                        }
                    )

                    AppTab.OTHER -> OtherScreen(
                        totalRecordCount = uiState.totalRecordCount,
                        settings = uiState.settings,
                        onOpenSalaryConfig = { showSalarySheet = true },
                        onOpenShiftConfig = { showShiftSheet = true },
                        onOpenOvertimeWindowConfig = { showOvertimeWindowSheet = true },
                        onOpenWorkdaysConfig = { showWorkdaysSheet = true },
                        onPinWidget = { option ->
                            val ok = WidgetUpdater.requestPinWidget(context, option)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (ok) "请在系统弹窗中确认添加「${option.title}」到桌面"
                                    else "当前桌面启动器不支持直接固定，请长按手机桌面空白处手动添加「考勤打卡」小组件"
                                )
                            }
                        },
                        onToggleMorningRemind = { viewModel.setMorningReminder(it) },
                        onToggleEveningRemind = { viewModel.setEveningReminder(it) },
                        onToggleHaptic = { viewModel.setHapticFeedback(it) },
                        onCycleThemeMode = { viewModel.cycleThemeMode() },
                        onExportCsv = {
                            csvExportLauncher.launch("考勤与薪资报表_${uiState.selectedMonth}.csv")
                        },
                        onExportJsonBackup = {
                            jsonBackupLauncher.launch("考勤打卡备份_${LocalDate.now()}.json")
                        },
                        onImportJsonBackup = {
                            jsonRestoreLauncher.launch(arrayOf("application/json", "text/plain"))
                        }
                    )
                }
            }
        }

        // Modal Bottom Sheets
        editingDate?.let { date ->
            QuickLogBottomSheet(
                targetDate = date,
                existingRecord = uiState.allRecordsMap[date],
                ignore51Enabled = uiState.settings.salary.useCustomOvertimeRate,
                onDismiss = { editingDate = null },
                onSave = { rec ->
                    viewModel.saveRecord(rec)
                    editingDate = null
                },
                onDelete = { delDate ->
                    viewModel.deleteRecord(delDate)
                    editingDate = null
                }
            )
        }

        if (showSalarySheet) {
            SalaryConfigBottomSheet(
                current = uiState.settings.salary,
                onDismiss = { showSalarySheet = false },
                onSave = { cfg ->
                    viewModel.saveSalaryConfig(cfg)
                    showSalarySheet = false
                }
            )
        }

        if (showShiftSheet) {
            ShiftConfigBottomSheet(
                current = uiState.settings.shift,
                onDismiss = { showShiftSheet = false },
                onSave = { cfg ->
                    viewModel.saveShiftConfig(cfg, "班次与休息时间已保存")
                    showShiftSheet = false
                }
            )
        }

        if (showOvertimeWindowSheet) {
            OvertimeWindowConfigBottomSheet(
                current = uiState.settings.shift,
                onDismiss = { showOvertimeWindowSheet = false },
                onSave = { cfg ->
                    viewModel.saveShiftConfig(cfg, "标准班加班时间已保存")
                    showOvertimeWindowSheet = false
                }
            )
        }

        if (showWorkdaysSheet) {
            WorkdaysConfigBottomSheet(
                current = uiState.settings.shift,
                onDismiss = { showWorkdaysSheet = false },
                onSave = { cfg ->
                    viewModel.saveShiftConfig(cfg, "工作日设置已保存")
                    showWorkdaysSheet = false
                }
            )
        }
    }
}
