package com.clockin.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AttendanceRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ClockInDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao

    companion object {
        @Volatile
        private var INSTANCE: ClockInDatabase? = null

        fun getInstance(context: Context): ClockInDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClockInDatabase::class.java,
                    "clockin_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
