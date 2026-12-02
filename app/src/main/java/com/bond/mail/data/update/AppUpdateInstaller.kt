package com.bond.mail.data.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings

/** Persistent system download with progress for the in-app update prompt. */
class AppUpdateInstaller(private val context: Context) {
    private val manager = context.getSystemService(DownloadManager::class.java)
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun start(update: AppUpdateInfo): Boolean {
        if (!update.downloadUrl.substringBefore('?').endsWith(".apk", ignoreCase = true)) return false
        cancel()
        val fileName = "BondMail-v${update.version}-${System.currentTimeMillis()}.apk"
        val request = DownloadManager.Request(Uri.parse(update.downloadUrl))
            .setTitle("BondMail v${update.version}")
            .setDescription("Downloading update")
            .setMimeType(APK_MIME_TYPE)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                } else {
                    setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
                }
            }
        val id = runCatching { manager.enqueue(request) }.getOrNull() ?: return false
        preferences.edit()
            .putLong(KEY_DOWNLOAD_ID, id)
            .putString(KEY_VERSION, update.version)
            .remove(KEY_PERMISSION_REQUESTED)
            .apply()
        return true
    }

    data class DownloadSnapshot(
        val status: DownloadStatus = DownloadStatus.NONE,
        val progress: Int? = null,
    )

    enum class DownloadStatus { NONE, DOWNLOADING, READY, FAILED }

    fun snapshot(version: String): DownloadSnapshot {
        if (preferences.getString(KEY_VERSION, null) != version) return DownloadSnapshot()
        val id = preferences.getLong(KEY_DOWNLOAD_ID, -1L)
        if (id < 0) return DownloadSnapshot()
        return runCatching {
            manager.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                if (!cursor.moveToFirst()) return@use DownloadSnapshot(DownloadStatus.FAILED)
                val received = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                val percent = if (total > 0) ((received.coerceAtLeast(0) * 100 / total).coerceIn(0, 100)).toInt() else null
                when (cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                    DownloadManager.STATUS_SUCCESSFUL -> DownloadSnapshot(DownloadStatus.READY, 100)
                    DownloadManager.STATUS_FAILED -> DownloadSnapshot(DownloadStatus.FAILED)
                    else -> DownloadSnapshot(DownloadStatus.DOWNLOADING, percent)
                }
            } ?: DownloadSnapshot(DownloadStatus.FAILED)
        }.getOrElse { DownloadSnapshot(DownloadStatus.FAILED) }
    }

    fun cancel() {
        val id = preferences.getLong(KEY_DOWNLOAD_ID, -1L)
        if (id >= 0) runCatching { manager.remove(id) }
        clear()
    }

    /** Only auto-resume an install explicitly requested before visiting system permission settings. */
    fun resumePermissionRequest(): InstallState {
        if (!preferences.getBoolean(KEY_PERMISSION_REQUESTED, false)) return InstallState.NONE
        if (!context.packageManager.canRequestPackageInstalls()) {
            preferences.edit().remove(KEY_PERMISSION_REQUESTED).apply()
            return InstallState.PERMISSION_REQUIRED
        }
        return installIfReady()
    }

    fun installIfReady(): InstallState {
        val id = preferences.getLong(KEY_DOWNLOAD_ID, -1L).takeIf { it >= 0L }
            ?: return InstallState.NONE
        manager.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
            if (!cursor.moveToFirst()) return InstallState.FAILED
            return when (cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                DownloadManager.STATUS_SUCCESSFUL -> installDownloaded(id)
                DownloadManager.STATUS_FAILED -> {
                    clear()
                    InstallState.FAILED
                }
                else -> InstallState.PENDING
            }
        }
        return InstallState.PENDING
    }

    private fun installDownloaded(id: Long): InstallState {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            if (!preferences.getBoolean(KEY_PERMISSION_REQUESTED, false)) {
                preferences.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply()
                val opened = runCatching { context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                ) }.isSuccess
                if (!opened) {
                    preferences.edit().remove(KEY_PERMISSION_REQUESTED).apply()
                    return InstallState.FAILED
                }
            }
            return InstallState.PERMISSION_REQUIRED
        }
        val uri = manager.getUriForDownloadedFile(id) ?: return InstallState.PENDING
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(install)
            // Keep the downloaded APK available if the user backs out of the system installer.
            preferences.edit().remove(KEY_PERMISSION_REQUESTED).apply()
            InstallState.INSTALL_LAUNCHED
        }.getOrElse {
            preferences.edit().remove(KEY_PERMISSION_REQUESTED).apply()
            InstallState.FAILED
        }
    }

    private fun clear() {
        preferences.edit()
            .remove(KEY_DOWNLOAD_ID)
            .remove(KEY_VERSION)
            .remove(KEY_PERMISSION_REQUESTED)
            .apply()
    }

    enum class InstallState { NONE, PENDING, PERMISSION_REQUIRED, INSTALL_LAUNCHED, FAILED }

    private companion object {
        private const val PREFERENCES_NAME = "bond_mail_update_download"
        private const val KEY_DOWNLOAD_ID = "download_id"
        private const val KEY_VERSION = "version"
        private const val KEY_PERMISSION_REQUESTED = "permission_requested"
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
