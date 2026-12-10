package com.slatehabit.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.slatehabit.app.data.local.SlateDatabase
import com.slatehabit.app.data.preferences.ThemePreferencesRepository
import com.slatehabit.app.data.repository.HabitRepository
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class MidnightRolloverWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val db = SlateDatabase.getInstance(applicationContext)
            val themeRepo = ThemePreferencesRepository(applicationContext)
            val habitRepo = HabitRepository(applicationContext, db.habitDao(), themeRepo)

            habitRepo.seedDefaultsIfNeeded()
            habitRepo.ensureSnapshotForDate(LocalDate.now())
            habitRepo.refreshWidgets()

            scheduleNextMidnightWork(applicationContext)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "slate_midnight_rollover_work"

        fun scheduleNextMidnightWork(context: Context) {
            val now = LocalDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay().plusSeconds(5)
            val delayMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1000L)

            val request = OneTimeWorkRequestBuilder<MidnightRolloverWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun runImmediateRollover(context: Context) {
            val immediateRequest = OneTimeWorkRequestBuilder<MidnightRolloverWorker>().build()
            WorkManager.getInstance(context).enqueue(immediateRequest)
            scheduleNextMidnightWork(context)
        }
    }
}
