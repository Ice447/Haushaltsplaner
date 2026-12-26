package de.haushaltsplaner.app.data.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class AutoBackupInterval(val label: String, val repeatDays: Long?) {
    OFF("Aus", null),
    DAILY("Täglich", 1L),
    WEEKLY("Wöchentlich", 7L)
}

data class WebDavConfig(
    val serverUrl: String = "",
    val remoteFolder: String = "Haushaltsplaner",
    val username: String = "",
    val password: String = "",
    val lastBackupEpochMillis: Long? = null,
    val lastBackupFileName: String? = null,
    val autoBackupInterval: AutoBackupInterval = AutoBackupInterval.DAILY,
    val autoBackupWifiOnly: Boolean = true,
    val autoBackupRetentionCount: Int = 14,
    val lastAutoBackupEpochMillis: Long? = null,
    val lastAutoBackupStatus: String? = null,
    val lastBackupContentHash: String? = null
) {
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()
}

/**
 * Stores WebDAV connection settings separately from regular preferences/JSON backups
 * and encrypts the password/app-token using Android Keystore (AES/GCM/NoPadding).
 */
class WebDavPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): WebDavConfig {
        val rawPassword = prefs.getString(KEY_PASSWORD_ENC, null)
        val decodedPassword = if (rawPassword.isNullOrEmpty()) "" else decrypt(rawPassword)
        val lastMillis = if (prefs.contains(KEY_LAST_BACKUP_MILLIS)) {
            prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L).takeIf { it > 0L }
        } else null
        val rawInterval = prefs.getString(KEY_AUTO_INTERVAL, AutoBackupInterval.DAILY.name)
        val autoInterval = AutoBackupInterval.entries.firstOrNull { it.name == rawInterval }
            ?: AutoBackupInterval.DAILY
        val lastAutoMillis = if (prefs.contains(KEY_LAST_AUTO_MILLIS)) {
            prefs.getLong(KEY_LAST_AUTO_MILLIS, 0L).takeIf { it > 0L }
        } else null
        return WebDavConfig(
            serverUrl = prefs.getString(KEY_SERVER_URL, "") ?: "",
            remoteFolder = prefs.getString(KEY_REMOTE_FOLDER, "Haushaltsplaner") ?: "Haushaltsplaner",
            username = prefs.getString(KEY_USERNAME, "") ?: "",
            password = decodedPassword,
            lastBackupEpochMillis = lastMillis,
            lastBackupFileName = prefs.getString(KEY_LAST_BACKUP_FILE, null),
            autoBackupInterval = autoInterval,
            autoBackupWifiOnly = prefs.getBoolean(KEY_AUTO_WIFI_ONLY, true),
            autoBackupRetentionCount = prefs.getInt(KEY_AUTO_RETENTION, 14).coerceAtLeast(0),
            lastAutoBackupEpochMillis = lastAutoMillis,
            lastAutoBackupStatus = prefs.getString(KEY_LAST_AUTO_STATUS, null),
            lastBackupContentHash = prefs.getString(KEY_LAST_CONTENT_HASH, null)
        )
    }

    fun save(config: WebDavConfig) {
        val encryptedPassword = if (config.password.isEmpty()) "" else encrypt(config.password)
        prefs.edit {
            putString(KEY_SERVER_URL, config.serverUrl.trim())
            putString(KEY_REMOTE_FOLDER, config.remoteFolder.trim())
            putString(KEY_USERNAME, config.username.trim())
            putString(KEY_PASSWORD_ENC, encryptedPassword)
            putString(KEY_AUTO_INTERVAL, config.autoBackupInterval.name)
            putBoolean(KEY_AUTO_WIFI_ONLY, config.autoBackupWifiOnly)
            putInt(KEY_AUTO_RETENTION, config.autoBackupRetentionCount.coerceAtLeast(0))
            if (config.lastBackupEpochMillis != null) {
                putLong(KEY_LAST_BACKUP_MILLIS, config.lastBackupEpochMillis)
            }
            if (config.lastBackupFileName != null) {
                putString(KEY_LAST_BACKUP_FILE, config.lastBackupFileName)
            }
            if (config.lastAutoBackupEpochMillis != null) {
                putLong(KEY_LAST_AUTO_MILLIS, config.lastAutoBackupEpochMillis)
            }
            if (config.lastAutoBackupStatus != null) {
                putString(KEY_LAST_AUTO_STATUS, config.lastAutoBackupStatus)
            }
            if (config.lastBackupContentHash != null) {
                putString(KEY_LAST_CONTENT_HASH, config.lastBackupContentHash)
            }
        }
    }

    fun markBackupSuccess(
        fileName: String,
        contentHash: String? = null,
        epochMillis: Long = System.currentTimeMillis()
    ) {
        prefs.edit {
            putLong(KEY_LAST_BACKUP_MILLIS, epochMillis)
            putString(KEY_LAST_BACKUP_FILE, fileName)
            if (contentHash != null) {
                putString(KEY_LAST_CONTENT_HASH, contentHash)
            }
        }
    }

    fun markAutoBackupResult(
        status: String,
        epochMillis: Long = System.currentTimeMillis(),
        uploadedFileName: String? = null,
        contentHash: String? = null
    ) {
        prefs.edit {
            putLong(KEY_LAST_AUTO_MILLIS, epochMillis)
            putString(KEY_LAST_AUTO_STATUS, status)
            if (uploadedFileName != null) {
                putLong(KEY_LAST_BACKUP_MILLIS, epochMillis)
                putString(KEY_LAST_BACKUP_FILE, uploadedFileName)
            }
            if (contentHash != null) {
                putString(KEY_LAST_CONTENT_HASH, contentHash)
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
            "$ENC_PREFIX$ivB64:$ctB64"
        }.getOrElse {
            plainText
        }
    }

    private fun decrypt(stored: String): String {
        if (!stored.startsWith(ENC_PREFIX)) return stored
        return runCatching {
            val parts = stored.removePrefix(ENC_PREFIX).split(":", limit = 2)
            if (parts.size != 2) return@runCatching ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }

    companion object {
        private const val PREFS_NAME = "webdav_prefs"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_REMOTE_FOLDER = "remote_folder"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD_ENC = "password_enc"
        private const val KEY_LAST_BACKUP_MILLIS = "last_backup_millis"
        private const val KEY_LAST_BACKUP_FILE = "last_backup_file"
        private const val KEY_AUTO_INTERVAL = "auto_backup_interval"
        private const val KEY_AUTO_WIFI_ONLY = "auto_backup_wifi_only"
        private const val KEY_AUTO_RETENTION = "auto_backup_retention"
        private const val KEY_LAST_AUTO_MILLIS = "last_auto_backup_millis"
        private const val KEY_LAST_AUTO_STATUS = "last_auto_backup_status"
        private const val KEY_LAST_CONTENT_HASH = "last_backup_content_hash"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "haushaltsplaner_webdav_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val ENC_PREFIX = "enc:v1:"
    }
}
