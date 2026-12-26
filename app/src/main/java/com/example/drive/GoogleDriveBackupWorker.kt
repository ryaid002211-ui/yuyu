package com.example.drive

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.StoreRepository
import com.example.data.StoreSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class GoogleDriveDataBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        StoreRepository.init(applicationContext)
        val s = StoreRepository.store.value.settings
        if (!s.gdriveConnected || !s.gdriveDataEnabled) return Result.success()

        val token = GoogleDriveManager.requestSilentToken(applicationContext, s.gdriveEmail)
        if (token.isNullOrBlank()) {
            StoreRepository.update {
                it.settings.gdriveLastAttemptStatus = "يحتاج إعادة ربط حساب Google"
            }
            return Result.success()
        }

        val deviceId = safeDeviceLabel(applicationContext, s.deviceId)
        val res = GoogleDriveManager.uploadDataBackup(
            token = token,
            folderName = s.gdriveFolderName.ifBlank { GoogleDriveManager.DEFAULT_FOLDER_NAME },
            prefix = s.gdriveBackupPrefix.ifBlank { GoogleDriveManager.DEFAULT_BACKUP_PREFIX },
            deviceId = deviceId
        )
        return if (res.isSuccess) {
            StoreRepository.update {
                it.settings.gdriveNextScheduledAt = GoogleDriveScheduler.nextScheduledLabel(
                    interval = s.gdriveSchedule,
                    hour = s.gdriveDataTimeHour,
                    minute = s.gdriveDataTimeMinute
                )
            }
            Result.success()
        } else {
            Result.retry()
        }
    }
}

class GoogleDriveImagesBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        StoreRepository.init(applicationContext)
        val s = StoreRepository.store.value.settings
        if (!s.gdriveConnected || !s.gdriveImagesEnabled) return Result.success()

        val token = GoogleDriveManager.requestSilentToken(applicationContext, s.gdriveEmail) ?: return Result.success()
        val deviceId = safeDeviceLabel(applicationContext, s.deviceId)
        val res = GoogleDriveManager.uploadImagesBackup(
            token = token,
            folderName = s.gdriveFolderName.ifBlank { GoogleDriveManager.DEFAULT_FOLDER_NAME },
            prefix = s.gdriveBackupPrefix.ifBlank { GoogleDriveManager.DEFAULT_BACKUP_PREFIX },
            deviceId = deviceId
        )
        return if (res.isSuccess) {
            StoreRepository.update {
                it.settings.gdriveImagesNextScheduledAt = GoogleDriveScheduler.nextScheduledLabel(
                    interval = s.gdriveImagesSchedule,
                    hour = s.gdriveImagesTimeHour,
                    minute = s.gdriveImagesTimeMinute
                )
            }
            Result.success()
        } else {
            Result.retry()
        }
    }
}

fun safeDeviceLabel(context: Context, fallbackId: String): String {
    val model = "${Build.MANUFACTURER}_${Build.MODEL}".replace(Regex("\\s+"), "_").take(24)
    val androidId = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull().orEmpty().take(6)
    return listOf(model, androidId.ifBlank { fallbackId.take(6) })
        .filter { it.isNotBlank() }
        .joinToString("-")
        .ifBlank { "Android" }
}

object GoogleDriveScheduler {
    private const val DATA_WORK_NAME = "smartadmin_gdrive_data_backup"
    private const val IMAGES_WORK_NAME = "smartadmin_gdrive_images_backup"

    private fun intervalHours(interval: String): Long = when (interval) {
        "6h" -> 6L
        "12h" -> 12L
        "daily", "24h" -> 24L
        "weekly" -> 24L * 7L
        "monthly" -> 24L * 30L
        else -> 24L
    }

    private fun initialDelayMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_MONTH, 1)
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
    }

    fun formatTimeArabic(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val suffix = if (h < 12) "ص" else "م"
        val displayH = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", displayH, m, suffix)
    }

    fun nextScheduledLabel(interval: String, hour: Int, minute: Int): String {
        val cal = Calendar.getInstance()
        if (interval == "6h" || interval == "12h") {
            cal.add(Calendar.HOUR_OF_DAY, intervalHours(interval).toInt())
        } else {
            cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        val dateStr = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(cal.time)
        val timeStr = formatTimeArabic(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        return "$dateStr $timeStr"
    }

    fun applySchedules(context: Context, settings: StoreSettings) {
        val wm = WorkManager.getInstance(context)

        if (settings.gdriveConnected && settings.gdriveDataEnabled) {
            val hours = intervalHours(settings.gdriveSchedule)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<GoogleDriveDataBackupWorker>(hours, TimeUnit.HOURS)
                .setInitialDelay(
                    if (hours >= 24L) initialDelayMillis(settings.gdriveDataTimeHour, settings.gdriveDataTimeMinute) else 15L * 60_000L,
                    TimeUnit.MILLISECONDS
                )
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(DATA_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else {
            wm.cancelUniqueWork(DATA_WORK_NAME)
        }

        if (settings.gdriveConnected && settings.gdriveImagesEnabled) {
            val hours = intervalHours(settings.gdriveImagesSchedule)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (settings.gdriveWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .setRequiresCharging(settings.gdriveImagesChargingOnly)
                .build()
            val req = PeriodicWorkRequestBuilder<GoogleDriveImagesBackupWorker>(hours, TimeUnit.HOURS)
                .setInitialDelay(
                    initialDelayMillis(settings.gdriveImagesTimeHour, settings.gdriveImagesTimeMinute),
                    TimeUnit.MILLISECONDS
                )
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(IMAGES_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        } else {
            wm.cancelUniqueWork(IMAGES_WORK_NAME)
        }
    }
}
