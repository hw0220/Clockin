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
import kotlin.math.min
import kotlin.math.roundToInt

object AttendanceSalaryCalculator {

    fun isWeekend(date: LocalDate): Boolean =
        date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

    fun isRestDay(date: LocalDate, shift: ShiftConfig): Boolean =
        shift.isRestDay(date)

    fun multiplierFor(type: OvertimeRateType, config: SalaryConfig): Double = when (type) {
        OvertimeRateType.NONE -> 0.0
        OvertimeRateType.WEEKDAY -> config.weekdayMultiplier
        OvertimeRateType.WEEKEND -> config.weekendMultiplier
        OvertimeRateType.HOLIDAY -> config.holidayMultiplier
    }

    fun overlapMinutes(startMin: Int, endMin: Int, intervals: List<Pair<Int, Int>>): Int {
        if (endMin <= startMin || intervals.isEmpty()) return 0
        var sum = 0
        for ((s, e) in intervals) {
            val os = max(startMin, s)
            val oe = min(endMin, e)
            if (oe > os) sum += (oe - os)
        }
        return sum
    }

    fun subtractIntervals(
        base: List<Pair<Int, Int>>,
        sub: List<Pair<Int, Int>>
    ): List<Pair<Int, Int>> {
        if (base.isEmpty() || sub.isEmpty()) return base
        var result = base
        for ((ss, se) in sub) {
            val next = mutableListOf<Pair<Int, Int>>()
            for ((a, b) in result) {
                if (se <= a || ss >= b) {
                    next.add(a to b)
                } else {
                    if (ss > a) next.add(a to ss)
                    if (se < b) next.add(se to b)
                }
            }
            result = next
        }
        return result
    }

    fun calculateWorkdayOvertimeMinutes(
        clockIn: LocalTime?,
        clockOut: LocalTime?,
        shift: ShiftConfig
    ): Int {
        if (clockOut == null) return 0
        val mergedRest = ShiftConfig.mergeValidRanges(shift.restPeriods)
        val outMin = toMinutesOfDay(clockOut)

        return if (shift.overtimeWindowEnabled && shift.overtimePeriods.isNotEmpty()) {
            val inMin = clockIn?.let { toMinutesOfDay(it) } ?: return 0
            if (outMin <= inMin) return 0
            val mergedOt = ShiftConfig.mergeValidRanges(shift.overtimePeriods)
            val cleanOt = subtractIntervals(mergedOt, mergedRest)
            overlapMinutes(inMin, outMin, cleanOt)
        } else {
            val shiftEndMin = shift.endHour * 60 + shift.endMinute
            if (outMin <= shiftEndMin) return 0
            val cleanAfterEnd = subtractIntervals(listOf(shiftEndMin to outMin), mergedRest)
            cleanAfterEnd.sumOf { it.second - it.first }
        }
    }

    fun evaluateRecord(
        record: AttendanceRecord,
        shift: ShiftConfig,
        salary: SalaryConfig,
        today: LocalDate = LocalDate.now()
    ): EvaluatedAttendance {
        if (record.recordType == RecordType.PAID_LEAVE || record.recordType == RecordType.UNPAID_LEAVE) {
            val isPaid = record.recordType == RecordType.PAID_LEAVE
            val effectiveLeaveHours = if (record.leaveHours > 0.0) record.leaveHours else salary.dailyStandardHours
            val deduction = if (isPaid) 0.0 else salary.hourlyRate * effectiveLeaveHours
            val badge = if (isPaid) "带薪休假 ${formatDuration(effectiveLeaveHours)}" else "事假/病假 ${formatDuration(effectiveLeaveHours)}"
            return EvaluatedAttendance(
                record = record,
                status = DayStatus.LEAVE,
                statusBadge = badge,
                workHours = if (isPaid) effectiveLeaveHours else 0.0,
                regularWorkHours = 0.0,
                overtimeHours = 0.0,
                effectiveOvertimeRate = OvertimeRateType.NONE,
                estimatedOvertimePay = 0.0,
                lateMinutes = 0,
                earlyLeaveMinutes = 0,
                leaveDeduction = deduction,
                leaveHours = effectiveLeaveHours
            )
        }

        val restDay = isRestDay(record.date, shift)
        val mergedRest = ShiftConfig.mergeValidRanges(shift.restPeriods)
        val clockIn = record.clockInTime
        val clockOut = record.clockOutTime

        // Non-workday (rest day) or pure overtime-only log
        if (record.recordType == RecordType.OVERTIME_ONLY || (restDay && (clockIn != null || record.manualOvertimeHours > 0.0))) {
            val rawHours = when {
                record.manualOvertimeHours > 0.0 -> record.manualOvertimeHours
                clockIn != null && clockOut != null -> {
                    val inMin = toMinutesOfDay(clockIn)
                    val outMin = toMinutesOfDay(clockOut)
                    val rawSpan = max(0, outMin - inMin)
                    val restDeduct = overlapMinutes(inMin, outMin, mergedRest)
                    val netMins = max(0, rawSpan - restDeduct)
                    roundHalfHour(netMins / 60.0)
                }
                else -> 0.0
            }
            val rateType = when {
                record.overtimeRateType != OvertimeRateType.NONE -> record.overtimeRateType
                restDay -> OvertimeRateType.WEEKEND
                else -> OvertimeRateType.WEEKDAY
            }

            // 「无视51」开启时：休息日/节假日打卡仅计入出勤工时，不计入加班时长与加班费；
            // 工作日纯加班记录仅统计落入加班时间段内的时长。
            if (salary.useCustomOvertimeRate) {
                if (restDay || rateType == OvertimeRateType.WEEKEND || rateType == OvertimeRateType.HOLIDAY) {
                    val isMissing = (clockIn != null && clockOut == null && record.date.isBefore(today)) ||
                        (clockIn == null && clockOut != null)
                    val (st, bg) = when {
                        isMissing -> DayStatus.MISSING to if (clockOut == null) "下班漏打卡" else "上班漏打卡"
                        clockIn != null && clockOut == null -> DayStatus.NORMAL to "出勤中"
                        else -> DayStatus.NORMAL to "出勤 ${formatDuration(rawHours)}"
                    }
                    return EvaluatedAttendance(
                        record = record,
                        status = st,
                        statusBadge = bg,
                        workHours = rawHours,
                        regularWorkHours = rawHours,
                        overtimeHours = 0.0,
                        effectiveOvertimeRate = OvertimeRateType.NONE,
                        estimatedOvertimePay = 0.0,
                        lateMinutes = 0,
                        earlyLeaveMinutes = 0,
                        leaveDeduction = 0.0,
                        leaveHours = record.leaveHours.coerceAtLeast(0.0)
                    )
                }
                val useOvertimeWindow = shift.overtimeWindowEnabled && shift.overtimePeriods.isNotEmpty()
                val inWindowMins = if (useOvertimeWindow && clockIn != null && clockOut != null) {
                    calculateWorkdayOvertimeMinutes(clockIn, clockOut, shift)
                } else 0
                val inWindowHours = when {
                    record.manualOvertimeHours > 0.0 -> record.manualOvertimeHours
                    inWindowMins >= shift.overtimeThresholdMinutes -> floorStepMinutes(inWindowMins, shift.overtimeStepMinutes) / 60.0
                    else -> 0.0
                }
                val effectiveRate = if (inWindowHours > 0.0) OvertimeRateType.WEEKDAY else OvertimeRateType.NONE
                val pay = inWindowHours * salary.effectiveOvertimeHourlyRate(effectiveRate, inOvertimeWindow = inWindowHours > 0.0)
                return EvaluatedAttendance(
                    record = record,
                    status = if (inWindowHours > 0.0) DayStatus.OVERTIME else DayStatus.NORMAL,
                    statusBadge = if (inWindowHours > 0.0) "加班 ${formatDuration(inWindowHours)}" else "出勤 ${formatDuration(rawHours)}",
                    workHours = rawHours,
                    regularWorkHours = 0.0,
                    overtimeHours = inWindowHours,
                    effectiveOvertimeRate = effectiveRate,
                    estimatedOvertimePay = pay,
                    lateMinutes = 0,
                    earlyLeaveMinutes = 0,
                    leaveDeduction = 0.0,
                    leaveHours = record.leaveHours.coerceAtLeast(0.0)
                )
            }

            val otHourlyRate = salary.effectiveOvertimeHourlyRate(rateType, inOvertimeWindow = false)
            val pay = rawHours * otHourlyRate
            return EvaluatedAttendance(
                record = record,
                status = DayStatus.OVERTIME,
                statusBadge = "${rateType.label} ${formatDuration(rawHours)}",
                workHours = rawHours,
                regularWorkHours = 0.0,
                overtimeHours = rawHours,
                effectiveOvertimeRate = rateType,
                estimatedOvertimePay = pay,
                lateMinutes = 0,
                earlyLeaveMinutes = 0,
                leaveDeduction = 0.0,
                leaveHours = record.leaveHours.coerceAtLeast(0.0)
            )
        }

        // Regular workday attendance
        val lateMin = if (clockIn != null) {
            val diffSec = Duration.between(shift.startTime, clockIn).seconds
            if (diffSec > shift.flexibleLateMinutes * 60L) {
                ((diffSec + 59L) / 60L).toInt()
            } else 0
        } else 0

        val earlyMin = if (clockOut != null) {
            val diffSec = Duration.between(clockOut, shift.endTime).seconds
            if (diffSec > 0L) ((diffSec + 59L) / 60L).toInt() else 0
        } else 0

        val regularWorkHours = if (clockIn != null && clockOut != null) {
            val inMin = toMinutesOfDay(clockIn)
            val outMin = toMinutesOfDay(clockOut)
            val shiftStartMin = shift.startHour * 60 + shift.startMinute
            val shiftEndMin = shift.endHour * 60 + shift.endMinute
            val effStart = max(inMin, shiftStartMin)
            val effEnd = min(outMin, shiftEndMin)
            if (effEnd > effStart) {
                val span = effEnd - effStart
                val restInShift = overlapMinutes(effStart, effEnd, mergedRest)
                roundToMinuteHours(max(0, span - restInShift) / 60.0)
            } else 0.0
        } else 0.0

        val useOvertimeWindow = shift.overtimeWindowEnabled && shift.overtimePeriods.isNotEmpty()
        val autoOtMins = calculateWorkdayOvertimeMinutes(clockIn, clockOut, shift)
        val autoOtHours = if (autoOtMins >= shift.overtimeThresholdMinutes) {
            floorStepMinutes(autoOtMins, shift.overtimeStepMinutes) / 60.0
        } else 0.0

        val rawOtHours = if (record.manualOvertimeHours > 0.0) record.manualOvertimeHours else autoOtHours
        val rawOtRateType = when {
            rawOtHours <= 0.0 -> OvertimeRateType.NONE
            record.overtimeRateType != OvertimeRateType.NONE -> record.overtimeRateType
            else -> OvertimeRateType.WEEKDAY
        }
        val inOvertimeWindow = useOvertimeWindow && rawOtRateType == OvertimeRateType.WEEKDAY && record.manualOvertimeHours <= 0.0
        val allowWeekdayOtUnderIgnore51 = rawOtRateType == OvertimeRateType.WEEKDAY &&
            rawOtHours > 0.0 &&
            (useOvertimeWindow || record.manualOvertimeHours > 0.0)

        val (otHours, otRateType, otPay) = if (salary.useCustomOvertimeRate) {
            if (allowWeekdayOtUnderIgnore51) {
                val rate = salary.effectiveOvertimeHourlyRate(OvertimeRateType.WEEKDAY, inOvertimeWindow = true)
                Triple(rawOtHours, OvertimeRateType.WEEKDAY, rawOtHours * rate)
            } else {
                Triple(0.0, OvertimeRateType.NONE, 0.0)
            }
        } else {
            val rate = salary.effectiveOvertimeHourlyRate(rawOtRateType, inOvertimeWindow = inOvertimeWindow)
            Triple(rawOtHours, rawOtRateType, rawOtHours * rate)
        }

        val workHours = roundToMinuteHours(regularWorkHours + otHours)
        val partialLeaveHours = record.leaveHours.coerceAtLeast(0.0)

        val isMissingPunch = (clockIn != null && clockOut == null && record.date.isBefore(today)) ||
            (clockIn == null && clockOut != null)

        val (status, badge) = when {
            isMissingPunch -> DayStatus.MISSING to if (clockOut == null) "下班漏打卡" else "上班漏打卡"
            lateMin > 0 -> DayStatus.LATE to "迟到 ${lateMin}分钟"
            earlyMin > 0 -> DayStatus.EARLY_LEAVE to "早退 ${earlyMin}分钟"
            otHours > 0.0 -> DayStatus.OVERTIME to "加班 ${formatDuration(otHours)}"
            clockIn != null && clockOut == null -> DayStatus.NORMAL to "出勤中"
            clockIn != null -> DayStatus.NORMAL to "正常出勤"
            partialLeaveHours > 0.0 -> DayStatus.LEAVE to "请假 ${formatDuration(partialLeaveHours)}"
            else -> DayStatus.REST to "无记录"
        }

        val penalty = if (lateMin > 0) salary.latePenaltyPerTime else 0.0

        return EvaluatedAttendance(
            record = record,
            status = status,
            statusBadge = badge,
            workHours = workHours,
            regularWorkHours = regularWorkHours,
            overtimeHours = otHours,
            effectiveOvertimeRate = otRateType,
            estimatedOvertimePay = otPay,
            lateMinutes = lateMin,
            earlyLeaveMinutes = earlyMin,
            leaveDeduction = penalty,
            leaveHours = partialLeaveHours
        )
    }

    fun isFullStandardShift(eval: EvaluatedAttendance, standardHours: Double = 8.0): Boolean {
        val target = if (standardHours > 0.0) standardHours else 8.0
        return eval.regularWorkHours >= target - 1e-4
    }

    /**
     * 严格「正常」判定：标准班上满 8 小时（或配置的 dailyStandardHours），
     * 且无加班、无迟到、无早退、无请假/休假、无漏卡。
     */
    fun isPureNormalAttendance(eval: EvaluatedAttendance, standardHours: Double = 8.0): Boolean {
        if (!isFullStandardShift(eval, standardHours)) return false
        val hasOvertime = eval.overtimeHours > 0.0 || eval.status == DayStatus.OVERTIME
        val hasLateOrEarly = eval.lateMinutes > 0 || eval.earlyLeaveMinutes > 0 ||
            eval.status == DayStatus.LATE || eval.status == DayStatus.EARLY_LEAVE
        val hasLeave = eval.leaveHours > 0.0 || eval.status == DayStatus.LEAVE ||
            eval.record.recordType == RecordType.PAID_LEAVE || eval.record.recordType == RecordType.UNPAID_LEAVE
        val hasMissing = eval.status == DayStatus.MISSING
        val isRestOrFuture = eval.status == DayStatus.REST || eval.status == DayStatus.FUTURE
        return !hasOvertime && !hasLateOrEarly && !hasLeave && !hasMissing && !isRestOrFuture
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
            if (!isRestDay(cursor, shift)) expectedWorkDays++
            cursor = cursor.plusDays(1)
        }

        val attendedDays = evaluated.count {
            it.record.recordType == RecordType.WORK &&
                (it.record.clockInTime != null || it.record.clockOutTime != null)
        }
        val normalDays = evaluated.count { isPureNormalAttendance(it, salary.dailyStandardHours) }
        val lateCount = evaluated.count { it.lateMinutes > 0 || it.status == DayStatus.LATE }
        val earlyCount = evaluated.count { it.earlyLeaveMinutes > 0 || it.status == DayStatus.EARLY_LEAVE }
        val totalLateMins = evaluated.sumOf { it.lateMinutes }
        val totalEarlyMins = evaluated.sumOf { it.earlyLeaveMinutes }
        val missingCount = evaluated.count { it.status == DayStatus.MISSING }
        val leaveDays = evaluated.count { it.status == DayStatus.LEAVE }
        val totalLeaveHours = roundToMinuteHours(evaluated.sumOf { it.leaveHours })

        val totalWorkHours = roundToMinuteHours(evaluated.sumOf { it.workHours })
        val countedWorkDays = evaluated.count { it.workHours > 0.0 }
        val avgWorkHours = if (countedWorkDays > 0) roundToMinuteHours(totalWorkHours / countedWorkDays) else 0.0

        val wdOt = roundToMinuteHours(
            evaluated.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKDAY }.sumOf { it.overtimeHours }
        )
        val weOt = roundToMinuteHours(
            evaluated.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKEND }.sumOf { it.overtimeHours }
        )
        val hdOt = roundToMinuteHours(
            evaluated.filter { it.effectiveOvertimeRate == OvertimeRateType.HOLIDAY }.sumOf { it.overtimeHours }
        )
        val totalOt = roundToMinuteHours(wdOt + weOt + hdOt)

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
            totalLateMinutes = totalLateMins,
            totalEarlyLeaveMinutes = totalEarlyMins,
            missingCount = missingCount,
            leaveDays = leaveDays,
            leaveHours = totalLeaveHours,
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
        val wdHours = roundToMinuteHours(
            evaluatedList.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKDAY }.sumOf { it.overtimeHours }
        )
        val weHours = roundToMinuteHours(
            evaluatedList.filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKEND }.sumOf { it.overtimeHours }
        )
        val hdHours = roundToMinuteHours(
            evaluatedList.filter { it.effectiveOvertimeRate == OvertimeRateType.HOLIDAY }.sumOf { it.overtimeHours }
        )

        val wdPay = roundTwoDecimals(
            evaluatedList
                .filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKDAY }
                .sumOf { it.estimatedOvertimePay }
        )
        val wePay = roundTwoDecimals(
            evaluatedList
                .filter { it.effectiveOvertimeRate == OvertimeRateType.WEEKEND }
                .sumOf { it.estimatedOvertimePay }
        )
        val hdPay = roundTwoDecimals(
            evaluatedList
                .filter { it.effectiveOvertimeRate == OvertimeRateType.HOLIDAY }
                .sumOf { it.estimatedOvertimePay }
        )
        val totalOtPay = roundTwoDecimals(wdPay + wePay + hdPay)
        val totalOtHours = roundToMinuteHours(wdHours + weHours + hdHours)

        val base = roundTwoDecimals(salary.baseMonthlySalary * periodMonths)
        val allowance = roundTwoDecimals(salary.monthlyAllowance * periodMonths)
        val deduction = roundTwoDecimals(evaluatedList.sumOf { it.leaveDeduction })
        val estimatedTotal = roundTwoDecimals(max(0.0, base + totalOtPay + allowance - deduction))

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

    fun floorStepMinutes(minutes: Int, stepMinutes: Int): Int {
        if (minutes <= 0) return 0
        val safeStep = if (ShiftConfig.isValidOvertimeStep(stepMinutes)) stepMinutes else 15
        return (minutes / safeStep) * safeStep
    }

    private fun toMinutesOfDay(time: LocalTime): Int = time.hour * 60 + time.minute

    private fun averageTimeString(times: List<LocalTime>): String {
        if (times.isEmpty()) return "--:--"
        val avgMinutes = times.map { it.hour * 60 + it.minute }.average().roundToInt()
        val h = (avgMinutes / 60).coerceIn(0, 23)
        val m = (avgMinutes % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }

    private fun roundOneDecimal(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun roundTwoDecimals(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    private fun roundToMinuteHours(hours: Double): Double = (hours * 60.0).roundToInt() / 60.0

    private fun roundHalfHour(hours: Double): Double = (hours * 2.0).roundToInt() / 2.0

    fun formatDuration(hours: Double): String {
        val totalMins = (hours * 60.0).roundToInt().coerceAtLeast(0)
        val h = totalMins / 60
        val m = totalMins % 60
        return when {
            h > 0 && m > 0 -> "${h}小时${m}分"
            h > 0 -> "${h}小时"
            m > 0 -> "${m}分"
            else -> "0小时"
        }
    }

    fun formatHours(hours: Double): String {
        val rounded = (hours * 100.0).roundToInt() / 100.0
        return when {
            rounded % 1.0 == 0.0 -> rounded.toInt().toString()
            (rounded * 10.0) % 1.0 == 0.0 -> "%.1f".format(rounded)
            else -> "%.2f".format(rounded)
        }
    }
}
