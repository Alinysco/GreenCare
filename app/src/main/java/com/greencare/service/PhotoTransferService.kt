package com.greencare.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.greencare.GreenCareApplication
import com.greencare.MainActivity
import com.greencare.R
import com.greencare.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * Contrainte technique #6 : Service Android dédié au transfert d'une photographie
 * vers l'outil d'identification avec notification de progression en temps réel.
 */
class PhotoTransferService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val photoPath = intent?.getStringExtra(EXTRA_PHOTO_PATH).orEmpty()
        val organ = intent?.getStringExtra(EXTRA_ORGAN).orEmpty().ifBlank { "Feuille" }

        NotificationHelper.ensureChannels(this)
        promoteToForeground(0, "Préparation de l'image...")

        if (photoPath.isBlank()) {
            PhotoTransferProgressBus.onFailed("Chemin de photographie manquant.")
            stopForegroundAndFinish()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            try {
                val app = application as GreenCareApplication
                val photoFile = File(photoPath)

                updateStage(15, "Préparation et optimisation de l'image...")
                delay(350)

                updateStage(42, "Envoi de la photographie...")
                delay(420)

                updateStage(72, "Analyse botanique ($organ)...")
                val result = app.botanicalRepository.identifyPlantFromPhoto(photoFile, organ)

                updateStage(96, "Finalisation des résultats...")
                delay(220)

                PhotoTransferProgressBus.onCompleted(result)
                postCompletionNotification(
                    topMatch = result.candidates.firstOrNull()?.commonName ?: "Espèce analysée",
                    confidence = result.candidates.firstOrNull()?.scorePercent ?: 0
                )
            } catch (e: Exception) {
                PhotoTransferProgressBus.onFailed("Erreur lors du transfert : ${e.message ?: "inconnue"}")
            } finally {
                stopForegroundAndFinish()
            }
        }

        return START_NOT_STICKY
    }

    private fun promoteToForeground(progress: Int, message: String) {
        val notification = buildProgressNotification(progress, message)
        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, notification, fgType)
        }
        PhotoTransferProgressBus.onProgress(progress, message)
    }

    private fun updateStage(progress: Int, message: String) {
        PhotoTransferProgressBus.onProgress(progress, message)
        if (NotificationHelper.hasNotificationPermission(this)) {
            runCatching {
                NotificationManagerCompat.from(this)
                    .notify(FOREGROUND_NOTIFICATION_ID, buildProgressNotification(progress, message))
            }
        }
    }

    private fun buildProgressNotification(progress: Int, stageText: String) =
        NotificationCompat.Builder(this, NotificationHelper.CHANNEL_TRANSFER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Analyse photo GreenCare ($progress %)")
            .setContentText(stageText)
            .setProgress(100, progress.coerceIn(0, 100), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(createLaunchPendingIntent())
            .build()

    private fun postCompletionNotification(topMatch: String, confidence: Int) {
        if (!NotificationHelper.hasNotificationPermission(this)) return
        val notification = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_TRANSFER)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Identification terminée (100 %)")
            .setContentText("Résultat principal : $topMatch ($confidence %)")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(createLaunchPendingIntent())
            .build()
        runCatching {
            NotificationManagerCompat.from(this).notify(COMPLETION_NOTIFICATION_ID, notification)
        }
    }

    private fun createLaunchPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopForegroundAndFinish() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_PHOTO_PATH = "extra_photo_path"
        private const val EXTRA_ORGAN = "extra_organ"
        private const val FOREGROUND_NOTIFICATION_ID = 4101
        private const val COMPLETION_NOTIFICATION_ID = 4102

        fun startTransfer(context: Context, photoPath: String, organ: String) {
            val intent = Intent(context, PhotoTransferService::class.java).apply {
                putExtra(EXTRA_PHOTO_PATH, photoPath)
                putExtra(EXTRA_ORGAN, organ)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
