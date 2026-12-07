package com.example.storagelab

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StorageSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_SOURCE = "sync_source"
        const val KEY_SIMULATE_FAIL = "simulate_fail"
        const val KEY_RESULT_MSG = "result_msg"
    }

    override suspend fun doWork(): Result {
        val source = inputData.getString(KEY_SOURCE) ?: "Unknown"
        val simulateFail = inputData.getBoolean(KEY_SIMULATE_FAIL, false)

        Log.d("LAB", "StorageSyncWorker started (attempt=${runAttemptCount + 1}, source=$source)")

        // Simulate transient failure to demonstrate Result.retry() + BackoffPolicy
        if (simulateFail && runAttemptCount < 2) {
            Log.w("LAB", "Simulated network error — requesting WorkManager retry")
            return Result.retry()
        }

        return try {
            val timestamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

            // 1. Persist sync entry into Room Database
            val dao = AppRoomDatabase.getInstance(applicationContext).noteDao()
            dao.insert(
                RoomNote(
                    title = "Auto-Sync [$source]",
                    category = "WorkManager",
                    isPinned = false
                )
            )

            // 2. Append log entry to internal storage file
            val logFile = File(applicationContext.filesDir, "sync_history.log")
            val entry = "[$timestamp] Synced via $source (attempt #${runAttemptCount + 1})\n"
            logFile.appendText(entry)

            val output = workDataOf(KEY_RESULT_MSG to "Completed at $timestamp ($source)")
            Result.success(output)
        } catch (e: Exception) {
            Log.e("LAB", "Worker failed permanently: ${e.message}")
            Result.failure(workDataOf(KEY_RESULT_MSG to "Error: ${e.message}"))
        }
    }
}