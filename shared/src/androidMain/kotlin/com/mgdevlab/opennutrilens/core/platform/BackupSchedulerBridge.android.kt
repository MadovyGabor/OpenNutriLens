package com.mgdevlab.opennutrilens.core.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.features.backup.domain.AutoBackupRunResult
import com.mgdevlab.opennutrilens.features.backup.domain.RunAutoBackupUseCase
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.backup_notification_channel_name
import com.mgdevlab.opennutrilens.resources.backup_notification_failed_body
import com.mgdevlab.opennutrilens.resources.backup_notification_failed_title
import org.jetbrains.compose.resources.getString
import org.koin.core.context.GlobalContext
import java.util.concurrent.TimeUnit

const val EXTRA_OPEN_BACKUP_SETTINGS = "com.mgdevlab.opennutrilens.EXTRA_OPEN_BACKUP_SETTINGS"

class AndroidBackupSchedulerBridge(
    private val context: Context,
) : BackupSchedulerBridge {

    override suspend fun syncSchedule(frequency: AutoBackupFrequency) {
        val workManager = WorkManager.getInstance(context)
        when (frequency) {
            AutoBackupFrequency.OFF -> {
                workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            }
            AutoBackupFrequency.DAILY -> {
                val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(
                    repeatInterval = 24L,
                    repeatIntervalTimeUnit = TimeUnit.HOURS,
                    flexTimeInterval = 3L,
                    flexTimeIntervalUnit = TimeUnit.HOURS,
                )
                    .setConstraints(defaultConstraints())
                    .build()
                workManager.enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request,
                )
            }
            AutoBackupFrequency.WEEKLY -> {
                val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(
                    repeatInterval = 7L,
                    repeatIntervalTimeUnit = TimeUnit.DAYS,
                    flexTimeInterval = 6L,
                    flexTimeIntervalUnit = TimeUnit.HOURS,
                )
                    .setConstraints(defaultConstraints())
                    .build()
                workManager.enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request,
                )
            }
        }
    }

    private fun defaultConstraints(): Constraints = Constraints.Builder()
        .setRequiresBatteryNotLow(true)
        .setRequiresStorageNotLow(true)
        .build()

    companion object {
        const val UNIQUE_WORK_NAME = "opennutrilens_auto_backup"
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val useCase = GlobalContext.getOrNull()?.getOrNull<RunAutoBackupUseCase>()
            ?: return Result.success()
        when (val runResult = useCase(isBackgroundTrigger = true)) {
            is AutoBackupRunResult.Success,
            is AutoBackupRunResult.Skipped -> Unit
            is AutoBackupRunResult.Failure -> {
                AndroidBackupNotifier.showAutoBackupFailureNotification(
                    context = applicationContext,
                    error = runResult.error,
                )
            }
        }
        // Always succeed to avoid WorkManager retry storms; failures surface via 3 in-app banners.
        return Result.success()
    }
}

object AndroidBackupNotifier {
    private const val CHANNEL_ID = "backup_alerts"
    private const val NOTIFICATION_ID = 4102

    suspend fun showAutoBackupFailureNotification(
        context: Context,
        @Suppress("UNUSED_PARAMETER") error: BackupAutoError,
    ) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureChannel(context)
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_BACKUP_SETTINGS, true)
            }
        val pendingIntent = launchIntent?.let { intent ->
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val title = runCatching { getString(Res.string.backup_notification_failed_title) }
            .getOrDefault("Automatic backup failed")
        val body = runCatching { getString(Res.string.backup_notification_failed_body) }
            .getOrDefault("Tap to open Backup & Export and fix the issue.")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val name = runCatching { getString(Res.string.backup_notification_channel_name) }
            .getOrDefault("Backup alerts")
        val channel = NotificationChannel(
            CHANNEL_ID,
            name,
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }
}
