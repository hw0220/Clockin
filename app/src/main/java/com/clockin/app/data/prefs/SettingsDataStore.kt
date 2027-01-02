package com.clockin.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.PayBasisMode
import com.clockin.app.domain.model.ReminderConfig
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.domain.model.ThemeMode
import com.clockin.app.domain.model.TimeRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.clockInDataStore: DataStore<Preferences> by preferencesDataStore(name = "clockin_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SHIFT_NAME = stringPreferencesKey("shift_name")
        val SHIFT_START_H = intPreferencesKey("shift_start_h")
        val SHIFT_START_M = intPreferencesKey("shift_start_m")
        val SHIFT_END_H = intPreferencesKey("shift_end_h")
        val SHIFT_END_M = intPreferencesKey("shift_end_m")
        val LUNCH_BREAK_MIN = intPreferencesKey("lunch_break_min")
        val REST_PERIODS = stringPreferencesKey("rest_periods")
        val FLEX_LATE_MIN = intPreferencesKey("flex_late_min")
        val FLEX_LATE_MIGRATED_V143 = booleanPreferencesKey("flex_late_migrated_v143")
        val OT_THRESHOLD_MIN = intPreferencesKey("ot_threshold_min")
        val OT_STEP_MINUTES = intPreferencesKey("ot_step_minutes")
        val OT_WINDOW_ENABLED = booleanPreferencesKey("ot_window_enabled")
        val OT_PERIODS = stringPreferencesKey("ot_periods")
        val WORKDAYS = stringPreferencesKey("workdays")

        val BASE_SALARY = doublePreferencesKey("base_salary")
        val PAY_BASIS_MODE = stringPreferencesKey("pay_basis_mode")
        val PAY_DAYS = doublePreferencesKey("pay_days")
        val PAY_HOURS = doublePreferencesKey("pay_hours")
        val DAILY_HOURS = doublePreferencesKey("daily_hours")
        val USE_CUSTOM_OT_RATE = booleanPreferencesKey("use_custom_ot_rate")
        val WEEKDAY_MULT = doublePreferencesKey("weekday_mult")
        val WEEKEND_MULT = doublePreferencesKey("weekend_mult")
        val HOLIDAY_MULT = doublePreferencesKey("holiday_mult")
        val CUSTOM_OT_WINDOW_RATE = doublePreferencesKey("custom_ot_window_rate")
        val CUSTOM_WEEKDAY_RATE = doublePreferencesKey("custom_weekday_rate")
        val CUSTOM_WEEKEND_RATE = doublePreferencesKey("custom_weekend_rate")
        val CUSTOM_HOLIDAY_RATE = doublePreferencesKey("custom_holiday_rate")
        val ALLOWANCE = doublePreferencesKey("allowance")
        val LATE_PENALTY = doublePreferencesKey("late_penalty")

        val MORNING_REMIND = booleanPreferencesKey("morning_remind")
        val MORNING_H = intPreferencesKey("morning_h")
        val MORNING_M = intPreferencesKey("morning_m")
        val EVENING_REMIND = booleanPreferencesKey("evening_remind")
        val EVENING_H = intPreferencesKey("evening_h")
        val EVENING_M = intPreferencesKey("evening_m")
        val HAPTIC = booleanPreferencesKey("haptic_feedback")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIDE_SALARY = booleanPreferencesKey("hide_salary")
        val HIDE_SALARY_MIGRATED_V145 = booleanPreferencesKey("hide_salary_migrated_v145")
        val ANNUAL_LEAVE = doublePreferencesKey("annual_leave")
        val COMP_LEAVE = doublePreferencesKey("comp_leave")
    }

    val settingsFlow: Flow<AppSettings> = context.clockInDataStore.data.map { prefs ->
        mapPreferences(prefs)
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun updateShift(shift: ShiftConfig) {
        context.clockInDataStore.edit { p ->
            p[Keys.SHIFT_NAME] = shift.shiftName
            p[Keys.SHIFT_START_H] = shift.startHour
            p[Keys.SHIFT_START_M] = shift.startMinute
            p[Keys.SHIFT_END_H] = shift.endHour
            p[Keys.SHIFT_END_M] = shift.endMinute
            p[Keys.LUNCH_BREAK_MIN] = shift.totalRestMinutes
            p[Keys.REST_PERIODS] = TimeRange.encodeList(shift.restPeriods)
            p[Keys.FLEX_LATE_MIN] = shift.flexibleLateMinutes
            p[Keys.FLEX_LATE_MIGRATED_V143] = true
            p[Keys.OT_THRESHOLD_MIN] = shift.overtimeThresholdMinutes
            p[Keys.OT_STEP_MINUTES] = shift.overtimeStepMinutes
            p[Keys.OT_WINDOW_ENABLED] = shift.overtimeWindowEnabled
            p[Keys.OT_PERIODS] = TimeRange.encodeList(shift.overtimePeriods)
            p[Keys.WORKDAYS] = shift.workdays.filter { it in 1..7 }.sorted().joinToString(",")
        }
    }

    suspend fun updateSalary(salary: SalaryConfig) {
        context.clockInDataStore.edit { p ->
            p[Keys.BASE_SALARY] = salary.baseMonthlySalary
            p[Keys.PAY_BASIS_MODE] = salary.payBasisMode.name
            p[Keys.PAY_DAYS] = salary.monthlyPayDays
            p[Keys.PAY_HOURS] = salary.monthlyPayHours
            p[Keys.DAILY_HOURS] = salary.dailyStandardHours
            p[Keys.USE_CUSTOM_OT_RATE] = salary.useCustomOvertimeRate
            p[Keys.WEEKDAY_MULT] = salary.weekdayMultiplier
            p[Keys.WEEKEND_MULT] = salary.weekendMultiplier
            p[Keys.HOLIDAY_MULT] = salary.holidayMultiplier
            p[Keys.CUSTOM_OT_WINDOW_RATE] = salary.customOvertimeWindowHourlyRate
            p[Keys.CUSTOM_WEEKDAY_RATE] = salary.customWeekdayHourlyRate
            p[Keys.CUSTOM_WEEKEND_RATE] = salary.customWeekendHourlyRate
            p[Keys.CUSTOM_HOLIDAY_RATE] = salary.customHolidayHourlyRate
            p[Keys.ALLOWANCE] = salary.monthlyAllowance
            p[Keys.LATE_PENALTY] = salary.latePenaltyPerTime
        }
    }

    suspend fun updateReminder(reminder: ReminderConfig) {
        context.clockInDataStore.edit { p ->
            p[Keys.MORNING_REMIND] = reminder.morningEnabled
            p[Keys.MORNING_H] = reminder.morningHour
            p[Keys.MORNING_M] = reminder.morningMinute
            p[Keys.EVENING_REMIND] = reminder.eveningEnabled
            p[Keys.EVENING_H] = reminder.eveningHour
            p[Keys.EVENING_M] = reminder.eveningMinute
            p[Keys.HAPTIC] = reminder.hapticFeedbackEnabled
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.clockInDataStore.edit { p ->
            p[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun toggleHideSalary(hidden: Boolean) {
        context.clockInDataStore.edit { p ->
            p[Keys.HIDE_SALARY] = hidden
            p[Keys.HIDE_SALARY_MIGRATED_V145] = true
        }
    }

    suspend fun updateLeaveBalance(annualDays: Double, compDays: Double) {
        context.clockInDataStore.edit { p ->
            p[Keys.ANNUAL_LEAVE] = annualDays
            p[Keys.COMP_LEAVE] = compDays
        }
    }

    private fun mapPreferences(p: Preferences): AppSettings {
        val theme = p[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
        } ?: ThemeMode.SYSTEM

        val payBasis = p[Keys.PAY_BASIS_MODE]?.let {
            runCatching { PayBasisMode.valueOf(it) }.getOrDefault(PayBasisMode.DAYS)
        } ?: PayBasisMode.DAYS

        val restPeriods = if (p.contains(Keys.REST_PERIODS)) {
            TimeRange.decodeList(p[Keys.REST_PERIODS].orEmpty())
        } else {
            val legacyLunch = p[Keys.LUNCH_BREAK_MIN] ?: 60
            if (legacyLunch <= 0) {
                emptyList()
            } else {
                val endTotal = (12 * 60 + legacyLunch).coerceAtMost(23 * 60 + 59)
                listOf(TimeRange(12, 0, endTotal / 60, endTotal % 60))
            }
        }

        val overtimePeriods = if (p.contains(Keys.OT_PERIODS)) {
            TimeRange.decodeList(p[Keys.OT_PERIODS].orEmpty())
        } else {
            ShiftConfig.DEFAULT_OVERTIME_PERIODS
        }

        val workdays = p[Keys.WORKDAYS]?.let { raw ->
            val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
            parsed.ifEmpty { ShiftConfig.DEFAULT_WORKDAYS }
        } ?: ShiftConfig.DEFAULT_WORKDAYS

        val rawFlexLate = p[Keys.FLEX_LATE_MIN]
        val flexLateMigrated = p[Keys.FLEX_LATE_MIGRATED_V143] ?: false
        val effectiveFlexLate = when {
            rawFlexLate == null -> 0
            !flexLateMigrated && rawFlexLate == 15 -> 0
            else -> rawFlexLate
        }

        return AppSettings(
            shift = ShiftConfig(
                shiftName = p[Keys.SHIFT_NAME] ?: "标准班",
                startHour = p[Keys.SHIFT_START_H] ?: 9,
                startMinute = p[Keys.SHIFT_START_M] ?: 0,
                endHour = p[Keys.SHIFT_END_H] ?: 18,
                endMinute = p[Keys.SHIFT_END_M] ?: 0,
                restPeriods = restPeriods,
                flexibleLateMinutes = effectiveFlexLate,
                overtimeThresholdMinutes = p[Keys.OT_THRESHOLD_MIN] ?: 30,
                overtimeStepMinutes = p[Keys.OT_STEP_MINUTES]?.takeIf { ShiftConfig.isValidOvertimeStep(it) } ?: 15,
                overtimeWindowEnabled = p[Keys.OT_WINDOW_ENABLED] ?: false,
                overtimePeriods = overtimePeriods,
                workdays = workdays
            ),
            salary = SalaryConfig(
                baseMonthlySalary = p[Keys.BASE_SALARY] ?: 12000.0,
                payBasisMode = payBasis,
                monthlyPayDays = p[Keys.PAY_DAYS] ?: 21.75,
                monthlyPayHours = p[Keys.PAY_HOURS] ?: 174.0,
                dailyStandardHours = p[Keys.DAILY_HOURS] ?: 8.0,
                useCustomOvertimeRate = p[Keys.USE_CUSTOM_OT_RATE] ?: false,
                weekdayMultiplier = p[Keys.WEEKDAY_MULT] ?: 1.5,
                weekendMultiplier = p[Keys.WEEKEND_MULT] ?: 2.0,
                holidayMultiplier = p[Keys.HOLIDAY_MULT] ?: 3.0,
                customOvertimeWindowHourlyRate = p[Keys.CUSTOM_OT_WINDOW_RATE] ?: 120.0,
                customWeekdayHourlyRate = p[Keys.CUSTOM_WEEKDAY_RATE] ?: 100.0,
                customWeekendHourlyRate = p[Keys.CUSTOM_WEEKEND_RATE] ?: 140.0,
                customHolidayHourlyRate = p[Keys.CUSTOM_HOLIDAY_RATE] ?: 200.0,
                monthlyAllowance = p[Keys.ALLOWANCE] ?: 300.0,
                latePenaltyPerTime = p[Keys.LATE_PENALTY] ?: 0.0
            ),
            reminder = ReminderConfig(
                morningEnabled = p[Keys.MORNING_REMIND] ?: true,
                morningHour = p[Keys.MORNING_H] ?: 8,
                morningMinute = p[Keys.MORNING_M] ?: 50,
                eveningEnabled = p[Keys.EVENING_REMIND] ?: true,
                eveningHour = p[Keys.EVENING_H] ?: 18,
                eveningMinute = p[Keys.EVENING_M] ?: 0,
                hapticFeedbackEnabled = p[Keys.HAPTIC] ?: true
            ),
            themeMode = theme,
            hideSalaryAmount = if (p[Keys.HIDE_SALARY_MIGRATED_V145] == true) {
                p[Keys.HIDE_SALARY] ?: true
            } else {
                true
            },
            annualLeaveBalanceDays = p[Keys.ANNUAL_LEAVE] ?: 5.0,
            compLeaveBalanceDays = p[Keys.COMP_LEAVE] ?: 1.5
        )
    }
}
