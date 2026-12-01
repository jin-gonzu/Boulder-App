package com.boulderapp.update

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private const val TAG = "UpdateManager"
private const val RELEASES_BASE = "https://github.com/jin-gonzu/Boulder-App/releases"
private const val VERSION_JSON_URL = "$RELEASES_BASE/latest/download/version.json"
private const val UPDATE_FILE_NAME = "boulder-update.apk"

/**
 * Self-Update gegen GitHub Releases: checkt beim Start version.json,
 * lädt die APK per DownloadManager, verifiziert die SHA256-Prüfsumme
 * und startet den Paketinstaller.
 */
class UpdateManager(
    private val context: Context,
    private val scope: CoroutineScope
) {

    data class VersionInfo(
        val tag: String,
        val versionName: String,
        val versionCode: Long,
        val sha256: String,
        val apkName: String
    ) {
        val apkUrl: String
            get() = "$RELEASES_BASE/latest/download/$apkName"
    }

    sealed interface UiState {
        data object Idle : UiState
        data object Checking : UiState
        data class Available(val info: VersionInfo) : UiState
        data class Downloading(val info: VersionInfo, val progress: Int) : UiState
        data class ReadyToInstall(val info: VersionInfo, val file: File) : UiState
        data class Error(val message: String) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Idle)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var downloadId: Long = -1
    private var downloadReceiver: BroadcastReceiver? = null
    private var pendingInstall: File? = null

    fun dismiss() {
        _state.value = UiState.Idle
    }

    suspend fun checkForUpdate() {
        val current = _state.value
        if (current is UiState.Downloading || current is UiState.ReadyToInstall) return
        _state.value = UiState.Checking
        try {
            val info = withContext(Dispatchers.IO) { fetchLatestVersion() }
            val installed = currentVersionCode()
            Log.d(TAG, "check: latest=${info.tag} (${info.versionCode}), installed=$installed")
            _state.value = if (info.versionCode > installed) {
                UiState.Available(info)
            } else {
                UiState.Idle
            }
        } catch (e: Exception) {
            Log.e(TAG, "check failed", e)
            _state.value = UiState.Error("Update-Check fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun fetchLatestVersion(): VersionInfo {
        val conn = URL(VERSION_JSON_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        val code = conn.responseCode
        if (code != HttpURLConnection.HTTP_OK) {
            throw IOException("HTTP $code für $VERSION_JSON_URL")
        }
        val json = JSONObject(conn.inputStream.bufferedReader().readText())
        return VersionInfo(
            tag = json.getString("tag"),
            versionName = json.getString("versionName"),
            versionCode = json.getLong("versionCode"),
            sha256 = json.getString("sha256"),
            apkName = json.getString("apk")
        )
    }

    private fun currentVersionCode(): Long {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0)).longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0).versionCode.toLong()
        }
    }

    fun startDownload(info: VersionInfo) {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (dir == null) {
            _state.value = UiState.Error("Kein Speicher verfügbar.")
            return
        }
        dir.mkdirs()
        val file = File(dir, UPDATE_FILE_NAME)
        if (file.exists()) file.delete()

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(info.apkUrl))
            .setTitle("Boulder-App Update")
            .setDescription("Version ${info.versionName}")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, UPDATE_FILE_NAME)

        downloadId = dm.enqueue(request)
        _state.value = UiState.Downloading(info, -1)
        pollProgress(dm)
        registerCompletionReceiver(dm, info, file)
    }

    private fun pollProgress(dm: DownloadManager) {
        scope.launch {
            while (_state.value is UiState.Downloading) {
                val query = DownloadManager.Query().setFilterById(downloadId)
                dm.query(query).use { cursor ->
                    if (cursor.moveToFirst()) {
                        val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        val done = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        if (total > 0) {
                            val current = _state.value
                            if (current is UiState.Downloading) {
                                _state.value = current.copy(progress = (done * 100 / total).toInt())
                            }
                        }
                    }
                }
                delay(500)
            }
        }
    }

    private fun registerCompletionReceiver(dm: DownloadManager, info: VersionInfo, file: File) {
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != downloadId) return
                unregisterReceiver(this)
                val query = DownloadManager.Query().setFilterById(downloadId)
                dm.query(query).use { cursor ->
                    if (!cursor.moveToFirst() ||
                        cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) != DownloadManager.STATUS_SUCCESSFUL
                    ) {
                        file.delete()
                        _state.value = UiState.Error("Download fehlgeschlagen.")
                        return
                    }
                }
                scope.launch(Dispatchers.IO) {
                    val ok = runCatching { sha256(file) == info.sha256 }.getOrDefault(false)
                    withContext(Dispatchers.Main) {
                        if (ok) {
                            _state.value = UiState.ReadyToInstall(info, file)
                        } else {
                            file.delete()
                            _state.value = UiState.Error("Prüfsumme stimmt nicht überein — Datei verworfen.")
                        }
                    }
                }
            }
        }
        downloadReceiver = receiver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
    }

    private fun unregisterReceiver(receiver: BroadcastReceiver) {
        runCatching { context.unregisterReceiver(receiver) }
        downloadReceiver = null
    }

    fun install(file: File) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            pendingInstall = file
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
        pendingInstall = null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    // Nach Rückkehr aus den Einstellungen: Erlaubnis erteilt -> Installation anstoßen
    fun tryInstallPending() {
        val file = pendingInstall
        if (file != null && file.exists() && context.packageManager.canRequestPackageInstalls()) {
            install(file)
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
