package com.aperture.app.service

import com.aperture.app.data.model.SubtitleTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class SubtitleManager {

    private val client = OkHttpClient()
    private val parser = VttParser()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val loadedTracks = mutableMapOf<String, List<VttCue>>()
    private var activeLanguage: String? = null

    suspend fun loadTrack(track: SubtitleTrack) {
        if (loadedTracks.containsKey(track.language)) return

        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder().url(track.url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: return@withContext
                val cues = parser.parse(body)
                loadedTracks[track.language] = cues
            } catch (_: Exception) {
                // Failed to load subtitle track
            }
        }
    }

    suspend fun loadFromFile(language: String, filePath: String) {
        withContext(Dispatchers.IO) {
            try {
                val content = File(filePath).readText()
                val cues = parser.parse(content)
                loadedTracks[language] = cues
            } catch (_: Exception) {
                // Failed to load local subtitle file
            }
        }
    }

    fun preloadTracks(tracks: List<SubtitleTrack>) {
        scope.launch {
            tracks.forEach { track ->
                try {
                    loadTrack(track)
                } catch (_: Exception) {}
            }
        }
    }

    fun setActiveLanguage(language: String?) {
        activeLanguage = language
    }

    fun getActiveLanguage(): String? = activeLanguage

    fun getAvailableLanguages(): List<String> = loadedTracks.keys.toList()

    fun getActiveCue(positionMs: Long): String? {
        val language = activeLanguage ?: return null
        val cues = loadedTracks[language] ?: return null
        return parser.findActiveCue(cues, positionMs)?.text
    }

    fun clear() {
        loadedTracks.clear()
        activeLanguage = null
    }
}
