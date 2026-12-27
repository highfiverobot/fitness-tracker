package com.example.fitnesstracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.fitnesstracker.FitnessTrackerApp
import com.example.fitnesstracker.data.repository.SyncResult
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class DailySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as FitnessTrackerApp).repository
        val today = LocalDate.now()
        // Sync yesterday too so late-night steps before midnight get finalized.
        val yesterdayResult = repository.syncDate(today.minusDays(1))
        val todayResult = repository.syncDate(today)
        com.example.fitnesstracker.widget.FitnessWidgetProvider.refreshAll(applicationContext)

        return if (todayResult is SyncResult.Error && yesterdayResult is SyncResult.Error) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "daily_fitness_sync"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailySyncWorker>(1, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
