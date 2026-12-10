package com.greencare.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.greencare.util.NotificationHelper
import com.greencare.util.VibrationHelper

/**
 * Tâche WorkManager planifiée pour déclencher la notification d'entretien
 * accompagnée d'une vibration (contrainte technique #5).
 */
class CareReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val scheduleId = inputData.getLong(KEY_SCHEDULE_ID, 1L)
        val plantName = inputData.getString(KEY_PLANT_NAME) ?: "Votre plante"
        val taskTitle = inputData.getString(KEY_TASK_TITLE) ?: "Entretien programmé"
        val taskType = inputData.getString(KEY_TASK_TYPE) ?: "ARROSAGE"

        val notifTitle = "Rappel GreenCare • $plantName"
        val notifBody = "$taskTitle ($taskType) — pensez à consulter le calendrier d'entretien."

        NotificationHelper.showCareReminderNotification(
            context = applicationContext,
            notificationId = (3000 + (scheduleId % 900)).toInt(),
            title = notifTitle,
            body = notifBody
        )
        VibrationHelper.triggerReminderVibration(applicationContext)

        return Result.success()
    }

    companion object {
        const val KEY_SCHEDULE_ID = "schedule_id"
        const val KEY_PLANT_NAME = "plant_name"
        const val KEY_TASK_TITLE = "task_title"
        const val KEY_TASK_TYPE = "task_type"
    }
}
