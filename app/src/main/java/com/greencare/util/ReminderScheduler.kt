package com.greencare.util

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.greencare.worker.CareReminderWorker
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun scheduleReminderForTask(
        context: Context,
        scheduleId: Long,
        plantName: String,
        taskTitle: String,
        taskType: String,
        scheduledDateMillis: Long
    ) {
        val now = System.currentTimeMillis()
        // Si la date est aujourd'hui ou déjà passée, prévoir un court délai de 15 s ; sinon calculer jusqu'au matin 9h
        val delayMs = (scheduledDateMillis - now).coerceAtLeast(15_000L)

        val request = OneTimeWorkRequestBuilder<CareReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    CareReminderWorker.KEY_SCHEDULE_ID to scheduleId,
                    CareReminderWorker.KEY_PLANT_NAME to plantName,
                    CareReminderWorker.KEY_TASK_TITLE to taskTitle,
                    CareReminderWorker.KEY_TASK_TYPE to taskType
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "care_reminder_$scheduleId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelReminder(context: Context, scheduleId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork("care_reminder_$scheduleId")
    }

    /**
     * Déclenche immédiatement un rappel de démonstration (notification + vibration).
     */
    fun triggerImmediateTestReminder(
        context: Context,
        plantName: String,
        taskTitle: String
    ): Boolean {
        NotificationHelper.showCareReminderNotification(
            context = context,
            notificationId = 3999,
            title = "Rappel d'entretien • $plantName",
            body = "$taskTitle — N'oubliez pas d'arroser ou de soigner votre plante aujourd'hui."
        )
        return VibrationHelper.triggerReminderVibration(context)
    }
}
