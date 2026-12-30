package com.clockin.app.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.clockin.app.ClockInApplication
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.EvaluatedAttendance
import com.clockin.app.domain.model.PeriodStatsSummary
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.domain.model.SalaryEstimate
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.domain.model.StatsPeriod
import com.clockin.app.domain.model.ThemeMode
import com.clockin.app.export.LocalBackupExporter
import com.clockin.app.reminder.ReminderScheduler
import com.clockin.app.ui.components.formatHm
import com.clockin.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

data class ClockInUiState(
    val settings: AppSettings = AppSettings(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val statsPeriod: StatsPeriod = StatsPeriod.MONTH,
    val totalRecordCount: Int = 0,
    val todayEvaluated: EvaluatedAttendance? = null,
    val selectedMonthRecords: List<EvaluatedAttendance> = emptyList(),
    val selectedMonthMap: Map<LocalDate, EvaluatedAttendance> = emptyMap(),
    val selectedMonthSummary: PeriodStatsSummary = emptySummary(),
    val selectedMonthSalary: SalaryEstimate = emptySalary(),
    val periodStatsSummary: PeriodStatsSummary = emptySummary(),
    val periodSalaryEstimate: SalaryEstimate = emptySalary(),
    val allRecordsMap: Map<LocalDate, AttendanceRecord> = emptyMap()
)

private fun emptySummary(): PeriodStatsSummary = PeriodStatsSummary(
    periodLabel = "",
    expectedWorkDays = 0,
    attendedDays = 0,
    normalDays = 0,
    lateCount = 0,
    earlyLeaveCount = 0,
    missingCount = 0,
    leaveDays = 0,
    totalWorkHours = 0.0,
    averageWorkHours = 0.0,
    weekdayOvertimeHours = 0.0,
    weekendOvertimeHours = 0.0,
    holidayOvertimeHours = 0.0,
    totalOvertimeHours = 0.0,
    averageClockInText = "--:--",
    averageClockOutText = "--:--",
    attendanceRatePercent = 100.0,
    dailyTrend = emptyList()
)

private fun emptySalary(): SalaryEstimate = SalaryEstimate(
    periodMonths = 1,
    hourlyRate = 0.0,
    baseSalary = 0.0,
    weekdayOtHours = 0.0,
    weekdayOtPay = 0.0,
    weekendOtHours = 0.0,
    weekendOtPay = 0.0,
    holidayOtHours = 0.0,
    holidayOtPay = 0.0,
    totalOtHours = 0.0,
    totalOtPay = 0.0,
    totalAllowance = 0.0,
    totalDeduction = 0.0,
    estimatedTotal = 0.0
)

class ClockInViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = (application as ClockInApplication).repository

    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val statsPeriodFlow = MutableStateFlow(StatsPeriod.MONTH)

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val uiState: StateFlow<ClockInUiState> = combine(
        repository.allRecordsFlow,
        repository.settingsFlow,
        selectedMonthFlow,
        selectedDateFlow,
        statsPeriodFlow
    ) { allRecords, settings, month, calDate, period ->
        val today = LocalDate.now()
        val allMap = allRecords.associateBy { it.date }
        val todayEval = allMap[today]?.let {
            AttendanceSalaryCalculator.evaluateRecord(it, settings.shift, settings.salary, today)
        }

        // Selected Month (used by Attendance & Calendar screens)
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        val monthRaw = allRecords.filter { !it.date.isBefore(monthStart) && !it.date.isAfter(monthEnd) }
        val monthEvaluated = monthRaw
            .map { AttendanceSalaryCalculator.evaluateRecord(it, settings.shift, settings.salary, today) }
            .sortedByDescending { it.record.date }
        val monthSummary = AttendanceSalaryCalculator.calculatePeriodStats(
            periodLabel = "${month.year}年${month.monthValue}月",
            startDate = monthStart,
            endDate = monthEnd,
            records = monthRaw,
            shift = settings.shift,
            salary = settings.salary,
            today = today
        )
        val monthSalary = AttendanceSalaryCalculator.calculateSalaryEstimate(
            periodMonths = 1,
            evaluatedList = monthEvaluated,
            salary = settings.salary
        )

        // Stats Period (MONTH / QUARTER / YEAR)
        val (pLabel, pStart, pEnd, pMonths) = resolvePeriodBounds(period, month)
        val periodRaw = allRecords.filter { !it.date.isBefore(pStart) && !it.date.isAfter(pEnd) }
        val periodEvaluated = periodRaw.map {
            AttendanceSalaryCalculator.evaluateRecord(it, settings.shift, settings.salary, today)
        }
        val periodSummary = AttendanceSalaryCalculator.calculatePeriodStats(
            periodLabel = pLabel,
            startDate = pStart,
            endDate = pEnd,
            records = periodRaw,
            shift = settings.shift,
            salary = settings.salary,
            today = today
        )
        val periodSalary = AttendanceSalaryCalculator.calculateSalaryEstimate(
            periodMonths = pMonths,
            evaluatedList = periodEvaluated,
            salary = settings.salary
        )

        ClockInUiState(
            settings = settings,
            selectedMonth = month,
            selectedCalendarDate = calDate,
            statsPeriod = period,
            totalRecordCount = allRecords.size,
            todayEvaluated = todayEval,
            selectedMonthRecords = monthEvaluated,
            selectedMonthMap = monthEvaluated.associateBy { it.record.date },
            selectedMonthSummary = monthSummary,
            selectedMonthSalary = monthSalary,
            periodStatsSummary = periodSummary,
            periodSalaryEstimate = periodSalary,
            allRecordsMap = allMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ClockInUiState()
    )

    fun punchNow() {
        viewModelScope.launch {
            val result = repository.quickPunchNow()
            WidgetUpdater.updateAllWidgets(appContext)
            _toastEvents.tryEmit("${result.actionLabel}成功 · ${result.time.formatHm()}")
        }
    }

    fun saveRecord(record: AttendanceRecord) {
        viewModelScope.launch {
            repository.saveRecord(record)
            WidgetUpdater.updateAllWidgets(appContext)
            _toastEvents.tryEmit("已保存 ${record.date} 考勤记录")
        }
    }

    fun deleteRecord(date: LocalDate) {
        viewModelScope.launch {
            repository.deleteRecord(date)
            WidgetUpdater.updateAllWidgets(appContext)
            _toastEvents.tryEmit("已删除 $date 考勤记录")
        }
    }

    fun setSelectedMonth(month: YearMonth) {
        selectedMonthFlow.value = month
    }

    fun setSelectedCalendarDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun setStatsPeriod(period: StatsPeriod) {
        statsPeriodFlow.value = period
    }

    fun saveSalaryConfig(config: SalaryConfig) {
        viewModelScope.launch {
            repository.updateSalary(config)
            WidgetUpdater.updateAllWidgets(appContext)
            _toastEvents.tryEmit("薪资与加班费参数已更新")
        }
    }

    fun saveShiftConfig(config: ShiftConfig, toastMessage: String = "班次规则已保存") {
        viewModelScope.launch {
            repository.updateShift(config)
            WidgetUpdater.updateAllWidgets(appContext)
            _toastEvents.tryEmit(toastMessage)
        }
    }

    fun toggleHideSalary() {
        viewModelScope.launch {
            val next = !uiState.value.settings.hideSalaryAmount
            repository.toggleHideSalary(next)
            WidgetUpdater.updateAllWidgets(appContext)
        }
    }

    fun setMorningReminder(enabled: Boolean) {
        viewModelScope.launch {
            val updated = uiState.value.settings.reminder.copy(morningEnabled = enabled)
            repository.updateReminder(updated)
            ReminderScheduler.syncReminders(appContext, updated)
            _toastEvents.tryEmit("上班打卡提醒已${if (enabled) "开启" else "关闭"}")
        }
    }

    fun setEveningReminder(enabled: Boolean) {
        viewModelScope.launch {
            val updated = uiState.value.settings.reminder.copy(eveningEnabled = enabled)
            repository.updateReminder(updated)
            ReminderScheduler.syncReminders(appContext, updated)
            _toastEvents.tryEmit("下班准点提醒已${if (enabled) "开启" else "关闭"}")
        }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            val updated = uiState.value.settings.reminder.copy(hapticFeedbackEnabled = enabled)
            repository.updateReminder(updated)
        }
    }

    fun cycleThemeMode() {
        viewModelScope.launch {
            val next = when (uiState.value.settings.themeMode) {
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.SYSTEM
            }
            repository.updateThemeMode(next)
            _toastEvents.tryEmit("外观已切换为：${next.label}")
        }
    }

    fun seedDemoData() {
        viewModelScope.launch {
            repository.seedDemoDataForCurrentMonth()
            WidgetUpdater.updateAllWidgets(appContext)
            _toastEvents.tryEmit("已填充本月演示考勤与加班数据")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllRecords()
            WidgetUpdater.updateAllWidgets(appContext)
            _toastEvents.tryEmit("已清空全部本地考勤记录")
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val records = repository.getAllRecordsOnce()
                    val settings = repository.getSettingsOnce()
                    val csv = LocalBackupExporter.buildAttendanceCsv(records, settings)
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    true
                }.getOrDefault(false)
            }
            _toastEvents.tryEmit(if (ok) "考勤与薪资 CSV 报表导出成功" else "导出失败，请重试")
        }
    }

    fun exportJsonBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val records = repository.getAllRecordsOnce()
                    val json = LocalBackupExporter.buildJsonBackup(records)
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                }.getOrDefault(false)
            }
            _toastEvents.tryEmit(if (ok) "本地 JSON 备份保存成功" else "备份失败，请重试")
        }
    }

    fun importJsonBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                runCatching {
                    val text = appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: return@runCatching -1
                    val records = LocalBackupExporter.parseJsonBackup(text)
                    repository.importRecords(records)
                    records.size
                }.getOrDefault(-1)
            }
            if (count >= 0) {
                WidgetUpdater.updateAllWidgets(appContext)
                _toastEvents.tryEmit("成功恢复 $count 条本地考勤记录")
            } else {
                _toastEvents.tryEmit("备份文件格式无效，恢复失败")
            }
        }
    }

    private data class PeriodBounds(
        val label: String,
        val start: LocalDate,
        val end: LocalDate,
        val months: Int
    )

    private fun resolvePeriodBounds(period: StatsPeriod, anchor: YearMonth): PeriodBounds {
        return when (period) {
            StatsPeriod.MONTH -> PeriodBounds(
                label = "${anchor.year}年${anchor.monthValue}月",
                start = anchor.atDay(1),
                end = anchor.atEndOfMonth(),
                months = 1
            )
            StatsPeriod.QUARTER -> {
                val qIdx = (anchor.monthValue - 1) / 3
                val startMonth = qIdx * 3 + 1
                val endMonth = startMonth + 2
                PeriodBounds(
                    label = "${anchor.year}年 Q${qIdx + 1}",
                    start = LocalDate.of(anchor.year, startMonth, 1),
                    end = YearMonth.of(anchor.year, endMonth).atEndOfMonth(),
                    months = 3
                )
            }
            StatsPeriod.YEAR -> PeriodBounds(
                label = "${anchor.year}全年",
                start = LocalDate.of(anchor.year, 1, 1),
                end = LocalDate.of(anchor.year, 12, 31),
                months = 12
            )
        }
    }
}
