package com.aperture.app.ui.screens.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.aperture.app.data.model.DownloadedItem
import com.aperture.app.data.repository.ActiveDownloadInfo
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Card
import com.aperture.app.ui.theme.Destructive
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted

@Composable
fun DownloadsScreen(
    onPlayDownload: (DownloadedItem) -> Unit,
    viewModel: DownloadsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Header
        Text(
            text = "Downloads",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Foreground,
            modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 16.dp)
        )

        if (state.downloads.isEmpty() && state.activeDownloads.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Filled.Download,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No downloads yet",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Foreground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Downloaded content will appear here\nfor offline playback",
                        fontSize = 14.sp,
                        color = Muted,
                        lineHeight = 20.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                // Active downloads section
                if (state.activeDownloads.isNotEmpty()) {
                    item {
                        Text(
                            text = "DOWNLOADING",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Muted,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp)
                        )
                    }

                    items(
                        items = state.activeDownloads.entries.toList(),
                        key = { "active_${it.key}" }
                    ) { (key, info) ->
                        ActiveDownloadRow(info = info)
                    }

                    if (state.downloads.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                // Completed downloads grouped by contentId
                val grouped = state.downloads.groupBy { it.contentId }
                val sortedKeys = grouped.keys.toList()

                items(
                    items = sortedKeys,
                    key = { "group_$it" }
                ) { contentId ->
                    val items = grouped[contentId] ?: return@items
                    val first = items.first()

                    if (first.type == "series" && items.size > 0) {
                        SeriesCard(
                            items = items.sortedWith(
                                compareBy({ it.seasonNumber ?: 0 }, { it.episodeNumber ?: 0 })
                            ),
                            onPlayEpisode = onPlayDownload,
                            onDeleteEpisode = { viewModel.deleteDownload(it) },
                            onDeleteAll = { viewModel.deleteAllForContent(contentId) }
                        )
                    } else {
                        MovieCard(
                            item = first,
                            onClick = { onPlayDownload(first) },
                            onDelete = { viewModel.deleteDownload(first) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveDownloadRow(info: ActiveDownloadInfo) {
    val displayTitle = buildString {
        append(info.title.ifEmpty { "Downloading..." })
        if (info.type == "series" && info.seasonNumber != null && info.episodeNumber != null) {
            append(" — S${info.seasonNumber} E${info.episodeNumber}")
            info.episodeTitle?.let { append(" $it") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayTitle,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "${(info.progress * 100).toInt()}%",
                fontSize = 13.sp,
                color = Accent,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Custom progress bar (no M3 dots)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(info.progress.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(Accent)
            )
        }
    }
}

@Composable
private fun SeriesCard(
    items: List<DownloadedItem>,
    onPlayEpisode: (DownloadedItem) -> Unit,
    onDeleteEpisode: (DownloadedItem) -> Unit,
    onDeleteAll: () -> Unit
) {
    val first = items.first()
    val totalSize = items.sumOf { it.fileSize }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Card)
    ) {
        // Series header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Poster
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Background)
            ) {
                AsyncImage(
                    model = first.posterUrl,
                    contentDescription = first.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = first.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${items.size} episode${if (items.size != 1) "s" else ""} · ${formatFileSize(totalSize)}",
                    fontSize = 13.sp,
                    color = Muted
                )
            }

            IconButton(onClick = onDeleteAll) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete all",
                    tint = Destructive,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Episode list
        items.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(
                    color = Border,
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlayEpisode(item) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = Accent,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "S${item.seasonNumber} E${item.episodeNumber}" +
                                (item.episodeTitle?.let { " — $it" } ?: ""),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatFileSize(item.fileSize),
                        fontSize = 12.sp,
                        color = Muted
                    )
                }

                IconButton(onClick = { onDeleteEpisode(item) }) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = Destructive,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MovieCard(
    item: DownloadedItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Poster thumbnail
        Box(
            modifier = Modifier
                .width(80.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(Card)
        ) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.3f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = Foreground,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = formatFileSize(item.fileSize),
                fontSize = 12.sp,
                color = Muted
            )

            item.subtitles?.let { subs ->
                if (subs.isNotEmpty()) {
                    Text(
                        text = "Subtitles: ${subs.joinToString(", ") { it.language.uppercase() }}",
                        fontSize = 11.sp,
                        color = Muted
                    )
                }
            }
        }

        IconButton(onClick = onDelete) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "Delete",
                tint = Destructive,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_073_741_824 -> String.format("%.1f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576.0)
        bytes >= 1_024 -> String.format("%.1f KB", bytes / 1_024.0)
        else -> "$bytes B"
    }
}
