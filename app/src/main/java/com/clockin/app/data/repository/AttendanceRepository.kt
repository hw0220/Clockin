package com.clockin.app.data.repository

import com.clockin.app.data.db.AttendanceDao
import com.clockin.app.data.db.toDomain
import com.clockin.app.data.db.toEntity
import com.clockin.app.data.prefs.SettingsDataStore
import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.RecordType
import com.clockin.app.domain.model.ReminderConfig
import com.clockin.app.domain.model.SalaryConfig
import com.clockin.app.domain.model.ShiftConfig
import com.clockin.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

data class PunchResult(
    val actionLabel: String,
    val time: LocalTime,
    val record: AttendanceRecord
)

class AttendanceRepository(
    private val dao: AttendanceDao,
    private val settingsDataStore: SettingsDataStore
) {
    val allRecordsFlow: Flow<List<AttendanceRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    fun observeDate(date: LocalDate): Flow<AttendanceRecord?> =
        dao.observeByDate(date.toString()).map { it?.toDomain() }

    suspend fun getRecordOnce(date: LocalDate): AttendanceRecord? =
        dao.getByDate(date.toString())?.toDomain()

    suspend fun getAllRecordsOnce(): List<AttendanceRecord> =
        dao.getAllOnce().map { it.toDomain() }

    suspend fun getMonthRecordsOnce(month: YearMonth): List<AttendanceRecord> {
        val start = month.atDay(1).toString()
        val end = month.atEndOfMonth().toString()
        return dao.getRange(start, end).map { it.toDomain() }
    }

    suspend fun getSettingsOnce(): AppSettings = settingsDataStore.getSettingsOnce()

    /**
     * One-tap punch used by both the main Clock-In screen and Android Glance Desktop Widgets.
     */
    suspend fun quickPunchNow(
        date: LocalDate = LocalDate.now(),
        now: LocalTime = LocalTime.now().withNano(0)
    ): PunchResult {
        val existing = dao.getByDate(date.toString())?.toDomain()
        val settings = settingsDataStore.getSettingsOnce()
        val isRestDay = settings.shift.isRestDay(date)

        val updated: AttendanceRecord
        val actionLabel: String

        if (existing == null || existing.clockInTime == null) {
            updated = AttendanceRecord(
                date = date,
                clockInTime = now,
                clockOutTime = existing?.clockOutTime,
                recordType = if (isRestDay) RecordType.OVERTIME_ONLY else RecordType.WORK,
                overtimeRateType = if (isRestDay) OvertimeRateType.WEEKEND else OvertimeRateType.NONE,
                note = existing?.note ?: if (isRestDay) "休息日加班打卡" else "本地打卡",
                updatedAtMillis = System.currentTimeMillis()
            )
            actionLabel = if (isRestDay) "休息日加班上班" else "上班打卡"
        } else {
            val wasClockedOut = existing.clockOutTime != null
            updated = existing.copy(
                clockOutTime = now,
                updatedAtMillis = System.currentTimeMillis()
            )
            actionLabel = if (wasClockedOut) "更新下班卡" else "下班打卡"
        }

        dao.upsert(updated.toEntity())
        return PunchResult(actionLabel = actionLabel, time = now, record = updated)
    }

    suspend fun saveRecord(record: AttendanceRecord) {
        dao.upsert(record.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    suspend fun importRecords(records: List<AttendanceRecord>) {
        dao.upsertAll(records.map { it.toEntity() })
    }

    suspend fun deleteRecord(date: LocalDate) {
        dao.deleteByDate(date.toString())
    }

    suspend fun clearAllRecords() {
        dao.clearAll()
    }

    suspend fun updateShift(shift: ShiftConfig) = settingsDataStore.updateShift(shift)
    suspend fun updateSalary(salary: SalaryConfig) = settingsDataStore.updateSalary(salary)
    suspend fun updateReminder(reminder: ReminderConfig) = settingsDataStore.updateReminder(reminder)
    suspend fun updateThemeMode(mode: ThemeMode) = settingsDataStore.updateThemeMode(mode)
    suspend fun toggleHideSalary(hidden: Boolean) = settingsDataStore.toggleHideSalary(hidden)
    suspend fun updateLeaveBalance(annualDays: Double, compDays: Double) =
        settingsDataStore.updateLeaveBalance(annualDays, compDays)

    /**
     * Seeds realistic current-month demo data so users can immediately explore Calendar,
     * Statistics, Overtime Pay & Salary Estimation.
     */
    suspend fun seedDemoDataForCurrentMonth(today: LocalDate = LocalDate.now()) {
        val month = YearMonth.from(today)
        val settings = settingsDataStore.getSettingsOnce()
        val demoList = mutableListOf<AttendanceRecord>()

        for (day in 1 until today.dayOfMonth) {
            val d = month.atDay(day)
            val restDay = settings.shift.isRestDay(d)
            if (restDay) {
                if (day == today.dayOfMonth - 4 || day == 13) {
                    demoList.add(
                        AttendanceRecord(
                            date = d,
                            clockInTime = LocalTime.of(9, 30, 0),
                            clockOutTime = LocalTime.of(13, 30, 0),
                            recordType = RecordType.OVERTIME_ONLY,
                            manualOvertimeHours = 4.0,
                            overtimeRateType = OvertimeRateType.WEEKEND,
                            note = "周末项目上线加班"
                        )
                    )
                }
                continue
            }

            when {
                day == (today.dayOfMonth - 1).coerceAtLeast(1) -> {
                    demoList.add(
                        AttendanceRecord(
                            date = d,
                            clockInTime = LocalTime.of(8, 48, 12),
                            clockOutTime = LocalTime.of(19, 35, 20),
                            recordType = RecordType.WORK,
                            overtimeRateType = OvertimeRateType.WEEKDAY,
                            note = "版本发布支持"
                        )
                    )
                }
                day == (today.dayOfMonth - 2).coerceAtLeast(1) -> {
                    demoList.add(
                        AttendanceRecord(
                            date = d,
                            clockInTime = LocalTime.of(9, 22, 5),
                            clockOutTime = LocalTime.of(18, 18, 40),
                            recordType = RecordType.WORK,
                            note = "早高峰地铁延误"
                        )
                    )
                }
                day == (today.dayOfMonth - 5).coerceAtLeast(1) -> {
                    demoList.add(
                        AttendanceRecord(
                            date = d,
                            clockInTime = LocalTime.of(8, 52, 19),
                            clockOutTime = null,
                            recordType = RecordType.WORK,
                            note = "忘记打下班卡"
                        )
                    )
                }
                day == (today.dayOfMonth - 6).coerceAtLeast(1) -> {
                    demoList.add(
                        AttendanceRecord(
                            date = d,
                            recordType = RecordType.PAID_LEAVE,
                            note = "带薪年假 1天"
                        )
                    )
                }
                day % 5 == 0 -> {
                    demoList.add(
                        AttendanceRecord(
                            date = d,
                            clockInTime = LocalTime.of(8, 50, 10),
                            clockOutTime = LocalTime.of(19, 10, 33),
                            recordType = RecordType.WORK,
                            overtimeRateType = OvertimeRateType.WEEKDAY,
                            note = "常规迭代加班"
                        )
                    )
                }
                else -> {
                    demoList.add(
                        AttendanceRecord(
                            date = d,
                            clockInTime = LocalTime.of(8, 49 + (day % 8), 15),
                            clockOutTime = LocalTime.of(18, 5 + (day % 16), 22),
                            recordType = RecordType.WORK,
                            note = "正常出勤"
                        )
                    )
                }
            }
        }

        // Also add morning punch for today if not yet punched
        if (dao.getByDate(today.toString()) == null) {
            demoList.add(
                AttendanceRecord(
                    date = today,
                    clockInTime = LocalTime.of(8, 52, 14),
                    clockOutTime = null,
                    recordType = RecordType.WORK,
                    note = "今日上班打卡"
                )
            )
        }

        dao.upsertAll(demoList.map { it.toEntity() })
    }
}
