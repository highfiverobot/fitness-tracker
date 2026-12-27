package com.example.fitnesstracker

import android.app.Application
import com.example.fitnesstracker.data.health.HealthConnectManager
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.local.AppearancePreferences
import com.example.fitnesstracker.data.local.GoalsPreferences
import com.example.fitnesstracker.data.repository.FitnessRepository
import com.example.fitnesstracker.widget.FitnessWidgetProvider
import com.example.fitnesstracker.worker.DailySyncWorker

class FitnessTrackerApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val goalsPreferences: GoalsPreferences by lazy { GoalsPreferences(this) }
    val appearancePreferences: AppearancePreferences by lazy { AppearancePreferences(this) }
    val healthConnectManager: HealthConnectManager by lazy { HealthConnectManager(this) }
    val repository: FitnessRepository by lazy {
        FitnessRepository(
            dao = database.dailyStatsDao(),
            healthConnect = healthConnectManager,
            onSynced = { FitnessWidgetProvider.refreshAll(this) }
        )
    }

    override fun onCreate() {
        super.onCreate()
        DailySyncWorker.schedule(this)
    }
}
