package com.clockin.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.RecordType
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "attendance_records")
data class AttendanceRecordEntity(
    @PrimaryKey
    val dateIso: String, // yyyy-MM-dd
    val clockInTime: String? = null, // HH:mm:ss
    val clockOutTime: String? = null, // HH:mm:ss
    val recordType: String = RecordType.WORK.name,
    val manualOvertimeHours: Double = 0.0,
    val overtimeRateType: String = OvertimeRateType.NONE.name,
    val leaveHours: Double = 0.0,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

fun AttendanceRecordEntity.toDomain(): AttendanceRecord = AttendanceRecord(
    date = LocalDate.parse(dateIso),
    clockInTime = clockInTime?.takeIf { it.isNotBlank() }?.let { LocalTime.parse(it) },
    clockOutTime = clockOutTime?.takeIf { it.isNotBlank() }?.let { LocalTime.parse(it) },
    recordType = runCatching { RecordType.valueOf(recordType) }.getOrDefault(RecordType.WORK),
    manualOvertimeHours = manualOvertimeHours,
    overtimeRateType = runCatching { OvertimeRateType.valueOf(overtimeRateType) }.getOrDefault(OvertimeRateType.NONE),
    leaveHours = leaveHours,
    note = note,
    updatedAtMillis = updatedAtMillis
)

fun AttendanceRecord.toEntity(): AttendanceRecordEntity = AttendanceRecordEntity(
    dateIso = date.toString(),
    clockInTime = clockInTime?.toString(),
    clockOutTime = clockOutTime?.toString(),
    recordType = recordType.name,
    manualOvertimeHours = manualOvertimeHours,
    overtimeRateType = overtimeRateType.name,
    leaveHours = leaveHours,
    note = note,
    updatedAtMillis = updatedAtMillis
)
