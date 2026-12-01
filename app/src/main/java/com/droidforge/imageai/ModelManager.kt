package com.droidforge.imageai

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File

object ModelManager {
    const val FILE_NAME = "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"
    const val MODEL_SIZE_LABEL = "প্রায় 1.12 GB"
    private const val MODEL_URL =
        "https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/resolve/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"

    fun modelFile(context: Context): File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "models/$FILE_NAME")

    fun isDownloaded(context: Context): Boolean =
        modelFile(context).let { it.exists() && it.length() > 100_000_000L }

    fun startDownload(context: Context): Long {
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "models").mkdirs()
        val request = DownloadManager.Request(Uri.parse(MODEL_URL))
            .setTitle("Qwen2.5-Coder 1.5B")
            .setDescription("Downloading offline coding model ($MODEL_SIZE_LABEL)")
            .setMimeType("application/octet-stream")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "models/$FILE_NAME")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request)
    }

    data class Progress(val downloaded: Long, val total: Long, val status: Int, val reason: Int) {
        val percent: Int get() = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 100) else 0
    }

    fun query(context: Context, id: Long): Progress? {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
            if (!cursor.moveToFirst()) return null
            fun col(name: String) = cursor.getColumnIndex(name).let { if (it >= 0) cursor.getLong(it) else 0L }
            return Progress(
                downloaded = col(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                total = col(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
                status = col(DownloadManager.COLUMN_STATUS).toInt(),
                reason = col(DownloadManager.COLUMN_REASON).toInt()
            )
        }
    }
}
