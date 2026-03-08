package com.aperture.app.service

data class VttCue(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val text: String
)

class VttParser {

    fun parse(vttContent: String): List<VttCue> {
        val cues = mutableListOf<VttCue>()
        val lines = vttContent.lines()
        var i = 0

        // Skip BOM and WEBVTT header
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("WEBVTT") || line.isEmpty() || line.startsWith("NOTE")) {
                i++
                // Skip NOTE blocks
                if (line.startsWith("NOTE")) {
                    while (i < lines.size && lines[i].trim().isNotEmpty()) {
                        i++
                    }
                }
                continue
            }
            break
        }

        while (i < lines.size) {
            val line = lines[i].trim()

            // Skip empty lines
            if (line.isEmpty()) {
                i++
                continue
            }

            // Check if this line is a timing line (contains "-->")
            var timingLine: String? = null

            if (line.contains("-->")) {
                timingLine = line
            } else {
                // This might be a cue identifier, check next line for timing
                if (i + 1 < lines.size && lines[i + 1].contains("-->")) {
                    i++
                    timingLine = lines[i].trim()
                } else {
                    i++
                    continue
                }
            }

            if (timingLine != null) {
                val timeParts = timingLine.split("-->")
                if (timeParts.size == 2) {
                    val startMs = parseTimestamp(timeParts[0].trim().split(" ").first())
                    val endMs = parseTimestamp(timeParts[1].trim().split(" ").first())

                    // Collect text lines
                    i++
                    val textLines = mutableListOf<String>()
                    while (i < lines.size && lines[i].trim().isNotEmpty()) {
                        textLines.add(stripTags(lines[i].trim()))
                        i++
                    }

                    if (startMs >= 0 && endMs >= 0 && textLines.isNotEmpty()) {
                        cues.add(VttCue(startMs, endMs, textLines.joinToString("\n")))
                    }
                } else {
                    i++
                }
            } else {
                i++
            }
        }

        return cues.sortedBy { it.startTimeMs }
    }

    private fun parseTimestamp(timestamp: String): Long {
        return try {
            val cleaned = timestamp.replace(",", ".")
            val parts = cleaned.split(":")

            when (parts.size) {
                3 -> {
                    val hours = parts[0].toLong()
                    val minutes = parts[1].toLong()
                    val secParts = parts[2].split(".")
                    val seconds = secParts[0].toLong()
                    val millis = if (secParts.size > 1) {
                        secParts[1].padEnd(3, '0').take(3).toLong()
                    } else 0L
                    hours * 3600000 + minutes * 60000 + seconds * 1000 + millis
                }
                2 -> {
                    val minutes = parts[0].toLong()
                    val secParts = parts[1].split(".")
                    val seconds = secParts[0].toLong()
                    val millis = if (secParts.size > 1) {
                        secParts[1].padEnd(3, '0').take(3).toLong()
                    } else 0L
                    minutes * 60000 + seconds * 1000 + millis
                }
                else -> -1L
            }
        } catch (e: Exception) {
            -1L
        }
    }

    private fun stripTags(text: String): String {
        return text.replace(Regex("<[^>]+>"), "")
    }

    fun findActiveCue(cues: List<VttCue>, positionMs: Long): VttCue? {
        if (cues.isEmpty()) return null

        // Binary search for the cue
        var low = 0
        var high = cues.size - 1
        var result: VttCue? = null

        while (low <= high) {
            val mid = (low + high) / 2
            val cue = cues[mid]

            when {
                positionMs < cue.startTimeMs -> high = mid - 1
                positionMs > cue.endTimeMs -> low = mid + 1
                else -> {
                    result = cue
                    break
                }
            }
        }

        return result
    }
}
