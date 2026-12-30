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
import com.clockin.app.domain.model.ReminderConfig
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.domain.model.ThemeMode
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
        val FLEX_LATE_MIN = intPreferencesKey("flex_late_min")
        val OT_THRESHOLD_MIN = intPreferencesKey("ot_threshold_min")

        val BASE_SALARY = doublePreferencesKey("base_salary")
        val PAY_DAYS = doublePreferencesKey("pay_days")
        val DAILY_HOURS = doublePreferencesKey("daily_hours")
        val WEEKDAY_MULT = doublePreferencesKey("weekday_mult")
        val WEEKEND_MULT = doublePreferencesKey("weekend_mult")
        val HOLIDAY_MULT = doublePreferencesKey("holiday_mult")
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
            p[Keys.LUNCH_BREAK_MIN] = shift.lunchBreakMinutes
            p[Keys.FLEX_LATE_MIN] = shift.flexibleLateMinutes
            p[Keys.OT_THRESHOLD_MIN] = shift.overtimeThresholdMinutes
        }
    }

    suspend fun updateSalary(salary: SalaryConfig) {
        context.clockInDataStore.edit { p ->
            p[Keys.BASE_SALARY] = salary.baseMonthlySalary
            p[Keys.PAY_DAYS] = salary.monthlyPayDays
            p[Keys.DAILY_HOURS] = salary.dailyStandardHours
            p[Keys.WEEKDAY_MULT] = salary.weekdayMultiplier
            p[Keys.WEEKEND_MULT] = salary.weekendMultiplier
            p[Keys.HOLIDAY_MULT] = salary.holidayMultiplier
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

        return AppSettings(
            shift = ShiftConfig(
                shiftName = p[Keys.SHIFT_NAME] ?: "标准班",
                startHour = p[Keys.SHIFT_START_H] ?: 9,
                startMinute = p[Keys.SHIFT_START_M] ?: 0,
                endHour = p[Keys.SHIFT_END_H] ?: 18,
                endMinute = p[Keys.SHIFT_END_M] ?: 0,
                lunchBreakMinutes = p[Keys.LUNCH_BREAK_MIN] ?: 60,
                flexibleLateMinutes = p[Keys.FLEX_LATE_MIN] ?: 15,
                overtimeThresholdMinutes = p[Keys.OT_THRESHOLD_MIN] ?: 30
            ),
            salary = SalaryConfig(
                baseMonthlySalary = p[Keys.BASE_SALARY] ?: 12000.0,
                monthlyPayDays = p[Keys.PAY_DAYS] ?: 21.75,
                dailyStandardHours = p[Keys.DAILY_HOURS] ?: 8.0,
                weekdayMultiplier = p[Keys.WEEKDAY_MULT] ?: 1.5,
                weekendMultiplier = p[Keys.WEEKEND_MULT] ?: 2.0,
                holidayMultiplier = p[Keys.HOLIDAY_MULT] ?: 3.0,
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
            hideSalaryAmount = p[Keys.HIDE_SALARY] ?: false,
            annualLeaveBalanceDays = p[Keys.ANNUAL_LEAVE] ?: 5.0,
            compLeaveBalanceDays = p[Keys.COMP_LEAVE] ?: 1.5
        )
    }
}
