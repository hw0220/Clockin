package com.clockin.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

    @Query("SELECT * FROM attendance_records ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE dateIso = :dateIso LIMIT 1")
    fun observeByDate(dateIso: String): Flow<AttendanceRecordEntity?>

    @Query("SELECT * FROM attendance_records WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): AttendanceRecordEntity?

    @Query("SELECT * FROM attendance_records WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso DESC")
    fun observeRange(startIso: String, endIso: String): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getRange(startIso: String, endIso: String): List<AttendanceRecordEntity>

    @Query("SELECT * FROM attendance_records ORDER BY dateIso ASC")
    suspend fun getAllOnce(): List<AttendanceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AttendanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AttendanceRecordEntity>)

    @Query("DELETE FROM attendance_records WHERE dateIso = :dateIso")
    suspend fun deleteByDate(dateIso: String)

    @Query("DELETE FROM attendance_records")
    suspend fun clearAll()
}
