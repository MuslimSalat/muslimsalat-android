package com.muslimsalat.app.alarm

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.muslimsalat.app.app
import java.util.concurrent.TimeUnit

/** Once a day, with a network: the update check, new times if needed, and fresh alarms. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext.app
        app.repo.checkApps()
        val good = app.repo.refresh()
        app.changed()
        return if (good || !app.repo.current.settings.setupDone || runAttemptCount >= 3) Result.success() else Result.retry()
    }

    companion object {
        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun daily(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "daily",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.DAYS).setConstraints(online).build(),
            )
        }

        fun soon(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                "soon",
                ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<RefreshWorker>().setConstraints(online).build(),
            )
        }
    }
}
