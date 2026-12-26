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

data class WebDavConfig(
    val serverUrl: String = "",
    val remoteFolder: String = "Haushaltsplaner",
    val username: String = "",
    val password: String = "",
    val lastBackupEpochMillis: Long? = null,
    val lastBackupFileName: String? = null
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
        return WebDavConfig(
            serverUrl = prefs.getString(KEY_SERVER_URL, "") ?: "",
            remoteFolder = prefs.getString(KEY_REMOTE_FOLDER, "Haushaltsplaner") ?: "Haushaltsplaner",
            username = prefs.getString(KEY_USERNAME, "") ?: "",
            password = decodedPassword,
            lastBackupEpochMillis = lastMillis,
            lastBackupFileName = prefs.getString(KEY_LAST_BACKUP_FILE, null)
        )
    }

    fun save(config: WebDavConfig) {
        val encryptedPassword = if (config.password.isEmpty()) "" else encrypt(config.password)
        prefs.edit {
            putString(KEY_SERVER_URL, config.serverUrl.trim())
            putString(KEY_REMOTE_FOLDER, config.remoteFolder.trim())
            putString(KEY_USERNAME, config.username.trim())
            putString(KEY_PASSWORD_ENC, encryptedPassword)
            if (config.lastBackupEpochMillis != null) {
                putLong(KEY_LAST_BACKUP_MILLIS, config.lastBackupEpochMillis)
            }
            if (config.lastBackupFileName != null) {
                putString(KEY_LAST_BACKUP_FILE, config.lastBackupFileName)
            }
        }
    }

    fun markBackupSuccess(fileName: String, epochMillis: Long = System.currentTimeMillis()) {
        prefs.edit {
            putLong(KEY_LAST_BACKUP_MILLIS, epochMillis)
            putString(KEY_LAST_BACKUP_FILE, fileName)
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
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "haushaltsplaner_webdav_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val ENC_PREFIX = "enc:v1:"
    }
}
