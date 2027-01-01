package com.clockin.app.export

import com.clockin.app.domain.calculator.AttendanceSalaryCalculator
import com.clockin.app.domain.model.AppSettings
import com.clockin.app.domain.model.AttendanceRecord
import com.clockin.app.domain.model.OvertimeRateType
import com.clockin.app.domain.model.RecordType
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

object LocalBackupExporter {

    /**
     * Builds UTF-8 with BOM CSV so Microsoft Excel displays Chinese headers & values cleanly.
     */
    fun buildAttendanceCsv(
        records: List<AttendanceRecord>,
        settings: AppSettings
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel
        sb.appendLine("日期,类型,状态,上班时间,下班时间,有效工时(h),加班时长(h),加班倍率,预估加班费(元),备注")

        val sorted = records.sortedBy { it.date }
        for (rec in sorted) {
            val eval = AttendanceSalaryCalculator.evaluateRecord(rec, settings.shift, settings.salary)
            val cols = listOf(
                rec.date.toString(),
                rec.recordType.label,
                eval.statusBadge,
                rec.clockInTime?.toString() ?: "",
                rec.clockOutTime?.toString() ?: "",
                AttendanceSalaryCalculator.formatHours(eval.workHours),
                AttendanceSalaryCalculator.formatHours(eval.overtimeHours),
                eval.effectiveOvertimeRate.label,
                eval.estimatedOvertimePay.roundToInt().toString(),
                escapeCsv(rec.note)
            )
            sb.appendLine(cols.joinToString(","))
        }
        return sb.toString()
    }

    fun buildJsonBackup(records: List<AttendanceRecord>): String {
        val root = JSONObject()
        root.put("app", "ClockinStandalone")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val arr = JSONArray()
        records.sortedBy { it.date }.forEach { rec ->
            val obj = JSONObject()
            obj.put("date", rec.date.toString())
            obj.put("clockInTime", rec.clockInTime?.toString() ?: "")
            obj.put("clockOutTime", rec.clockOutTime?.toString() ?: "")
            obj.put("recordType", rec.recordType.name)
            obj.put("manualOvertimeHours", rec.manualOvertimeHours)
            obj.put("overtimeRateType", rec.overtimeRateType.name)
            obj.put("leaveHours", rec.leaveHours)
            obj.put("note", rec.note)
            obj.put("updatedAtMillis", rec.updatedAtMillis)
            arr.put(obj)
        }
        root.put("records", arr)
        return root.toString(2)
    }

    fun parseJsonBackup(jsonText: String): List<AttendanceRecord> {
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("records")
        val result = mutableListOf<AttendanceRecord>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val date = LocalDate.parse(obj.getString("date"))
            val inStr = obj.optString("clockInTime", "")
            val outStr = obj.optString("clockOutTime", "")
            result.add(
                AttendanceRecord(
                    date = date,
                    clockInTime = inStr.takeIf { it.isNotBlank() }?.let { LocalTime.parse(it) },
                    clockOutTime = outStr.takeIf { it.isNotBlank() }?.let { LocalTime.parse(it) },
                    recordType = runCatching { RecordType.valueOf(obj.optString("recordType")) }
                        .getOrDefault(RecordType.WORK),
                    manualOvertimeHours = obj.optDouble("manualOvertimeHours", 0.0),
                    overtimeRateType = runCatching { OvertimeRateType.valueOf(obj.optString("overtimeRateType")) }
                        .getOrDefault(OvertimeRateType.NONE),
                    leaveHours = obj.optDouble("leaveHours", 0.0),
                    note = obj.optString("note", ""),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            )
        }
        return result
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) {
            "\"$clean\""
        } else clean
    }
}
