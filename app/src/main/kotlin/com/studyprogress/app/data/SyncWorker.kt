package com.studyprogress.app.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.studyprogress.app.StudyApp
import java.util.concurrent.TimeUnit

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as StudyApp).repository
        return when {
            repository.sync() -> Result.success()
            runAttemptCount < MAX_RETRIES -> Result.retry()
            // Backoff grows to hours and would hold up later checks; the hourly refresh takes over instead.
            else -> Result.failure()
        }
    }

    companion object {
        private const val MAX_RETRIES = 4
        private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun sendSoon(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(online)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()
            // Appending (not keeping) covers a toggle made while a running sync has already read the queue.
            WorkManager.getInstance(context)
                .enqueueUniqueWork("send", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }

        fun refreshHourly(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.HOURS).setConstraints(online).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("refresh", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
