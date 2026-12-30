package com.clockin.app.domain.model

import java.time.LocalTime

data class ShiftConfig(
    val shiftName: String = "标准班",
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 18,
    val endMinute: Int = 0,
    val lunchBreakMinutes: Int = 60,
    val flexibleLateMinutes: Int = 15,
    val overtimeThresholdMinutes: Int = 30
) {
    val startTime: LocalTime get() = LocalTime.of(startHour, startMinute)
    val endTime: LocalTime get() = LocalTime.of(endHour, endMinute)
    val formattedRange: String
        get() = "%02d:%02d-%02d:%02d".format(startHour, startMinute, endHour, endMinute)
}

data class SalaryConfig(
    val baseMonthlySalary: Double = 12000.0,
    val monthlyPayDays: Double = 21.75,
    val dailyStandardHours: Double = 8.0,
    val weekdayMultiplier: Double = 1.5,
    val weekendMultiplier: Double = 2.0,
    val holidayMultiplier: Double = 3.0,
    val monthlyAllowance: Double = 300.0,
    val latePenaltyPerTime: Double = 0.0
) {
    val hourlyRate: Double
        get() = if (monthlyPayDays > 0 && dailyStandardHours > 0) {
            baseMonthlySalary / (monthlyPayDays * dailyStandardHours)
        } else 0.0

    val dailyRate: Double
        get() = if (monthlyPayDays > 0) baseMonthlySalary / monthlyPayDays else 0.0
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
