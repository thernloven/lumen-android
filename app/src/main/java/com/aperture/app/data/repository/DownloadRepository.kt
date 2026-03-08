package com.aperture.app.data.repository

import android.content.Context
import com.aperture.app.data.model.DownloadedItem
import com.aperture.app.data.model.LocalSubtitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class ActiveDownloadInfo(
    val progress: Float,
    val title: String,
    val type: String,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String? = null
)

class DownloadRepository(private val context: Context) {

    companion object {
        private const val DOWNLOADS_FILE = "downloads.json"

        @Volatile
        private var instance: DownloadRepository? = null

        fun getInstance(context: Context): DownloadRepository {
            return instance ?: synchronized(this) {
                instance ?: DownloadRepository(context.applicationContext).also { instance = it }
            }
        }
    }

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val _downloads = MutableStateFlow<List<DownloadedItem>>(emptyList())
    val downloads: StateFlow<List<DownloadedItem>> = _downloads.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Map<String, ActiveDownloadInfo>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, ActiveDownloadInfo>> = _activeDownloads.asStateFlow()

    init {
        loadDownloads()
    }

    private fun getDownloadsFile(): File {
        return File(context.filesDir, DOWNLOADS_FILE)
    }

    fun getDownloadsDir(): File {
        val dir = File(context.getExternalFilesDir(null), "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun loadDownloads() {
        try {
            val file = getDownloadsFile()
            if (file.exists()) {
                val content = file.readText()
                _downloads.value = json.decodeFromString(content)
            }
        } catch (e: Exception) {
            _downloads.value = emptyList()
        }
    }

    private suspend fun saveDownloads() {
        withContext(Dispatchers.IO) {
            try {
                val file = getDownloadsFile()
                file.writeText(json.encodeToString(_downloads.value))
            } catch (_: Exception) {
                // Silently fail
            }
        }
    }

    suspend fun addDownload(item: DownloadedItem) {
        val current = _downloads.value.toMutableList()
        val existingIndex = current.indexOfFirst {
            it.contentId == item.contentId &&
                    it.seasonNumber == item.seasonNumber &&
                    it.episodeNumber == item.episodeNumber
        }
        if (existingIndex >= 0) {
            current[existingIndex] = item
        } else {
            current.add(item)
        }
        _downloads.value = current
        saveDownloads()
    }

    suspend fun removeDownload(
        contentId: String,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ) {
        val current = _downloads.value.toMutableList()
        val index = current.indexOfFirst {
            it.contentId == contentId &&
                    it.seasonNumber == seasonNumber &&
                    it.episodeNumber == episodeNumber
        }
        if (index >= 0) {
            val item = current[index]
            // Delete the video file
            try {
                File(item.filePath).delete()
            } catch (_: Exception) {}
            // Delete subtitle files
            item.subtitles?.forEach { sub ->
                try {
                    File(sub.filePath).delete()
                } catch (_: Exception) {}
            }
            current.removeAt(index)
            _downloads.value = current
            saveDownloads()
        }
    }

    fun getDownloadedItem(
        contentId: String,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ): DownloadedItem? {
        return _downloads.value.find {
            it.contentId == contentId &&
                    it.seasonNumber == seasonNumber &&
                    it.episodeNumber == episodeNumber
        }
    }

    fun isDownloaded(
        contentId: String,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ): Boolean {
        return getDownloadedItem(contentId, seasonNumber, episodeNumber) != null
    }

    fun updateDownloadProgress(
        key: String,
        progress: Float,
        title: String = "",
        type: String = "movie",
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
        episodeTitle: String? = null
    ) {
        val current = _activeDownloads.value.toMutableMap()
        val existing = current[key]
        current[key] = ActiveDownloadInfo(
            progress = progress,
            title = if (title.isNotEmpty()) title else existing?.title ?: "",
            type = if (title.isNotEmpty()) type else existing?.type ?: "movie",
            seasonNumber = seasonNumber ?: existing?.seasonNumber,
            episodeNumber = episodeNumber ?: existing?.episodeNumber,
            episodeTitle = episodeTitle ?: existing?.episodeTitle
        )
        _activeDownloads.value = current
    }

    fun removeActiveDownload(key: String) {
        val current = _activeDownloads.value.toMutableMap()
        current.remove(key)
        _activeDownloads.value = current
    }

    fun getSubtitlesForDownload(item: DownloadedItem): List<LocalSubtitle> {
        return item.subtitles ?: emptyList()
    }
}
