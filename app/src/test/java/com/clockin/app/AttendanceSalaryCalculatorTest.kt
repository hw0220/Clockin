package com.clockin.app

import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.DayStatus
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.PayBasisMode
import com.clockin.app.domain.model.RecordType
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.domain.model.TimeRange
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
        restPeriods = listOf(TimeRange(12, 0, 13, 0)),
        flexibleLateMinutes = 15,
        overtimeThresholdMinutes = 30
    )

    private val salary = SalaryConfig(
        baseMonthlySalary = 12000.0,
        payBasisMode = PayBasisMode.DAYS,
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

    @Test
    fun multipleRestPeriodsDeductOnlyOverlappingTime() {
        val multiRestShift = shift.copy(
            restPeriods = listOf(
                TimeRange(12, 0, 13, 0), // 60m lunch
                TimeRange(18, 0, 18, 30) // 30m dinner
            )
        )
        val record = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(9, 0, 0),
            clockOutTime = LocalTime.of(20, 30, 0), // 11.5h span - 1.5h rest = 10.0h net
            recordType = RecordType.WORK
        )
        val evaluated = AttendanceSalaryCalculator.evaluateRecord(
            record = record,
            shift = multiRestShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )

        assertEquals(10.0, evaluated.workHours, 0.01)
        // Post-shift 18:00..20:30 minus 18:00..18:30 dinner = 2.0h OT
        assertEquals(2.0, evaluated.overtimeHours, 0.01)
    }

    @Test
    fun payBasisHoursOverridesMonthlyPayDays() {
        val hoursSalary = salary.copy(
            baseMonthlySalary = 16000.0,
            payBasisMode = PayBasisMode.HOURS,
            monthlyPayDays = 21.75,
            monthlyPayHours = 160.0
        )
        assertEquals(100.0, hoursSalary.hourlyRate, 0.01)
        assertEquals(800.0, hoursSalary.dailyRate, 0.01)
    }

    @Test
    fun standardShiftOvertimeWindowAndCustomHourlyRateOnlyApplyInsideWindow() {
        val windowedShift = shift.copy(
            restPeriods = listOf(TimeRange(12, 0, 13, 0), TimeRange(18, 0, 18, 30)),
            overtimeWindowEnabled = true,
            overtimePeriods = listOf(TimeRange(18, 30, 22, 0)),
            overtimeThresholdMinutes = 30
        )
        val customSalary = salary.copy(
            useCustomOvertimeRate = true,
            customOvertimeWindowHourlyRate = 120.0,
            customWeekdayHourlyRate = 80.0,
            customWeekendHourlyRate = 150.0,
            customHolidayHourlyRate = 220.0
        )

        // Punch 09:00 - 20:30 => 18:30..20:30 = 2.0h inside OT window => 2.0 * 120 = 240
        val insideRecord = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(9, 0, 0),
            clockOutTime = LocalTime.of(20, 30, 0),
            recordType = RecordType.WORK
        )
        val insideEval = AttendanceSalaryCalculator.evaluateRecord(
            record = insideRecord,
            shift = windowedShift,
            salary = customSalary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(2.0, insideEval.overtimeHours, 0.01)
        assertEquals(240.0, insideEval.estimatedOvertimePay, 0.01)

        val est = AttendanceSalaryCalculator.calculateSalaryEstimate(1, listOf(insideEval), customSalary)
        assertEquals(240.0, est.weekdayOtPay, 0.01)

        // Punch 09:00 - 18:20 => outside 18:30..22:00 window => 0h OT, 0 pay
        val outsideRecord = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(9, 0, 0),
            clockOutTime = LocalTime.of(18, 20, 0),
            recordType = RecordType.WORK
        )
        val outsideEval = AttendanceSalaryCalculator.evaluateRecord(
            record = outsideRecord,
            shift = windowedShift,
            salary = customSalary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(0.0, outsideEval.overtimeHours, 0.01)
        assertEquals(0.0, outsideEval.estimatedOvertimePay, 0.01)
    }

    @Test
    fun customWorkdaysAffectRestDayDetectionAndExpectedDays() {
        // 6-day week (Mon-Sat workdays, only Sun is rest day)
        val sixDayShift = shift.copy(workdays = setOf(1, 2, 3, 4, 5, 6))
        val saturday = LocalDate.of(2026, 12, 26)
        val sunday = LocalDate.of(2026, 12, 27)

        val satEval = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = saturday,
                clockInTime = LocalTime.of(9, 0, 0),
                clockOutTime = LocalTime.of(18, 0, 0),
                recordType = RecordType.WORK
            ),
            shift = sixDayShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(DayStatus.NORMAL, satEval.status)
        assertEquals(0.0, satEval.overtimeHours, 0.01)

        val sunEval = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = sunday,
                clockInTime = LocalTime.of(9, 0, 0),
                clockOutTime = LocalTime.of(13, 0, 0), // 4h span - 1h overlap with 12:00..13:00 = 3.0h
                recordType = RecordType.WORK
            ),
            shift = sixDayShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(DayStatus.OVERTIME, sunEval.status)
        assertEquals(OvertimeRateType.WEEKEND, sunEval.effectiveOvertimeRate)
        assertEquals(3.0, sunEval.overtimeHours, 0.01)

        // Week Dec 21 (Mon) .. Dec 27 (Sun) => 6 expected workdays
        val stats = AttendanceSalaryCalculator.calculatePeriodStats(
            periodLabel = "TestWeek",
            startDate = LocalDate.of(2026, 12, 21),
            endDate = LocalDate.of(2026, 12, 27),
            records = emptyList(),
            shift = sixDayShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(6, stats.expectedWorkDays)
    }

    @Test
    fun timeRangeEncodeDecodeRoundTrip() {
        val original = listOf(TimeRange(12, 0, 13, 0), TimeRange(18, 0, 18, 30))
        val encoded = TimeRange.encodeList(original)
        assertEquals("12:00-13:00,18:00-18:30", encoded)
        assertEquals(original, TimeRange.decodeList(encoded))
        assertTrue(TimeRange.decodeList("").isEmpty())
    }
}
