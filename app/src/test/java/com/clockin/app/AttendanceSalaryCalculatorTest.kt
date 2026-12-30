package com.clockin.app

import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.DayStatus
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.RecordType
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.domain.model.ShiftConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AttendanceSalaryCalculatorTest {

    private val shift = ShiftConfig(
        startHour = 9,
        startMinute = 0,
        endHour = 18,
        endMinute = 0,
        lunchBreakMinutes = 60,
        flexibleLateMinutes = 15,
        overtimeThresholdMinutes = 30
    )

    private val salary = SalaryConfig(
        baseMonthlySalary = 12000.0,
        monthlyPayDays = 21.75,
        dailyStandardHours = 8.0,
        weekdayMultiplier = 1.5,
        weekendMultiplier = 2.0,
        holidayMultiplier = 3.0,
        monthlyAllowance = 300.0
    )

    @Test
    fun weekdayNormalAndOvertimeCalculation() {
        val record = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29), // Tuesday
            clockInTime = LocalTime.of(8, 50, 0),
            clockOutTime = LocalTime.of(19, 30, 0),
            recordType = RecordType.WORK
        )
        val evaluated = AttendanceSalaryCalculator.evaluateRecord(
            record = record,
            shift = shift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )

        assertEquals(DayStatus.OVERTIME, evaluated.status)
        assertEquals(1.5, evaluated.overtimeHours, 0.01)
        assertEquals(OvertimeRateType.WEEKDAY, evaluated.effectiveOvertimeRate)
        assertTrue(evaluated.estimatedOvertimePay > 150.0)
    }

    @Test
    fun weekendOvertimeUsesDoubleMultiplier() {
        val record = AttendanceRecord(
            date = LocalDate.of(2026, 12, 26), // Saturday
            clockInTime = LocalTime.of(9, 30, 0),
            clockOutTime = LocalTime.of(13, 30, 0),
            recordType = RecordType.OVERTIME_ONLY,
            manualOvertimeHours = 4.0,
            overtimeRateType = OvertimeRateType.WEEKEND
        )
        val evaluated = AttendanceSalaryCalculator.evaluateRecord(
            record = record,
            shift = shift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )

        assertEquals(DayStatus.OVERTIME, evaluated.status)
        assertEquals(4.0, evaluated.overtimeHours, 0.01)
        val expectedPay = 4.0 * salary.hourlyRate * 2.0
        assertEquals(expectedPay, evaluated.estimatedOvertimePay, 0.5)
    }

    @Test
    fun monthlySalaryEstimateIncludesBaseOvertimeAndAllowance() {
        val wdRec = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(8, 50, 0),
            clockOutTime = LocalTime.of(20, 0, 0) // 2h weekday OT
        )
        val evals = listOf(
            AttendanceSalaryCalculator.evaluateRecord(wdRec, shift, salary, LocalDate.of(2026, 12, 30))
        )
        val est = AttendanceSalaryCalculator.calculateSalaryEstimate(1, evals, salary)

        assertEquals(12000.0, est.baseSalary, 0.01)
        assertEquals(300.0, est.totalAllowance, 0.01)
        assertEquals(2.0, est.totalOtHours, 0.01)
        assertEquals(est.baseSalary + est.totalOtPay + est.totalAllowance, est.estimatedTotal, 0.01)
    }
}
