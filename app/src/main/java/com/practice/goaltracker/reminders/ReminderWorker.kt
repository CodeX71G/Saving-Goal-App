package com.practice.goaltracker.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Only posts the test notification. Real reminders come from [ReminderReceiver] (an exact alarm). */
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (inputData.getBoolean(KEY_TEST, false)) {
            ReminderNotifier.showTest(applicationContext)
        } else {
            ReminderRunner.postDueToday(applicationContext)
        }
        return Result.success()
    }

    companion object {
        const val KEY_TEST = "test"
    }
}
