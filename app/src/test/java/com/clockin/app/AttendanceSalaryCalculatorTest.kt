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

    @Test
    fun ignore51DisablesOtherRatesAndExcludesRestDayAndHolidayFromOvertime() {
        val windowedShift = shift.copy(
            restPeriods = listOf(TimeRange(12, 0, 13, 0)),
            overtimeWindowEnabled = true,
            overtimePeriods = listOf(TimeRange(18, 30, 22, 0)),
            overtimeThresholdMinutes = 30
        )
        val ignore51Salary = salary.copy(
            useCustomOvertimeRate = true,
            customOvertimeWindowHourlyRate = 120.0,
            customWeekdayHourlyRate = 100.0,
            customWeekendHourlyRate = 140.0,
            customHolidayHourlyRate = 200.0
        )

        // Effective hourly rates under 无视51
        assertEquals(120.0, ignore51Salary.effectiveOvertimeHourlyRate(OvertimeRateType.WEEKDAY, inOvertimeWindow = true), 0.01)
        assertEquals(0.0, ignore51Salary.effectiveOvertimeHourlyRate(OvertimeRateType.WEEKDAY, inOvertimeWindow = false), 0.01)
        assertEquals(0.0, ignore51Salary.effectiveOvertimeHourlyRate(OvertimeRateType.WEEKEND), 0.01)
        assertEquals(0.0, ignore51Salary.effectiveOvertimeHourlyRate(OvertimeRateType.HOLIDAY), 0.01)

        // 1. Saturday (rest day) punch 10:00 - 17:00 => 6.0h net workHours, 0h weekend OT, 0 pay
        val satRecord = AttendanceRecord(
            date = LocalDate.of(2026, 12, 26),
            clockInTime = LocalTime.of(10, 0, 0),
            clockOutTime = LocalTime.of(17, 0, 0),
            recordType = RecordType.WORK
        )
        val satEval = AttendanceSalaryCalculator.evaluateRecord(
            record = satRecord,
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(DayStatus.NORMAL, satEval.status)
        assertEquals(6.0, satEval.workHours, 0.01)
        assertEquals(0.0, satEval.overtimeHours, 0.01)
        assertEquals(OvertimeRateType.NONE, satEval.effectiveOvertimeRate)
        assertEquals(0.0, satEval.estimatedOvertimePay, 0.01)

        // 2. Holiday punch 10:00 - 16:00 => 5.0h net workHours, 0h holiday OT, 0 pay
        val holRecord = AttendanceRecord(
            date = LocalDate.of(2026, 12, 25),
            clockInTime = LocalTime.of(10, 0, 0),
            clockOutTime = LocalTime.of(16, 0, 0),
            recordType = RecordType.OVERTIME_ONLY,
            overtimeRateType = OvertimeRateType.HOLIDAY
        )
        val holEval = AttendanceSalaryCalculator.evaluateRecord(
            record = holRecord,
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(DayStatus.NORMAL, holEval.status)
        assertEquals(5.0, holEval.workHours, 0.01)
        assertEquals(0.0, holEval.overtimeHours, 0.01)
        assertEquals(OvertimeRateType.NONE, holEval.effectiveOvertimeRate)
        assertEquals(0.0, holEval.estimatedOvertimePay, 0.01)

        // 3. Workday punch 09:00 - 22:30 => only 18:30..22:00 (3.5h) counts at ¥120/h = ¥420
        val wdRecord = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(9, 0, 0),
            clockOutTime = LocalTime.of(22, 30, 0),
            recordType = RecordType.WORK
        )
        val wdEval = AttendanceSalaryCalculator.evaluateRecord(
            record = wdRecord,
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(DayStatus.OVERTIME, wdEval.status)
        assertEquals(3.5, wdEval.overtimeHours, 0.01)
        assertEquals(420.0, wdEval.estimatedOvertimePay, 0.01)

        // 4. Period stats & salary estimate verify weekendOvertimeHours == 0 and totalWorkHours includes rest day & holiday
        val stats = AttendanceSalaryCalculator.calculatePeriodStats(
            periodLabel = "Dec2026",
            startDate = LocalDate.of(2026, 12, 1),
            endDate = LocalDate.of(2026, 12, 31),
            records = listOf(satRecord, holRecord, wdRecord),
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(3.5, stats.weekdayOvertimeHours, 0.01)
        assertEquals(0.0, stats.weekendOvertimeHours, 0.01)
        assertEquals(0.0, stats.holidayOvertimeHours, 0.01)
        assertEquals(3.5, stats.totalOvertimeHours, 0.01)
        // 6.0 (sat) + 5.0 (hol) + 11.5 (wd: 8.0h regular + 3.5h OT) = 22.5h
        assertEquals(22.5, stats.totalWorkHours, 0.01)

        val est = AttendanceSalaryCalculator.calculateSalaryEstimate(1, listOf(satEval, holEval, wdEval), ignore51Salary)
        assertEquals(3.5, est.weekdayOtHours, 0.01)
        assertEquals(420.0, est.weekdayOtPay, 0.01)
        assertEquals(0.0, est.weekendOtHours, 0.01)
        assertEquals(0.0, est.weekendOtPay, 0.01)
        assertEquals(0.0, est.holidayOtHours, 0.01)
        assertEquals(0.0, est.holidayOtPay, 0.01)
        assertEquals(420.0, est.totalOtPay, 0.01)

        // 5. Workday when overtimeWindowEnabled is false => 0 overtime under 无视51
        val noWindowShift = windowedShift.copy(overtimeWindowEnabled = false)
        val noWindowEval = AttendanceSalaryCalculator.evaluateRecord(
            record = wdRecord,
            shift = noWindowShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(0.0, noWindowEval.overtimeHours, 0.01)
        assertEquals(0.0, noWindowEval.estimatedOvertimePay, 0.01)
    }

    @Test
    fun workdayWorkHoursEqualsRegularShiftPlusOvertimeHours() {
        val bugShift = shift.copy(
            startHour = 9,
            startMinute = 0,
            endHour = 18,
            endMinute = 0,
            restPeriods = listOf(TimeRange(12, 30, 13, 30), TimeRange(18, 0, 18, 30)),
            overtimeThresholdMinutes = 15,
            overtimeWindowEnabled = true,
            overtimePeriods = listOf(TimeRange(18, 30, 23, 59))
        )
        val record = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29), // Tuesday
            clockInTime = LocalTime.of(8, 56, 0),
            clockOutTime = LocalTime.of(21, 7, 0),
            recordType = RecordType.WORK
        )
        val eval = AttendanceSalaryCalculator.evaluateRecord(
            record = record,
            shift = bugShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )

        assertEquals(2.5, eval.overtimeHours, 0.01)
        assertEquals(10.5, eval.workHours, 0.01)
    }

    @Test
    fun overtimeStepFloorRoundingAndDivisorValidation() {
        assertTrue(ShiftConfig.isValidOvertimeStep(15))
        assertTrue(ShiftConfig.isValidOvertimeStep(20))
        assertTrue(ShiftConfig.isValidOvertimeStep(30))
        assertTrue(ShiftConfig.isValidOvertimeStep(60))
        assertTrue(!ShiftConfig.isValidOvertimeStep(0))
        assertTrue(!ShiftConfig.isValidOvertimeStep(14))
        assertTrue(!ShiftConfig.isValidOvertimeStep(25))
        assertTrue(!ShiftConfig.isValidOvertimeStep(61))

        // Step = 15 minutes
        assertEquals(60, AttendanceSalaryCalculator.floorStepMinutes(74, 15))
        assertEquals(75, AttendanceSalaryCalculator.floorStepMinutes(75, 15))
        assertEquals(105, AttendanceSalaryCalculator.floorStepMinutes(119, 15))
        assertEquals("1小时", AttendanceSalaryCalculator.formatDuration(60 / 60.0))
        assertEquals("1小时15分", AttendanceSalaryCalculator.formatDuration(75 / 60.0))
        assertEquals("1小时45分", AttendanceSalaryCalculator.formatDuration(105 / 60.0))

        // Step = 20 minutes
        assertEquals(60, AttendanceSalaryCalculator.floorStepMinutes(79, 20))
        assertEquals(80, AttendanceSalaryCalculator.floorStepMinutes(80, 20))
        assertEquals("1小时20分", AttendanceSalaryCalculator.formatDuration(80 / 60.0))

        // End-to-end record: 09:00-19:59 with 12:00-13:00 rest, OT after 18:00 = 119m -> 105m (1.75h)
        val stepShift = shift.copy(
            overtimeThresholdMinutes = 15,
            overtimeStepMinutes = 15,
            overtimeWindowEnabled = false
        )
        val rec119 = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(9, 0, 0),
            clockOutTime = LocalTime.of(19, 59, 0),
            recordType = RecordType.WORK
        )
        val eval119 = AttendanceSalaryCalculator.evaluateRecord(
            record = rec119,
            shift = stepShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 30)
        )
        assertEquals(1.75, eval119.overtimeHours, 0.001)
        assertEquals(9.75, eval119.workHours, 0.001)
        assertEquals("1小时45分", AttendanceSalaryCalculator.formatDuration(eval119.overtimeHours))
        assertEquals("9小时45分", AttendanceSalaryCalculator.formatDuration(eval119.workHours))
    }

    @Test
    fun salaryEstimatePreservesDecimalOvertimePayWithoutRoundingToInteger() {
        val windowedShift = shift.copy(
            restPeriods = listOf(TimeRange(12, 30, 13, 30), TimeRange(18, 0, 18, 30)),
            overtimeThresholdMinutes = 15,
            overtimeStepMinutes = 15,
            overtimeWindowEnabled = true,
            overtimePeriods = listOf(TimeRange(18, 30, 23, 59))
        )
        val rate15Salary = salary.copy(
            baseMonthlySalary = 12000.0,
            monthlyAllowance = 0.0,
            useCustomOvertimeRate = true,
            customOvertimeWindowHourlyRate = 15.0
        )
        val rec = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(8, 56, 0),
            clockOutTime = LocalTime.of(21, 7, 0), // 2.5h OT * 15 = 37.5
            recordType = RecordType.WORK
        )
        val eval = AttendanceSalaryCalculator.evaluateRecord(
            record = rec,
            shift = windowedShift,
            salary = rate15Salary,
            today = LocalDate.of(2026, 12, 30)
        )
        val est = AttendanceSalaryCalculator.calculateSalaryEstimate(1, listOf(eval), rate15Salary)
        assertEquals(2.5, est.weekdayOtHours, 0.001)
        assertEquals(37.5, est.weekdayOtPay, 0.001)
        assertEquals(37.5, est.totalOtPay, 0.001)
        assertEquals(12037.5, est.estimatedTotal, 0.001)
    }

    @Test
    fun periodStatsTracksTotalLateEarlyMinutesAndLeaveHours() {
        val lateRec = AttendanceRecord(
            date = LocalDate.of(2026, 12, 28), // Mon: late 20m (>15m flex)
            clockInTime = LocalTime.of(9, 20, 0),
            clockOutTime = LocalTime.of(18, 0, 0),
            recordType = RecordType.WORK
        )
        val earlyRec = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29), // Tue: early leave 15m
            clockInTime = LocalTime.of(9, 0, 0),
            clockOutTime = LocalTime.of(17, 45, 0),
            recordType = RecordType.WORK
        )
        val halfDayLeave = AttendanceRecord(
            date = LocalDate.of(2026, 12, 30), // Wed: 4h paid leave
            recordType = RecordType.PAID_LEAVE,
            leaveHours = 4.0
        )
        val fullDayLegacyLeave = AttendanceRecord(
            date = LocalDate.of(2026, 12, 31), // Thu: legacy leaveHours=0 -> defaults to 8h
            recordType = RecordType.PAID_LEAVE,
            leaveHours = 0.0
        )

        val stats = AttendanceSalaryCalculator.calculatePeriodStats(
            periodLabel = "Dec2026",
            startDate = LocalDate.of(2026, 12, 1),
            endDate = LocalDate.of(2026, 12, 31),
            records = listOf(lateRec, earlyRec, halfDayLeave, fullDayLegacyLeave),
            shift = shift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )

        assertEquals(1, stats.lateCount)
        assertEquals(1, stats.earlyLeaveCount)
        assertEquals(20, stats.totalLateMinutes)
        assertEquals(15, stats.totalEarlyLeaveMinutes)
        assertEquals(12.0, stats.leaveHours, 0.01)
    }

    @Test
    fun workdaySupportsCoexistingLateOvertimePartialLeaveAndMissingPunch() {
        // Late + Overtime + Partial Leave on a single workday
        val comboRec = AttendanceRecord(
            date = LocalDate.of(2026, 12, 29),
            clockInTime = LocalTime.of(9, 25, 0),   // late 25m
            clockOutTime = LocalTime.of(20, 0, 0),  // 2h OT
            recordType = RecordType.WORK,
            leaveHours = 2.0
        )
        val comboEval = AttendanceSalaryCalculator.evaluateRecord(
            record = comboRec,
            shift = shift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(DayStatus.LATE, comboEval.status)
        assertEquals(25, comboEval.lateMinutes)
        assertEquals(2.0, comboEval.overtimeHours, 0.01)
        assertEquals(2.0, comboEval.leaveHours, 0.01)

        // Missing clock-out + Late + Manual OT + Partial Leave => all 4 non-normal categories present
        val fourCatRec = AttendanceRecord(
            date = LocalDate.of(2026, 12, 28),
            clockInTime = LocalTime.of(9, 20, 0),   // late 20m
            clockOutTime = null,                    // missing punch
            recordType = RecordType.WORK,
            manualOvertimeHours = 1.5,
            leaveHours = 2.0
        )
        val fourEval = AttendanceSalaryCalculator.evaluateRecord(
            record = fourCatRec,
            shift = shift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(DayStatus.MISSING, fourEval.status)
        assertEquals(20, fourEval.lateMinutes)
        assertEquals(1.5, fourEval.overtimeHours, 0.01)
        assertEquals(2.0, fourEval.leaveHours, 0.01)

        // Stats aggregates partial leave hours without double-counting leaveDays
        val stats = AttendanceSalaryCalculator.calculatePeriodStats(
            periodLabel = "Dec2026",
            startDate = LocalDate.of(2026, 12, 1),
            endDate = LocalDate.of(2026, 12, 31),
            records = listOf(comboRec, fourCatRec),
            shift = shift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(4.0, stats.leaveHours, 0.01)
        assertEquals(45, stats.totalLateMinutes)
    }

    @Test
    fun normalClassificationRequiresFullStandardShiftAndIgnore51SupportsManualWeekdayOt() {
        val windowedShift = shift.copy(
            restPeriods = listOf(TimeRange(12, 30, 13, 30), TimeRange(18, 0, 18, 30)),
            overtimeWindowEnabled = true,
            overtimePeriods = listOf(TimeRange(18, 30, 23, 59)),
            overtimeThresholdMinutes = 15,
            overtimeStepMinutes = 15
        )
        val ignore51Salary = salary.copy(
            dailyStandardHours = 8.0,
            useCustomOvertimeRate = true,
            customOvertimeWindowHourlyRate = 15.0
        )

        // 1. 08:56 - 21:07 => regular 8.0h (NORMAL) + OT 2.5h (OVERTIME)
        val fullPlusOt = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 29),
                clockInTime = LocalTime.of(8, 56, 0),
                clockOutTime = LocalTime.of(21, 7, 0),
                recordType = RecordType.WORK
            ),
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(AttendanceSalaryCalculator.isFullStandardShift(fullPlusOt, 8.0))
        assertEquals(8.0, fullPlusOt.regularWorkHours, 0.01)
        assertEquals(2.5, fullPlusOt.overtimeHours, 0.01)

        // 2. 09:20 - 21:07 => late 20m, regular 7h40m (< 8h => NOT normal), OT 2.5h (LATE + OVERTIME)
        val latePlusOt = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 28),
                clockInTime = LocalTime.of(9, 20, 0),
                clockOutTime = LocalTime.of(21, 7, 0),
                recordType = RecordType.WORK
            ),
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(!AttendanceSalaryCalculator.isFullStandardShift(latePlusOt, 8.0))
        assertEquals(20, latePlusOt.lateMinutes)
        assertEquals(2.5, latePlusOt.overtimeHours, 0.01)

        // 3. Under 无视51, manual weekday overtime + late coexist instead of being zeroed out
        val latePlusManualOt = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 24),
                clockInTime = LocalTime.of(9, 25, 0),
                clockOutTime = LocalTime.of(18, 0, 0),
                recordType = RecordType.WORK,
                manualOvertimeHours = 2.0
            ),
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(!AttendanceSalaryCalculator.isFullStandardShift(latePlusManualOt, 8.0))
        assertEquals(25, latePlusManualOt.lateMinutes)
        assertEquals(2.0, latePlusManualOt.overtimeHours, 0.01)
        assertEquals(30.0, latePlusManualOt.estimatedOvertimePay, 0.01)

        // 4. Today clocked in only (0h worked) => NOT normal
        val inProgress = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 31),
                clockInTime = LocalTime.of(8, 52, 0),
                clockOutTime = null,
                recordType = RecordType.WORK
            ),
            shift = windowedShift,
            salary = ignore51Salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(!AttendanceSalaryCalculator.isFullStandardShift(inProgress, 8.0))
    }

    @Test
    fun lateAndEarlyLeaveRecognitionUsesSecondPrecisionAndZeroDefaultGrace() {
        val defaultShift = ShiftConfig()
        assertEquals(0, defaultShift.flexibleLateMinutes)

        // 09:00:30 with 0 grace => late 1 min (not truncated to 0)
        val late30s = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 29),
                clockInTime = LocalTime.of(9, 0, 30),
                clockOutTime = LocalTime.of(18, 0, 0),
                recordType = RecordType.WORK
            ),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(DayStatus.LATE, late30s.status)
        assertEquals(1, late30s.lateMinutes)

        // 09:05:00 with 0 grace => late 5 min
        val late5m = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 28),
                clockInTime = LocalTime.of(9, 5, 0),
                clockOutTime = LocalTime.of(20, 0, 0),
                recordType = RecordType.WORK
            ),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(DayStatus.LATE, late5m.status)
        assertEquals(5, late5m.lateMinutes)
        assertEquals(2.0, late5m.overtimeHours, 0.01)

        // 09:15:30 with 15m grace => late 16 min (exceeds 15m grace by 30s)
        val graceShift = defaultShift.copy(flexibleLateMinutes = 15)
        val late15m30s = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 24),
                clockInTime = LocalTime.of(9, 15, 30),
                clockOutTime = LocalTime.of(18, 0, 0),
                recordType = RecordType.WORK
            ),
            shift = graceShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(DayStatus.LATE, late15m30s.status)
        assertEquals(16, late15m30s.lateMinutes)

        // 09:15:00 with 15m grace => on time (not late)
        val onBoundary = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 23),
                clockInTime = LocalTime.of(9, 15, 0),
                clockOutTime = LocalTime.of(18, 0, 0),
                recordType = RecordType.WORK
            ),
            shift = graceShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(DayStatus.NORMAL, onBoundary.status)
        assertEquals(0, onBoundary.lateMinutes)

        // 17:59:30 clock-out => early leave 1 min (not truncated to 0)
        val early30s = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 22),
                clockInTime = LocalTime.of(9, 0, 0),
                clockOutTime = LocalTime.of(17, 59, 30),
                recordType = RecordType.WORK
            ),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(DayStatus.EARLY_LEAVE, early30s.status)
        assertEquals(1, early30s.earlyLeaveMinutes)
    }

    @Test
    fun strictNormalClassificationExcludesAnyNonNormalBehavior() {
        val defaultShift = ShiftConfig() // 09:00-18:00, 12:00-13:00 rest, flex=0

        // 1. Pure 8h normal workday -> true
        val pureNormal = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 21),
                clockInTime = LocalTime.of(8, 55, 0),
                clockOutTime = LocalTime.of(18, 5, 0),
                recordType = RecordType.WORK
            ),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(AttendanceSalaryCalculator.isPureNormalAttendance(pureNormal, 8.0))

        // 2. Full 8h + overtime -> NOT normal
        val withOt = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 22),
                clockInTime = LocalTime.of(8, 55, 0),
                clockOutTime = LocalTime.of(20, 0, 0),
                recordType = RecordType.WORK
            ),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(!AttendanceSalaryCalculator.isPureNormalAttendance(withOt, 8.0))

        // 3. Full 8h + partial leave -> NOT normal
        val withPartialLeave = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 23),
                clockInTime = LocalTime.of(8, 55, 0),
                clockOutTime = LocalTime.of(18, 0, 0),
                recordType = RecordType.WORK,
                leaveHours = 2.0
            ),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(!AttendanceSalaryCalculator.isPureNormalAttendance(withPartialLeave, 8.0))

        // 4. Late -> NOT normal
        val withLate = AttendanceSalaryCalculator.evaluateRecord(
            record = AttendanceRecord(
                date = LocalDate.of(2026, 12, 24),
                clockInTime = LocalTime.of(9, 5, 0),
                clockOutTime = LocalTime.of(18, 0, 0),
                recordType = RecordType.WORK
            ),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertTrue(!AttendanceSalaryCalculator.isPureNormalAttendance(withLate, 8.0))

        // 5. Stats normalDays only counts pureNormal (= 1)
        val stats = AttendanceSalaryCalculator.calculatePeriodStats(
            periodLabel = "Dec2026",
            startDate = LocalDate.of(2026, 12, 1),
            endDate = LocalDate.of(2026, 12, 31),
            records = listOf(pureNormal.record, withOt.record, withPartialLeave.record, withLate.record),
            shift = defaultShift,
            salary = salary,
            today = LocalDate.of(2026, 12, 31)
        )
        assertEquals(1, stats.normalDays)
    }
}
