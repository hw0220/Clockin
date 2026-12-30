package com.clockin.app.domain.calculator

import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.DailyTrendPoint
import com.clockin.app.domain.model.DayStatus
import com.clockin.app.domain.model.EvaluatedAttendance
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.PeriodStatsSummary
import com.clockin.app.domain.model.RecordType
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.domain.model.SalaryEstimate
import com.clockin.app.domain.model.ShiftConfig
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.roundToInt

object AttendanceSalaryCalculator {

    fun isWeekend(date: LocalDate): Boolean =
        date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

    fun multiplierFor(type: OvertimeRateType, config: SalaryConfig): Double = when (type) {
        OvertimeRateType.NONE -> 0.0
        OvertimeRateType.WEEKDAY -> config.weekdayMultiplier
        OvertimeRateType.WEEKEND -> config.weekendMultiplier
        OvertimeRateType.HOLIDAY -> config.holidayMultiplier
    }

    fun evaluateRecord(
        record: AttendanceRecord,
        shift: ShiftConfig,
        salary: SalaryConfig,
        today: LocalDate = LocalDate.now()
    ): EvaluatedAttendance {
        if (record.recordType == RecordType.PAID_LEAVE || record.recordType == RecordType.UNPAID_LEAVE) {
            val isPaid = record.recordType == RecordType.PAID_LEAVE
            val deduction = if (isPaid) 0.0 else salary.dailyRate
            val badge = if (isPaid) "带薪休假" else "事假/病假"
            return EvaluatedAttendance(
                record = record,
                status = DayStatus.LEAVE,
                statusBadge = badge,
                workHours = if (isPaid) salary.dailyStandardHours else 0.0,
                overtimeHours = 0.0,
                effectiveOvertimeRate = OvertimeRateType.NONE,
                estimatedOvertimePay = 0.0,
                lateMinutes = 0,
                earlyLeaveMinutes = 0,
                leaveDeduction = deduction
            )
        }

        val weekend = isWeekend(record.date)
        val clockIn = record.clockInTime
        val clockOut = record.clockOutTime

        // Weekend or pure overtime-only log
        if (record.recordType == RecordType.OVERTIME_ONLY || (weekend && (clockIn != null || record.manualOvertimeHours > 0.0))) {
            val rawHours = when {
                record.manualOvertimeHours > 0.0 -> record.manualOvertimeHours
                clockIn != null && clockOut != null -> {
                    val mins = max(0L, Duration.between(clockIn, clockOut).toMinutes())
                    roundHalfHour(mins / 60.0)
                }
                else -> 0.0
            }
            val rateType = when {
                record.overtimeRateType != OvertimeRateType.NONE -> record.overtimeRateType
                weekend -> OvertimeRateType.WEEKEND
                else -> OvertimeRateType.WEEKDAY
            }
            val pay = rawHours * salary.hourlyRate * multiplierFor(rateType, salary)
            return EvaluatedAttendance(
                record = record,
                status = DayStatus.OVERTIME,
                statusBadge = "${rateType.label} ${formatHours(rawHours)}h",
                workHours = rawHours,
                overtimeHours = rawHours,
                effectiveOvertimeRate = rateType,
                estimatedOvertimePay = pay,
                lateMinutes = 0,
                earlyLeaveMinutes = 0,
                leaveDeduction = 0.0
            )
        }

        // Regular weekday work attendance
        val lateMin = if (clockIn != null) {
            val diff = Duration.between(shift.startTime, clockIn).toMinutes().toInt()
            if (diff > shift.flexibleLateMinutes) diff else 0
        } else 0

        val earlyMin = if (clockOut != null) {
            val diff = Duration.between(clockOut, shift.endTime).toMinutes().toInt()
            if (diff > 0) diff else 0
        } else 0

        val workHours = if (clockIn != null && clockOut != null) {
            val totalMins = max(0L, Duration.between(clockIn, clockOut).toMinutes())
            val adjustedMins = if (totalMins > shift.lunchBreakMinutes + 180) {
                totalMins - shift.lunchBreakMinutes
            } else {
                totalMins
            }
            roundOneDecimal(adjustedMins / 60.0)
        } else 0.0

        val autoOtHours = if (clockOut != null) {
            val extraMins = Duration.between(shift.endTime, clockOut).toMinutes()
            if (extraMins >= shift.overtimeThresholdMinutes) {
                roundHalfHour(extraMins / 60.0)
            } else 0.0
        } else 0.0

        val otHours = if (record.manualOvertimeHours > 0.0) record.manualOvertimeHours else autoOtHours
        val otRateType = when {
            otHours <= 0.0 -> OvertimeRateType.NONE
            record.overtimeRateType != OvertimeRateType.NONE -> record.overtimeRateType
            else -> OvertimeRateType.WEEKDAY
        }
        val otPay = otHours * salary.hourlyRate * multiplierFor(otRateType, salary)

        val isMissingPunch = (clockIn != null && clockOut == null && record.date.isBefore(today)) ||
            (clockIn == null && clockOut != null)

        val (status, badge) = when {
            isMissingPunch -> DayStatus.MISSING to if (clockOut == null) "下班漏打卡" else "上班漏打卡"
            lateMin > 0 -> DayStatus.LATE to "迟到 ${lateMin}分钟"
            earlyMin > 0 -> DayStatus.EARLY_LEAVE to "早退 ${earlyMin}分钟"
            otHours > 0.0 -> DayStatus.OVERTIME to "加班 ${formatHours(otHours)}h"
            clockIn != null && clockOut == null -> DayStatus.NORMAL to "出勤中"
            clockIn != null -> DayStatus.NORMAL to "正常出勤"
            else -> DayStatus.REST to "无记录"
        }

        val penalty = if (lateMin > 0) salary.latePenaltyPerTime else 0.0

        return EvaluatedAttendance(
            record = record,
            status = status,
            statusBadge = badge,
            workHours = workHours,
            overtimeHours = otHours,
            effectiveOvertimeRate = otRateType,
            estimatedOvertimePay = otPay,
            lateMinutes = lateMin,
            earlyLeaveMinutes = earlyMin,
            leaveDeduction = penalty
        )
    }

    fun calculatePeriodStats(
        periodLabel: String,
        startDate: LocalDate,
        endDate: LocalDate,
        records: List<AttendanceRecord>,
        shift: ShiftConfig,
        salary: SalaryConfig,
        today: LocalDate = LocalDate.now()
    ): PeriodStatsSummary {
        val evaluated = records
            .filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
            .map { evaluateRecord(it, shift, salary, today) }
            .sortedBy { it.record.date }

        var expectedWorkDays = 0
        var cursor = startDate
        val effectiveEnd = if (endDate.isAfter(today)) today else endDate
        while (!cursor.isAfter(effectiveEnd)) {
            if (!isWeekend(cursor)) expectedWorkDays++
            cursor = cursor.plusDays(1)
        }

        val attendedDays = evaluated.count {
            it.record.recordType == RecordType.WORK &&
                (it.record.clockInTime != null || it.record.clockOutTime != null)
        }
        val normalDays = evaluated.count { it.status == DayStatus.NORMAL || it.status == DayStatus.OVERTIME }
        val lateCount = evaluated.count { it.status == DayStatus.LATE }
        val earlyCount = evaluated.count { it.status == DayStatus.EARLY_LEAVE }
        val missingCount = evaluated.count { it.status == DayStatus.MISSING }
        val leaveDays = evaluated.count { it.status == DayStatus.LEAVE }

        val totalWorkHours = roundOneDecimal(evaluated.sumOf { it.workHours })
        val countedWorkDays = evaluated.count { it.workHours > 0.0 }
        val avgWorkHours = if (countedWorkDays > 0) roundOneDecimal(totalWorkHours / countedWorkDays) else 0.0

        val wdOt = roundOneDecimal(
            evaluated.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKDAY }.sumOf { it.overtimeHours }
        )
        val weOt = roundOneDecimal(
            evaluated.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKEND }.sumOf { it.overtimeHours }
        )
        val hdOt = roundOneDecimal(
            evaluated.filter { it.effectiveOvertimeRate == OvertimeRateType.HOLIDAY }.sumOf { it.overtimeHours }
        )
        val totalOt = roundOneDecimal(wdOt + weOt + hdOt)

        val clockIns = evaluated.mapNotNull { it.record.clockInTime }
        val clockOuts = evaluated.mapNotNull { it.record.clockOutTime }

        val attendanceRate = if (expectedWorkDays > 0) {
            roundOneDecimal(((attendedDays + leaveDays).coerceAtMost(expectedWorkDays) * 100.0) / expectedWorkDays)
        } else 100.0

        val trend = evaluated.takeLast(7).map { ev ->
            DailyTrendPoint(
                date = ev.record.date,
                label = "${ev.record.date.monthValue}/${ev.record.date.dayOfMonth}",
                hours = ev.workHours,
                status = ev.status,
                overtimePay = ev.estimatedOvertimePay
            )
        }

        return PeriodStatsSummary(
            periodLabel = periodLabel,
            expectedWorkDays = expectedWorkDays,
            attendedDays = attendedDays,
            normalDays = normalDays,
            lateCount = lateCount,
            earlyLeaveCount = earlyCount,
            missingCount = missingCount,
            leaveDays = leaveDays,
            totalWorkHours = totalWorkHours,
            averageWorkHours = avgWorkHours,
            weekdayOvertimeHours = wdOt,
            weekendOvertimeHours = weOt,
            holidayOvertimeHours = hdOt,
            totalOvertimeHours = totalOt,
            averageClockInText = averageTimeString(clockIns),
            averageClockOutText = averageTimeString(clockOuts),
            attendanceRatePercent = attendanceRate,
            dailyTrend = trend
        )
    }

    fun calculateSalaryEstimate(
        periodMonths: Int,
        evaluatedList: List<EvaluatedAttendance>,
        salary: SalaryConfig
    ): SalaryEstimate {
        val hourly = salary.hourlyRate
        val wdHours = roundOneDecimal(
            evaluatedList.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKDAY }.sumOf { it.overtimeHours }
        )
        val weHours = roundOneDecimal(
            evaluatedList.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKEND }.sumOf { it.overtimeHours }
        )
        val hdHours = roundOneDecimal(
            evaluatedList.filter { it.effectiveOvertimeRate == OvertimeRateType.HOLIDAY }.sumOf { it.overtimeHours }
        )

        val wdPay = (wdHours * hourly * salary.weekdayMultiplier).roundToInt().toDouble()
        val wePay = (weHours * hourly * salary.weekendMultiplier).roundToInt().toDouble()
        val hdPay = (hdHours * hourly * salary.holidayMultiplier).roundToInt().toDouble()
        val totalOtPay = wdPay + wePay + hdPay
        val totalOtHours = roundOneDecimal(wdHours + weHours + hdHours)

        val base = (salary.baseMonthlySalary * periodMonths).roundToInt().toDouble()
        val allowance = (salary.monthlyAllowance * periodMonths).roundToInt().toDouble()
        val deduction = evaluatedList.sumOf { it.leaveDeduction }.roundToInt().toDouble()
        val estimatedTotal = max(0.0, base + totalOtPay + allowance - deduction)

        return SalaryEstimate(
            periodMonths = periodMonths,
            hourlyRate = roundOneDecimal(hourly),
            baseSalary = base,
            weekdayOtHours = wdHours,
            weekdayOtPay = wdPay,
            weekendOtHours = weHours,
            weekendOtPay = wePay,
            holidayOtHours = hdHours,
            holidayOtPay = hdPay,
            totalOtHours = totalOtHours,
            totalOtPay = totalOtPay,
            totalAllowance = allowance,
            totalDeduction = deduction,
            estimatedTotal = estimatedTotal
        )
    }

    private fun averageTimeString(times: List<LocalTime>): String {
        if (times.isEmpty()) return "--:--"
        val avgMinutes = times.map { it.hour * 60 + it.minute }.average().roundToInt()
        val h = (avgMinutes / 60).coerceIn(0, 23)
        val m = (avgMinutes % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }

    private fun roundOneDecimal(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun roundHalfHour(hours: Double): Double = (hours * 2.0).roundToInt() / 2.0

    fun formatHours(hours: Double): String {
        return if (hours % 1.0 == 0.0) hours.toInt().toString() else "%.1f".format(hours)
    }
}
