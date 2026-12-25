package com.example.vault

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

@Immutable
data class VaultSettings(
    val isPinConfigured: Boolean = false,
    val hideSettingsIcon: Boolean = true,
    val blockScreenshots: Boolean = false,
    val autoLockOnExit: Boolean = true,
    val clearHistoryOnLock: Boolean = false,
)

@Immutable
data class VaultNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class VaultPhoto(
    val id: String,
    val filePath: String,
    val addedAtMillis: Long,
)

@Immutable
data class VaultAppEntry(
    val packageName: String,
    val label: String,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

object PinHasher {
    private const val SALT_BYTES = 16

    fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(pin.toByteArray(Charsets.UTF_8))
        return digest.digest()
    }

    fun verify(pin: String, expectedHash: ByteArray, salt: ByteArray): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val actual = hashPin(pin, salt)
        return MessageDigest.isEqual(actual, expectedHash)
    }

    fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    fun decode(encoded: String): ByteArray? = try {
        Base64.decode(encoded, Base64.NO_WRAP)
    } catch (_: IllegalArgumentException) {
        null
    }
}

class VaultStorage(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val notesFile: File get() = File(context.filesDir, NOTES_FILE_NAME)
    private val appsFile: File get() = File(context.filesDir, APPS_FILE_NAME)
    private val photosDir: File
        get() = File(context.filesDir, PHOTOS_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun loadSettings(): VaultSettings {
        val configured = prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)
        return VaultSettings(
            isPinConfigured = configured,
            hideSettingsIcon = prefs.getBoolean(KEY_HIDE_ICON, true),
            blockScreenshots = prefs.getBoolean(KEY_BLOCK_SCREENSHOTS, false),
            autoLockOnExit = prefs.getBoolean(KEY_AUTO_LOCK, true),
            clearHistoryOnLock = prefs.getBoolean(KEY_CLEAR_HISTORY_ON_LOCK, false),
        )
    }

    fun savePin(pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be exactly 4 digits" }
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, PinHasher.encode(salt))
            .putString(KEY_PIN_HASH, PinHasher.encode(hash))
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val saltStr = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashStr = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = PinHasher.decode(saltStr) ?: return false
        val expectedHash = PinHasher.decode(hashStr) ?: return false
        return PinHasher.verify(pin, expectedHash, salt)
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_HIDE_ICON, false)
            .apply()
    }

    fun updateHideSettingsIcon(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_ICON, hide).apply()
    }

    fun updateBlockScreenshots(block: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_SCREENSHOTS, block).apply()
    }

    fun updateAutoLockOnExit(autoLock: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_LOCK, autoLock).apply()
    }

    fun updateClearHistoryOnLock(clear: Boolean) {
        prefs.edit().putBoolean(KEY_CLEAR_HISTORY_ON_LOCK, clear).apply()
    }

    fun loadNotes(): List<VaultNote> {
        val file = notesFile
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        VaultNote(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            title = obj.optString("title", ""),
                            body = obj.optString("body", ""),
                            updatedAtMillis = obj.optLong("updatedAt", 0L),
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveNotes(notes: List<VaultNote>) {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("body", note.body)
                    put("updatedAt", note.updatedAtMillis)
                }
            )
        }
        notesFile.writeText(array.toString())
    }

    fun loadPhotos(): List<VaultPhoto> {
        val files = photosDir.listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && it.length() > 0L }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                VaultPhoto(
                    id = file.nameWithoutExtension,
                    filePath = file.absolutePath,
                    addedAtMillis = file.lastModified(),
                )
            }
    }

    fun importPhotoFromUri(uri: Uri): VaultPhoto? {
        return try {
            val id = UUID.randomUUID().toString()
            val target = File(photosDir, "$id.img")
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false
            if (!copied || !target.exists() || target.length() == 0L) {
                target.delete()
                return null
            }
            VaultPhoto(
                id = id,
                filePath = target.absolutePath,
                addedAtMillis = target.lastModified(),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun deletePhoto(photo: VaultPhoto): Boolean {
        val file = File(photo.filePath)
        val canonicalPhotosDir = photosDir.canonicalFile
        val canonicalTarget = try {
            file.canonicalFile
        } catch (_: Exception) {
            return false
        }
        // Only allow deleting files strictly inside our private photosDir
        if (!canonicalTarget.path.startsWith(canonicalPhotosDir.path + File.separator)) {
            return false
        }
        return if (canonicalTarget.exists()) canonicalTarget.delete() else false
    }

    fun loadApps(): List<VaultAppEntry> {
        val file = appsFile
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName", "")
                    if (pkg.isBlank()) continue
                    add(
                        VaultAppEntry(
                            packageName = pkg,
                            label = obj.optString("label", pkg),
                            addedAtMillis = obj.optLong("addedAt", 0L),
                        )
                    )
                }
            }.sortedBy { it.label.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveApps(apps: List<VaultAppEntry>) {
        val array = JSONArray()
        apps.forEach { app ->
            array.put(
                JSONObject().apply {
                    put("packageName", app.packageName)
                    put("label", app.label)
                    put("addedAt", app.addedAtMillis)
                }
            )
        }
        appsFile.writeText(array.toString())
    }

    fun calculateVaultStorageBytes(): Long {
        var total = 0L
        if (notesFile.exists()) total += notesFile.length()
        if (appsFile.exists()) total += appsFile.length()
        val photoFiles = photosDir.listFiles() ?: emptyArray()
        for (f in photoFiles) {
            if (f.isFile) total += f.length()
        }
        return total
    }

    fun loadInstalledLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        val myPkg = context.packageName
        return resolveInfos
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == myPkg) return@mapNotNull null
                val label = ri.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    companion object {
        private const val PREFS_NAME = "calc_vault_prefs"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_HIDE_ICON = "hide_settings_icon"
        private const val KEY_BLOCK_SCREENSHOTS = "block_screenshots_v2"
        private const val KEY_AUTO_LOCK = "auto_lock_on_exit"
        private const val KEY_CLEAR_HISTORY_ON_LOCK = "clear_history_on_lock"
        private const val NOTES_FILE_NAME = "vault_notes.json"
        private const val APPS_FILE_NAME = "vault_apps.json"
        private const val PHOTOS_DIR_NAME = "vault_photos"
    }
}
