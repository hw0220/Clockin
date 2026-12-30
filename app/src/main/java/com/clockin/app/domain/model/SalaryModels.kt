package com.clockin.app.domain.model

import java.time.LocalDate
import java.time.LocalTime

enum class PayBasisMode {
    DAYS,
    HOURS
}

data class TimeRange(
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
) {
    val startMinutesOfDay: Int get() = startHour * 60 + startMinute
    val endMinutesOfDay: Int get() = endHour * 60 + endMinute
    val durationMinutes: Int get() = (endMinutesOfDay - startMinutesOfDay).coerceAtLeast(0)
    val isValid: Boolean get() = endMinutesOfDay > startMinutesOfDay

    val formattedStart: String get() = "%02d:%02d".format(startHour, startMinute)
    val formattedEnd: String get() = "%02d:%02d".format(endHour, endMinute)
    val formatted: String get() = "$formattedStart-$formattedEnd"

    companion object {
        fun encodeList(list: List<TimeRange>): String =
            list.joinToString(",") { it.formatted }

        fun decodeList(raw: String): List<TimeRange> {
            if (raw.isBlank()) return emptyList()
            return raw.split(",").mapNotNull { token ->
                val parts = token.trim().split("-")
                if (parts.size != 2) return@mapNotNull null
                val start = parts[0].split(":")
                val end = parts[1].split(":")
                if (start.size != 2 || end.size != 2) return@mapNotNull null
                val sh = start[0].toIntOrNull()?.coerceIn(0, 23) ?: return@mapNotNull null
                val sm = start[1].toIntOrNull()?.coerceIn(0, 59) ?: return@mapNotNull null
                val eh = end[0].toIntOrNull()?.coerceIn(0, 24) ?: return@mapNotNull null
                val em = if (eh == 24) 0 else (end[1].toIntOrNull()?.coerceIn(0, 59) ?: return@mapNotNull null)
                TimeRange(sh, sm, eh, em)
            }
        }
    }
}

data class ShiftConfig(
    val shiftName: String = "标准班",
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 18,
    val endMinute: Int = 0,
    val restPeriods: List<TimeRange> = DEFAULT_REST_PERIODS,
    val flexibleLateMinutes: Int = 15,
    val overtimeThresholdMinutes: Int = 30,
    val overtimeStepMinutes: Int = 15,
    val overtimeWindowEnabled: Boolean = false,
    val overtimePeriods: List<TimeRange> = DEFAULT_OVERTIME_PERIODS,
    val workdays: Set<Int> = DEFAULT_WORKDAYS
) {
    val startTime: LocalTime get() = LocalTime.of(startHour, startMinute)
    val endTime: LocalTime get() = LocalTime.of(endHour, endMinute)
    val formattedRange: String
        get() = "%02d:%02d-%02d:%02d".format(startHour, startMinute, endHour, endMinute)

    val totalRestMinutes: Int
        get() = mergeValidRanges(restPeriods).sumOf { it.second - it.first }

    val lunchBreakMinutes: Int
        get() = totalRestMinutes

    val formattedRestSummary: String
        get() = if (restPeriods.isEmpty() || totalRestMinutes <= 0) {
            "无休息段"
        } else {
            "休息 ${totalRestMinutes}分(${restPeriods.size}段)"
        }

    val formattedOvertimeWindowSummary: String
        get() {
            val stepText = "满${overtimeStepMinutes}分去余"
            return if (!overtimeWindowEnabled || overtimePeriods.isEmpty()) {
                "未限定时段 · $stepText"
            } else {
                val ranges = overtimePeriods.joinToString("、") { it.formatted }
                "已启用 · $ranges · $stepText"
            }
        }

    val formattedWorkdaysSummary: String
        get() {
            val sorted = workdays.filter { it in 1..7 }.sorted()
            if (sorted.isEmpty()) return "未选择工作日"
            if (sorted.size == 7) return "每天（周一至周日）"
            val isContiguous = sorted.indices.all { i -> i == 0 || sorted[i] == sorted[i - 1] + 1 }
            return if (isContiguous && sorted.size >= 3) {
                "${dayLabel(sorted.first())}至${dayLabel(sorted.last())}"
            } else {
                sorted.joinToString("、") { dayLabel(it) }
            }
        }

    fun isWorkday(date: LocalDate): Boolean = date.dayOfWeek.value in workdays

    fun isRestDay(date: LocalDate): Boolean = !isWorkday(date)

    companion object {
        val DEFAULT_REST_PERIODS: List<TimeRange> = listOf(TimeRange(12, 0, 13, 0))
        val DEFAULT_OVERTIME_PERIODS: List<TimeRange> = listOf(TimeRange(18, 30, 22, 0))
        val DEFAULT_WORKDAYS: Set<Int> = setOf(1, 2, 3, 4, 5)
        val VALID_OVERTIME_STEPS: List<Int> = listOf(1, 2, 3, 4, 5, 6, 10, 12, 15, 20, 30, 60)

        fun isValidOvertimeStep(stepMinutes: Int): Boolean =
            stepMinutes in 1..60 && 60 % stepMinutes == 0

        fun dayLabel(isoDay: Int): String = when (isoDay) {
            1 -> "周一"
            2 -> "周二"
            3 -> "周三"
            4 -> "周四"
            5 -> "周五"
            6 -> "周六"
            7 -> "周日"
            else -> ""
        }

        fun mergeValidRanges(periods: List<TimeRange>): List<Pair<Int, Int>> {
            val sorted = periods
                .filter { it.isValid }
                .map { it.startMinutesOfDay to it.endMinutesOfDay }
                .sortedBy { it.first }
            if (sorted.isEmpty()) return emptyList()
            val merged = mutableListOf(sorted.first())
            for (i in 1 until sorted.size) {
                val cur = sorted[i]
                val last = merged.last()
                if (cur.first <= last.second) {
                    merged[merged.lastIndex] = last.first to maxOf(last.second, cur.second)
                } else {
                    merged.add(cur)
                }
            }
            return merged
        }
    }
}

data class SalaryConfig(
    val baseMonthlySalary: Double = 12000.0,
    val payBasisMode: PayBasisMode = PayBasisMode.DAYS,
    val monthlyPayDays: Double = 21.75,
    val monthlyPayHours: Double = 174.0,
    val dailyStandardHours: Double = 8.0,
    val useCustomOvertimeRate: Boolean = false,
    val weekdayMultiplier: Double = 1.5,
    val weekendMultiplier: Double = 2.0,
    val holidayMultiplier: Double = 3.0,
    val customOvertimeWindowHourlyRate: Double = 120.0,
    val customWeekdayHourlyRate: Double = 100.0,
    val customWeekendHourlyRate: Double = 140.0,
    val customHolidayHourlyRate: Double = 200.0,
    val monthlyAllowance: Double = 300.0,
    val latePenaltyPerTime: Double = 0.0
) {
    val hourlyRate: Double
        get() = when (payBasisMode) {
            PayBasisMode.HOURS -> if (monthlyPayHours > 0) baseMonthlySalary / monthlyPayHours else 0.0
            PayBasisMode.DAYS -> if (monthlyPayDays > 0 && dailyStandardHours > 0) {
                baseMonthlySalary / (monthlyPayDays * dailyStandardHours)
            } else 0.0
        }

    val dailyRate: Double
        get() = when (payBasisMode) {
            PayBasisMode.HOURS -> hourlyRate * dailyStandardHours
            PayBasisMode.DAYS -> if (monthlyPayDays > 0) baseMonthlySalary / monthlyPayDays else 0.0
        }

    fun effectiveOvertimeHourlyRate(
        type: OvertimeRateType,
        inOvertimeWindow: Boolean = false
    ): Double = when (type) {
        OvertimeRateType.NONE -> 0.0
        OvertimeRateType.WEEKDAY -> if (useCustomOvertimeRate) {
            if (inOvertimeWindow) customOvertimeWindowHourlyRate else 0.0
        } else {
            hourlyRate * weekdayMultiplier
        }
        OvertimeRateType.WEEKEND -> if (useCustomOvertimeRate) {
            0.0
        } else {
            hourlyRate * weekendMultiplier
        }
        OvertimeRateType.HOLIDAY -> if (useCustomOvertimeRate) {
            0.0
        } else {
            hourlyRate * holidayMultiplier
        }
    }
}

data class ReminderConfig(
    val morningEnabled: Boolean = true,
    val morningHour: Int = 8,
    val morningMinute: Int = 50,
    val eveningEnabled: Boolean = true,
    val eveningHour: Int = 18,
    val eveningMinute: Int = 0,
    val hapticFeedbackEnabled: Boolean = true
)

data class AppSettings(
    val shift: ShiftConfig = ShiftConfig(),
    val salary: SalaryConfig = SalaryConfig(),
    val reminder: ReminderConfig = ReminderConfig(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hideSalaryAmount: Boolean = false,
    val annualLeaveBalanceDays: Double = 5.0,
    val compLeaveBalanceDays: Double = 1.5
)

data class SalaryEstimate(
    val periodMonths: Int,
    val hourlyRate: Double,
    val baseSalary: Double,
    val weekdayOtHours: Double,
    val weekdayOtPay: Double,
    val weekendOtHours: Double,
    val weekendOtPay: Double,
    val holidayOtHours: Double,
    val holidayOtPay: Double,
    val totalOtHours: Double,
    val totalOtPay: Double,
    val totalAllowance: Double,
    val totalDeduction: Double,
    val estimatedTotal: Double
)
