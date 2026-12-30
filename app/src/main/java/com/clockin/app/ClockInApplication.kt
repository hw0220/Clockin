package com.clockin.app

import android.app.Application
import com.clockin.app.data.db.ClockInDatabase
import com.clockin.app.data.prefs.SettingsDataStore
import com.clockin.app.data.repository.AttendanceRepository

class ClockInApplication : Application() {

    lateinit var repository: AttendanceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = ClockInDatabase.getInstance(this)
        val settingsDataStore = SettingsDataStore(this)
        repository = AttendanceRepository(
            dao = database.attendanceDao(),
            settingsDataStore = settingsDataStore
        )
    }
}
