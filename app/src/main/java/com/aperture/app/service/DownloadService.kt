package com.aperture.app.service

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aperture.app.ApertureApp
import com.aperture.app.data.api.TokenManager
import com.aperture.app.data.model.DownloadedItem
import com.aperture.app.data.model.LocalSubtitle
import com.aperture.app.data.model.SubtitleTrack
import com.aperture.app.data.repository.DownloadRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class DownloadService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val EXTRA_STREAM_URL = "stream_url"
        private const val EXTRA_CONTENT_ID = "content_id"
        private const val EXTRA_TYPE = "type"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_POSTER_URL = "poster_url"
        private const val EXTRA_BACKDROP_URL = "backdrop_url"
        private const val EXTRA_SEASON_NUMBER = "season_number"
        private const val EXTRA_EPISODE_NUMBER = "episode_number"
        private const val EXTRA_EPISODE_TITLE = "episode_title"
        private const val EXTRA_SUBTITLE_URLS = "subtitle_urls"
        private const val EXTRA_SUBTITLE_LANGUAGES = "subtitle_languages"

        private val activeCalls = java.util.concurrent.ConcurrentHashMap<String, okhttp3.Call>()

        fun cancelDownload(context: Context, downloadKey: String) {
            activeCalls[downloadKey]?.cancel()
            activeCalls.remove(downloadKey)
            val repo = DownloadRepository.getInstance(context)
            repo.removeActiveDownload(downloadKey)
        }

        fun startDownload(
            context: Context,
            streamUrl: String,
            contentId: String,
            type: String,
            title: String,
            posterUrl: String?,
            backdropUrl: String?,
            seasonNumber: Int? = null,
            episodeNumber: Int? = null,
            episodeTitle: String? = null,
            subtitles: List<SubtitleTrack>? = null
        ) {
            val intent = Intent(context, DownloadService::class.java).apply {
                putExtra(EXTRA_STREAM_URL, streamUrl)
                putExtra(EXTRA_CONTENT_ID, contentId)
                putExtra(EXTRA_TYPE, type)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_POSTER_URL, posterUrl)
                putExtra(EXTRA_BACKDROP_URL, backdropUrl)
                seasonNumber?.let { putExtra(EXTRA_SEASON_NUMBER, it) }
                episodeNumber?.let { putExtra(EXTRA_EPISODE_NUMBER, it) }
                episodeTitle?.let { putExtra(EXTRA_EPISODE_TITLE, it) }
                subtitles?.let {
                    putStringArrayListExtra(
                        EXTRA_SUBTITLE_URLS,
                        ArrayList(it.map { s -> s.url })
                    )
                    putStringArrayListExtra(
                        EXTRA_SUBTITLE_LANGUAGES,
                        ArrayList(it.map { s -> s.language })
                    )
                }
            }
            context.startForegroundService(intent)
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val client = OkHttpClient()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        android.util.Log.d("DownloadDebug", "onStartCommand called")
        val notification = createNotification("Preparing download...")
        try {
            startForeground(NOTIFICATION_ID, notification)
            android.util.Log.d("DownloadDebug", "startForeground succeeded")
        } catch (e: Exception) {
            android.util.Log.e("DownloadDebug", "startForeground FAILED", e)
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent == null) {
            android.util.Log.e("DownloadDebug", "intent is null")
            stopSelf()
            return START_NOT_STICKY
        }

        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL) ?: run {
            android.util.Log.e("DownloadDebug", "no stream URL in intent")
            stopSelf(); return START_NOT_STICKY
        }
        val contentId = intent.getStringExtra(EXTRA_CONTENT_ID) ?: run {
            stopSelf(); return START_NOT_STICKY
        }
        val type = intent.getStringExtra(EXTRA_TYPE) ?: "movie"
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Unknown"
        val posterUrl = intent.getStringExtra(EXTRA_POSTER_URL)
        val backdropUrl = intent.getStringExtra(EXTRA_BACKDROP_URL)
        val seasonNumber = if (intent.hasExtra(EXTRA_SEASON_NUMBER)) {
            intent.getIntExtra(EXTRA_SEASON_NUMBER, 0)
        } else null
        val episodeNumber = if (intent.hasExtra(EXTRA_EPISODE_NUMBER)) {
            intent.getIntExtra(EXTRA_EPISODE_NUMBER, 0)
        } else null
        val episodeTitle = intent.getStringExtra(EXTRA_EPISODE_TITLE)
        val subtitleUrls = intent.getStringArrayListExtra(EXTRA_SUBTITLE_URLS)
        val subtitleLanguages = intent.getStringArrayListExtra(EXTRA_SUBTITLE_LANGUAGES)

        val downloadKey = buildDownloadKey(contentId, seasonNumber, episodeNumber)

        android.util.Log.d("DownloadDebug", "Downloading: $streamUrl, key=$downloadKey")

        scope.launch {
            val downloadRepo = DownloadRepository.getInstance(applicationContext)
            val tokenManager = TokenManager.getInstance(applicationContext)

            val downloadsDir = downloadRepo.getDownloadsDir()
            val fileName = buildFileName(contentId, seasonNumber, episodeNumber)
            val outputFile = File(downloadsDir, fileName)

            try {
                downloadRepo.updateDownloadProgress(
                    key = downloadKey,
                    progress = 0f,
                    title = title,
                    type = type,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    episodeTitle = episodeTitle
                )
                android.util.Log.d("DownloadDebug", "Starting HTTP request...")

                // Download the video file
                val requestBuilder = Request.Builder().url(streamUrl)
                // Presigned R2 URLs are self-authenticating — don't add extra headers
                val request = requestBuilder.build()
                val call = client.newCall(request)
                activeCalls[downloadKey] = call
                val response = call.execute()

                android.util.Log.d("DownloadDebug", "HTTP response: ${response.code} for URL: $streamUrl")
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string()
                    android.util.Log.e("DownloadDebug", "HTTP failed: ${response.code} ${response.message} body: $errorBody")
                    downloadRepo.removeActiveDownload(downloadKey)
                    stopSelf()
                    return@launch
                }

                val body = response.body ?: run {
                    android.util.Log.e("DownloadDebug", "Response body is null")
                    downloadRepo.removeActiveDownload(downloadKey)
                    stopSelf()
                    return@launch
                }
                android.util.Log.d("DownloadDebug", "Content length: ${body.contentLength()}")

                val contentLength = body.contentLength()
                var bytesDownloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(outputFile).use { output ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int

                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            bytesDownloaded += bytesRead

                            if (contentLength > 0) {
                                val progress = bytesDownloaded.toFloat() / contentLength
                                downloadRepo.updateDownloadProgress(downloadKey, progress)

                                val percent = (progress * 100).toInt()
                                updateNotification("Downloading $title... $percent%")
                            }
                        }
                    }
                }

                // Download subtitles
                val localSubtitles = mutableListOf<LocalSubtitle>()
                if (subtitleUrls != null && subtitleLanguages != null) {
                    for (i in subtitleUrls.indices) {
                        try {
                            val subFileName = "${fileName.removeSuffix(".mp4")}_${subtitleLanguages[i]}.vtt"
                            val subFile = File(downloadsDir, subFileName)

                            val subRequest = Request.Builder().url(subtitleUrls[i]).build()
                            val subResponse = client.newCall(subRequest).execute()
                            val subBody = subResponse.body?.string()

                            if (subBody != null) {
                                subFile.writeText(subBody)
                                localSubtitles.add(
                                    LocalSubtitle(
                                        language = subtitleLanguages[i],
                                        filePath = subFile.absolutePath
                                    )
                                )
                            }
                        } catch (_: Exception) {
                            // Skip this subtitle
                        }
                    }
                }

                // Save to download repository
                val downloadedItem = DownloadedItem(
                    contentId = contentId,
                    type = type,
                    title = title,
                    posterUrl = posterUrl,
                    backdropUrl = backdropUrl,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    episodeTitle = episodeTitle,
                    filePath = outputFile.absolutePath,
                    fileSize = outputFile.length(),
                    subtitles = localSubtitles.ifEmpty { null }
                )

                activeCalls.remove(downloadKey)
                downloadRepo.addDownload(downloadedItem)
                downloadRepo.removeActiveDownload(downloadKey)
                updateNotification("$title download complete")

            } catch (e: Exception) {
                activeCalls.remove(downloadKey)
                android.util.Log.e("DownloadDebug", "Download exception", e)
                // Delete partial file on cancel/failure
                try { outputFile.delete() } catch (_: Exception) {}
                downloadRepo.removeActiveDownload(downloadKey)
                if (e is java.io.IOException && e.message?.contains("Canceled") == true) {
                    updateNotification("Download cancelled")
                } else {
                    updateNotification("Download failed: ${e.message}")
                }
            } finally {
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private fun buildDownloadKey(
        contentId: String,
        season: Int?,
        episode: Int?
    ): String {
        return if (season != null && episode != null) {
            "${contentId}_s${season}e${episode}"
        } else {
            contentId
        }
    }

    private fun buildFileName(
        contentId: String,
        season: Int?,
        episode: Int?
    ): String {
        return if (season != null && episode != null) {
            "${contentId}_s${season}e${episode}.mp4"
        } else {
            "${contentId}.mp4"
        }
    }

    private fun createNotification(text: String): Notification {
        return NotificationCompat.Builder(this, ApertureApp.DOWNLOAD_CHANNEL_ID)
            .setContentTitle("Aperture")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val notification = createNotification(text)
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
