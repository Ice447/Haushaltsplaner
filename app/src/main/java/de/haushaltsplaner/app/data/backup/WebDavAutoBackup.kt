package de.haushaltsplaner.app.data.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.haushaltsplaner.app.HaushaltsplanerApp
import de.haushaltsplaner.app.data.BudgetRepository
import de.haushaltsplaner.app.data.UserPreferencesStore
import de.haushaltsplaner.app.data.db.AppDatabase
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

object WebDavAutoBackupRetention {
    const val AUTO_BACKUP_PREFIX = "haushaltsplaner-auto-"
    val RETENTION_OPTIONS = listOf(7, 14, 30, 0)

    fun isAutoBackupFile(fileName: String): Boolean =
        fileName.startsWith(AUTO_BACKUP_PREFIX) && fileName.endsWith(".json", ignoreCase = true)

    fun buildAutoBackupFileName(dateTime: LocalDateTime = LocalDateTime.now()): String =
        "${AUTO_BACKUP_PREFIX}${dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"))}.json"

    /**
     * Returns the oldest auto-backup files to delete so at most [keepCount] auto backups remain.
     * Manual backups and foreign files are never returned. [newlyUploadedFileName] is always preserved.
     */
    fun filesToDelete(
        files: List<RemoteBackupFile>,
        keepCount: Int,
        newlyUploadedFileName: String? = null
    ): List<RemoteBackupFile> {
        if (keepCount <= 0) return emptyList()

        val sortedAutoFiles = files
            .filter { isAutoBackupFile(it.fileName) }
            .distinctBy { it.fileName }
            .sortedByDescending { it.fileName }

        val newFileAlreadyListed = newlyUploadedFileName == null ||
            sortedAutoFiles.any { it.fileName == newlyUploadedFileName }

        val dropOffset = if (newFileAlreadyListed) keepCount else (keepCount - 1).coerceAtLeast(0)

        return sortedAutoFiles
            .drop(dropOffset)
            .filter { it.fileName != newlyUploadedFileName }
    }
}

class WebDavAutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val store = WebDavPreferencesStore(applicationContext)
        val config = store.load()
        if (!config.isConfigured || config.autoBackupInterval == AutoBackupInterval.OFF) {
            return Result.success()
        }

        val container = (applicationContext as? HaushaltsplanerApp)?.container
        val repository = container?.repository ?: BudgetRepository(AppDatabase.getInstance(applicationContext))
        val preferencesStore = container?.preferencesStore ?: UserPreferencesStore(applicationContext)

        val exported = BackupManager(repository, preferencesStore).exportJsonWithMeta()

        if (exported.transactionCount == 0 && exported.recurringRuleCount == 0) {
            store.markAutoBackupResult("Übersprungen (keine Buchungen vorhanden)")
            return Result.success()
        }

        if (config.lastBackupContentHash != null && config.lastBackupContentHash == exported.contentHash) {
            store.markAutoBackupResult("Aktuell (keine Änderungen)")
            return Result.success()
        }

        val client = WebDavClient()
        val fileName = WebDavAutoBackupRetention.buildAutoBackupFileName()
        val uploadResult = client.uploadBackup(config, fileName, exported.json)

        return uploadResult.fold(
            onSuccess = {
                if (config.autoBackupRetentionCount > 0) {
                    client.listBackups(config).onSuccess { remoteFiles ->
                        WebDavAutoBackupRetention
                            .filesToDelete(remoteFiles, config.autoBackupRetentionCount, fileName)
                            .forEach { old -> client.deleteBackup(config, old.fileName) }
                    }
                }
                store.markAutoBackupResult(
                    status = "Erfolgreich ($fileName)",
                    uploadedFileName = fileName,
                    contentHash = exported.contentHash
                )
                Result.success()
            },
            onFailure = { err ->
                store.markAutoBackupResult("Fehlgeschlagen: ${err.message ?: "Unbekannter Fehler"}")
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        )
    }
}

object WebDavAutoBackupScheduler {
    private const val UNIQUE_WORK_NAME = "haushaltsplaner_webdav_auto_backup"

    fun sync(
        context: Context,
        config: WebDavConfig = WebDavPreferencesStore(context).load()
    ) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val repeatDays = config.autoBackupInterval.repeatDays
        if (!config.isConfigured || repeatDays == null) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (config.autoBackupWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
            )
            .build()

        val request = PeriodicWorkRequestBuilder<WebDavAutoBackupWorker>(repeatDays, TimeUnit.DAYS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
