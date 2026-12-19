package com.pomogranato.firetvfox

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Updater {

    private const val RELEASES_API =
        "https://api.github.com/repos/pomogranato/firetv-fox-flix/releases/latest"

    fun checkForUpdate(context: Context, currentVersion: String) {
        Thread {
            try {
                Log.i(TAG, "UPDATER_CHECK current=$currentVersion")
                val conn = URL(RELEASES_API).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                val code = conn.responseCode
                if (code == 404) {
                    Log.i(TAG, "UPDATER_RESULT no_release")
                    return@Thread
                }
                if (code != 200) {
                    Log.i(TAG, "UPDATER_ERROR http_$code")
                    return@Thread
                }
                val body = conn.inputStream.bufferedReader().readText()
                val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"")
                    .find(body)?.groupValues?.get(1)
                val apkUrl = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+?\\.apk)\"")
                    .find(body)?.groupValues?.get(1)
                if (tag == null || apkUrl == null) {
                    Log.i(TAG, "UPDATER_ERROR malformed_release_body")
                    return@Thread
                }
                val latest = tag.removePrefix("v")
                if (latest == currentVersion) {
                    Log.i(TAG, "UPDATER_RESULT up_to_date $currentVersion")
                } else {
                    Log.i(TAG, "UPDATER_RESULT update_available $latest")
                    downloadAndInstall(context, apkUrl, latest)
                }
            } catch (e: Exception) {
                Log.i(TAG, "UPDATER_ERROR ${e.javaClass.simpleName} ${e.message}")
            }
        }.start()
    }

    private fun downloadAndInstall(context: Context, apkUrl: String, version: String) {
        try {
            val file = File(context.cacheDir, "update-$version.apk")
            URL(apkUrl).openStream().use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Log.i(TAG, "UPDATER_INSTALL_PROMPTED $version")
        } catch (e: Exception) {
            Log.i(TAG, "UPDATER_ERROR download ${e.javaClass.simpleName} ${e.message}")
        }
    }
}
