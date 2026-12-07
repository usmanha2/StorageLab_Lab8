package com.example.storagelab

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.storagelab.databinding.ActivityTask10Binding
import java.io.File
import java.util.concurrent.TimeUnit

class Task10Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask10Binding
    private lateinit var workManager: WorkManager

    companion object {
        private const val UNIQUE_PERIODIC_NAME = "storagelab_periodic_sync"
    }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun buildConstraints(): Constraints {
        val netType = if (b.cbRequireNetwork.isChecked) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED
        return Constraints.Builder()
            .setRequiredNetworkType(netType)
            .setRequiresCharging(b.cbRequireCharging.isChecked)
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask10Binding.inflate(layoutInflater)
        setContentView(b.root)

        workManager = WorkManager.getInstance(this)

        // 1. Enqueue OneTimeWorkRequest & observe WorkInfo state changes
        b.btnOneTimeSync.setOnClickListener {
            val request = OneTimeWorkRequestBuilder<StorageSyncWorker>()
                .setConstraints(buildConstraints())
                .setInputData(workDataOf(StorageSyncWorker.KEY_SOURCE to "OneTimeButton"))
                .build()

            workManager.enqueue(request)
            show("\nEnqueued OneTimeWork (${request.id})")

            workManager.getWorkInfoByIdLiveData(request.id).observe(this) { info ->
                if (info != null) {
                    val out = info.outputData.getString(StorageSyncWorker.KEY_RESULT_MSG) ?: ""
                    show(" • State: ${info.state} $out")
                }
            }
        }

        // 2. Test Retry + Exponential Backoff (Modify Phase)
        b.btnRetryTest.setOnClickListener {
            val request = OneTimeWorkRequestBuilder<StorageSyncWorker>()
                .setInputData(
                    workDataOf(
                        StorageSyncWorker.KEY_SOURCE to "RetryDemo",
                        StorageSyncWorker.KEY_SIMULATE_FAIL to true
                    )
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()

            workManager.enqueue(request)
            show("\nEnqueued RetryDemo (fails first 2 attempts, then succeeds)")

            workManager.getWorkInfoByIdLiveData(request.id).observe(this) { info ->
                if (info != null) {
                    show(" • Retry State: ${info.state} (runAttemptCount=${info.runAttemptCount})")
                }
            }
        }

        // 3. Enqueue Unique PeriodicWorkRequest (minimum interval = 15 minutes)
        b.btnPeriodicSync.setOnClickListener {
            val periodicRequest = PeriodicWorkRequestBuilder<StorageSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(buildConstraints())
                .setInputData(workDataOf(StorageSyncWorker.KEY_SOURCE to "Periodic15m"))
                .build()

            workManager.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
            show("\nScheduled Unique PeriodicWork ($UNIQUE_PERIODIC_NAME, every 15 min)")
        }

        // 4. Cancel Unique PeriodicWork
        b.btnCancelPeriodic.setOnClickListener {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_NAME)
            show("\nCancelled Unique PeriodicWork ($UNIQUE_PERIODIC_NAME)")
        }

        // 5. Inspect persisted log file written by Worker
        b.btnReadSyncLog.setOnClickListener {
            val logFile = File(filesDir, "sync_history.log")
            if (!logFile.exists()) {
                show("\nsync_history.log does not exist yet.")
            } else {
                show("\n--- sync_history.log ---\n${logFile.readText()}")
            }
        }
    }
}