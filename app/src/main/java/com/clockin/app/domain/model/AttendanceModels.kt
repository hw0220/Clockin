package com.clockin.app.domain.model

import java.time.LocalDate
import java.time.LocalTime

enum class RecordType(val label: String) {
    WORK("工作出勤"),
    OVERTIME_ONLY("休息日加班"),
    PAID_LEAVE("带薪休假"),
    UNPAID_LEAVE("事假/病假")
}

enum class OvertimeRateType(val label: String, val defaultMultiplier: Double) {
    NONE("无加班", 1.0),
    WEEKDAY("平日加班", 1.5),
    WEEKEND("周末加班", 2.0),
    HOLIDAY("法定节假日", 3.0)
}

enum class DayStatus(val label: String) {
    NORMAL("正常出勤"),
    OVERTIME("加班"),
    LATE("迟到"),
    EARLY_LEAVE("早退"),
    MISSING("漏打卡"),
    LEAVE("请假/调休"),
    REST("休息日"),
    FUTURE("待出勤")
}

enum class StatsPeriod(val label: String) {
    MONTH("月度"),
    QUARTER("季度"),
    YEAR("年度")
}

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色模式"),
    DARK("深色模式")
}

data class AttendanceRecord(
    val date: LocalDate,
    val clockInTime: LocalTime? = null,
    val clockOutTime: LocalTime? = null,
    val recordType: RecordType = RecordType.WORK,
    val manualOvertimeHours: Double = 0.0,
    val overtimeRateType: OvertimeRateType = OvertimeRateType.NONE,
    val leaveHours: Double = 0.0,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class EvaluatedAttendance(
    val record: AttendanceRecord,
    val status: DayStatus,
    val statusBadge: String,
    val workHours: Double,
    val regularWorkHours: Double = workHours,
    val overtimeHours: Double,
    val effectiveOvertimeRate: OvertimeRateType,
    val estimatedOvertimePay: Double,
    val lateMinutes: Int,
    val earlyLeaveMinutes: Int,
    val leaveDeduction: Double,
    val leaveHours: Double = 0.0
)

data class PeriodStatsSummary(
    val periodLabel: String,
    val expectedWorkDays: Int,
    val attendedDays: Int,
    val normalDays: Int,
    val lateCount: Int,
    val earlyLeaveCount: Int,
    val totalLateMinutes: Int = 0,
    val totalEarlyLeaveMinutes: Int = 0,
    val missingCount: Int,
    val leaveDays: Int,
    val leaveHours: Double = 0.0,
    val totalWorkHours: Double,
    val averageWorkHours: Double,
    val weekdayOvertimeHours: Double,
    val weekendOvertimeHours: Double,
    val holidayOvertimeHours: Double,
    val totalOvertimeHours: Double,
    val averageClockInText: String,
    val averageClockOutText: String,
    val attendanceRatePercent: Double,
    val dailyTrend: List<DailyTrendPoint>
)

data class DailyTrendPoint(
    val date: LocalDate,
    val label: String,
    val hours: Double,
    val status: DayStatus,
    val overtimePay: Double
)
