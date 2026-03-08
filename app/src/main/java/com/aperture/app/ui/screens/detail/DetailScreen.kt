package com.aperture.app.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import android.content.Intent
import android.net.Uri
import com.aperture.app.data.model.CastMember
import com.aperture.app.data.model.Episode
import com.aperture.app.data.model.Video
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Card
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted

@Composable
fun DetailScreen(
    contentId: String,
    onBack: () -> Unit,
    onPlay: (String, Int?, Int?) -> Unit,
    viewModel: DetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val activeDownloads by viewModel.activeDownloads.collectAsState()
    val completedDownloads by viewModel.completedDownloads.collectAsState()
    val context = LocalContext.current

    // Pending download action after permission grant
    var pendingDownload by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingDownload?.invoke()
        }
        pendingDownload = null
    }

    fun startDownloadWithPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                action()
            } else {
                pendingDownload = action
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    LaunchedEffect(contentId) {
        viewModel.loadDetail(contentId)
    }

    // Refresh when returning from player
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDetail()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Accent)
            }
        } else if (state.detail != null) {
            val detail = state.detail!!

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Backdrop
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                ) {
                    AsyncImage(
                        model = detail.backdrop_url ?: detail.poster_url,
                        contentDescription = detail.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Background.copy(alpha = 0.3f),
                                        Background.copy(alpha = 0.6f),
                                        Background
                                    )
                                )
                            )
                    )

                    // Back button
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 40.dp, start = 8.dp)
                    ) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Foreground
                        )
                    }
                }

                // Content info
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = detail.title,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Foreground
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Meta info row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        var hasPrev = false
                        detail.year?.let {
                            Text(text = it.toString(), fontSize = 13.sp, color = Muted)
                            hasPrev = true
                        }
                        if (detail.type == "series" && detail.number_of_seasons != null) {
                            if (hasPrev) Text(text = "\u2022", fontSize = 13.sp, color = Muted)
                            Text(
                                text = "${detail.number_of_seasons} Season${if (detail.number_of_seasons > 1) "s" else ""}",
                                fontSize = 13.sp,
                                color = Muted
                            )
                            hasPrev = true
                        }
                        if (detail.type != "series") {
                            detail.runtime?.let {
                                if (hasPrev) Text(text = "\u2022", fontSize = 13.sp, color = Muted)
                                Icon(
                                    Icons.Filled.Schedule,
                                    contentDescription = "Runtime",
                                    tint = Muted,
                                    modifier = Modifier.size(14.dp)
                                )
                                val hours = it / 60
                                val mins = it % 60
                                Text(
                                    text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m",
                                    fontSize = 13.sp,
                                    color = Muted
                                )
                                hasPrev = true
                            }
                        }
                        detail.rating?.let {
                            if (hasPrev) Text(text = "\u2022", fontSize = 13.sp, color = Muted)
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = "Rating",
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = String.format("%.1f", it),
                                fontSize = 13.sp,
                                color = Color(0xFFFACC15),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Certification + Genre chips
                    val hasCert = !detail.certification.isNullOrEmpty()
                    val hasGenres = !detail.genres.isNullOrEmpty()
                    if (hasCert || hasGenres) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            detail.certification?.let { cert ->
                                if (cert.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Foreground.copy(alpha = 0.1f))
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = cert,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Foreground
                                        )
                                    }
                                }
                            }
                            detail.genres?.forEach { genre ->
                                Text(
                                    text = genre,
                                    fontSize = 11.sp,
                                    color = Muted
                                )
                            }
                        }
                    }

                    // Tagline
                    detail.tagline?.let { tagline ->
                        if (tagline.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tagline,
                                fontSize = 12.sp,
                                color = Muted,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Determine play button label and target
                    val playButtonLabel: String
                    val playSeason: Int?
                    val playEpisode: Int?

                    if (detail.type == "series") {
                        val allReady = detail.episodes
                            ?.filter { it.status == "ready" }
                            ?.sortedWith(compareBy({ it.season_number }, { it.episode_number }))
                            ?: emptyList()
                        // Find in-progress episode (started but < 90%)
                        val inProgress = allReady.firstOrNull {
                            val p = it.progress?.percent ?: 0.0
                            p > 0 && p < 90
                        }
                        if (inProgress != null) {
                            val remaining = ((inProgress.progress!!.duration - inProgress.progress.position) / 60).toInt()
                            val timeLeft = if (remaining >= 60) "${remaining / 60}h ${remaining % 60}m" else "${remaining}m"
                            playButtonLabel = "Resume S${inProgress.season_number}E${inProgress.episode_number} \u2022 ${timeLeft} left"
                            playSeason = inProgress.season_number
                            playEpisode = inProgress.episode_number
                        } else {
                            // Find first unwatched (0% or no progress)
                            val firstUnwatched = allReady.firstOrNull {
                                (it.progress?.percent ?: 0.0) < 90
                            }
                            val target = firstUnwatched ?: allReady.firstOrNull()
                            if (target != null) {
                                playButtonLabel = "Play S${target.season_number}E${target.episode_number}"
                                playSeason = target.season_number
                                playEpisode = target.episode_number
                            } else {
                                playButtonLabel = "Play"
                                playSeason = null
                                playEpisode = null
                            }
                        }
                    } else {
                        val mp = state.movieProgress
                        if (mp != null && mp.percent > 0 && mp.percent < 90) {
                            val remaining = (mp.duration - mp.position) / 60
                            val timeLeft = if (remaining >= 60) "${remaining / 60}h ${remaining % 60}m" else "${remaining}m"
                            playButtonLabel = "Resume \u2022 ${timeLeft} left"
                        } else {
                            playButtonLabel = "Play"
                        }
                        playSeason = null
                        playEpisode = null
                    }

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                if (detail.type == "series" && playSeason != null && playEpisode != null) {
                                    onPlay(contentId, playSeason, playEpisode)
                                } else {
                                    onPlay(contentId, null, null)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent,
                                contentColor = Foreground
                            )
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                playButtonLabel,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 14.sp
                            )
                        }

                        if (detail.type == "movie") {
                            val dlKey = viewModel.downloadKey(contentId)
                            val dlProgress = activeDownloads[dlKey]?.progress
                            val isDownloaded = completedDownloads.any { it.contentId == contentId && it.seasonNumber == null }

                            OutlinedButton(
                                onClick = {
                                    if (dlProgress != null) {
                                        viewModel.cancelDownload(dlKey)
                                    } else if (!isDownloaded) {
                                        startDownloadWithPermission { viewModel.downloadContent(contentId) }
                                    }
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                    brush = Brush.linearGradient(
                                        listOf(
                                            if (isDownloaded) Accent.copy(alpha = 0.3f)
                                            else if (dlProgress != null) Accent.copy(alpha = 0.3f)
                                            else Border,
                                            if (isDownloaded) Accent.copy(alpha = 0.3f)
                                            else if (dlProgress != null) Accent.copy(alpha = 0.3f)
                                            else Border
                                        )
                                    )
                                )
                            ) {
                                if (dlProgress != null) {
                                    Box(
                                        modifier = Modifier.size(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { dlProgress.coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxSize(),
                                            color = Accent,
                                            strokeWidth = 2.dp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(Accent, RoundedCornerShape(1.dp))
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "${(dlProgress * 100).toInt()}%",
                                        color = Accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                } else {
                                    Icon(
                                        if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                        contentDescription = "Download",
                                        tint = if (isDownloaded) Accent else Foreground,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    if (isDownloaded) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "Downloaded",
                                            color = Accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Overview
                    detail.overview?.let { overview ->
                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = overview,
                            fontSize = 14.sp,
                            color = Muted,
                            lineHeight = 22.sp,
                            maxLines = if (state.isOverviewExpanded) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { viewModel.toggleOverview() }
                        )
                    }

                }

                // Series: Season picker + Episodes
                if (detail.type == "series" && detail.number_of_seasons != null && detail.number_of_seasons > 0) {
                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Episodes",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Season tabs
                    ScrollableTabRow(
                        selectedTabIndex = state.selectedSeason - 1,
                        containerColor = Background,
                        contentColor = Foreground,
                        edgePadding = 20.dp,
                        indicator = { tabPositions ->
                            if (state.selectedSeason - 1 < tabPositions.size) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(
                                        tabPositions[state.selectedSeason - 1]
                                    ),
                                    color = Accent
                                )
                            }
                        },
                        divider = {}
                    ) {
                        (1..detail.number_of_seasons).forEach { season ->
                            Tab(
                                selected = state.selectedSeason == season,
                                onClick = { viewModel.selectSeason(season) },
                                text = {
                                    Text(
                                        "Season $season",
                                        color = if (state.selectedSeason == season) Accent else Muted,
                                        fontSize = 14.sp
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Episode list
                    val seasonEpisodes = detail.episodes?.filter {
                        it.season_number == state.selectedSeason
                    }?.sortedBy { it.episode_number } ?: emptyList()

                    seasonEpisodes.forEach { episode ->
                        val epDlKey = viewModel.downloadKey(contentId, episode.season_number, episode.episode_number)
                        val epProgress = activeDownloads[epDlKey]?.progress
                        val epDownloaded = completedDownloads.any {
                            it.contentId == contentId &&
                                it.seasonNumber == episode.season_number &&
                                it.episodeNumber == episode.episode_number
                        }
                        EpisodeRow(
                            episode = episode,
                            contentId = contentId,
                            onPlay = {
                                if (episode.status == "ready") {
                                    onPlay(contentId, episode.season_number, episode.episode_number)
                                }
                            },
                            onDownload = {
                                startDownloadWithPermission {
                                    viewModel.downloadEpisode(
                                        contentId,
                                        episode.season_number,
                                        episode.episode_number
                                    )
                                }
                            },
                            onCancel = {
                                viewModel.cancelDownload(epDlKey)
                            },
                            isDownloaded = epDownloaded,
                            downloadProgress = epProgress
                        )
                    }
                }

                // Cast
                detail.cast?.let { cast ->
                    if (cast.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Cast",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Foreground,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(cast.take(20)) { member ->
                                CastCard(member = member)
                            }
                        }
                    }
                }

                // Trailers
                detail.videos?.let { videos ->
                    val trailers = videos.take(4)
                    if (trailers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Trailers",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Foreground,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            trailers.forEach { video ->
                                TrailerCard(video = video)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        } else if (state.error != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = state.error!!, color = Muted, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.loadDetail(contentId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("Retry")
                    }
                }
            }
        }
    }
}

@Composable
private fun CastCard(member: CastMember) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(80.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Card)
                .border(1.dp, Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (member.profile_url != null) {
                AsyncImage(
                    model = member.profile_url,
                    contentDescription = member.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = member.name.take(2).uppercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Muted
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = member.name,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Foreground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        member.character?.let {
            Text(
                text = it,
                fontSize = 10.sp,
                color = Muted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    contentId: String,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    isDownloaded: Boolean,
    downloadProgress: Float? = null
) {
    val isWatched = (episode.progress?.percent ?: 0.0) >= 90
    val isInProgress = (episode.progress?.percent ?: 0.0) > 0 && !isWatched
    val isReady = episode.status == "ready"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Card)
            .border(1.dp, Border, RoundedCornerShape(10.dp))
            .clickable(enabled = isReady) { onPlay() }
            .padding(12.dp)
            .then(if (!isReady) Modifier.background(Color.Transparent) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail
        Box(
            modifier = Modifier
                .width(140.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Background)
        ) {
            if (episode.still_url != null) {
                AsyncImage(
                    model = episode.still_url,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = if (isWatched) 0.75f else 1f
                )
            }

            if (isReady) {
                // Play overlay
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Play",
                        tint = Foreground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Watched checkmark
            if (isWatched) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = "Watched",
                    tint = Accent,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                )
            }

            // Progress bar
            if (isInProgress) {
                episode.progress?.let { progress ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .align(Alignment.BottomCenter)
                            .background(Border)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((progress.percent / 100.0).toFloat().coerceIn(0f, 1f))
                                .background(Accent)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Content
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${episode.episode_number}. ${episode.title ?: "Episode ${episode.episode_number}"}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            episode.overview?.let { overview ->
                if (overview.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = overview,
                        fontSize = 12.sp,
                        color = Muted,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val hasMeta = episode.runtime != null || !episode.vote_average.isNullOrEmpty()
            if (hasMeta) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    episode.runtime?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = "Runtime",
                                tint = Muted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(text = "${it}min", fontSize = 11.sp, color = Muted)
                        }
                    }
                    episode.vote_average?.let { rating ->
                        if (rating.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "Rating",
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(text = rating, fontSize = 11.sp, color = Muted)
                            }
                        }
                    }
                }
            }
        }

        // Download button - vertically centered via parent Row's CenterVertically
        if (downloadProgress != null) {
            IconButton(onClick = onCancel) {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        color = Accent,
                        strokeWidth = 2.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Accent, RoundedCornerShape(1.dp))
                    )
                }
            }
        } else {
            IconButton(onClick = {
                if (!isDownloaded) onDownload()
            }) {
                Icon(
                    if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                    contentDescription = "Download",
                    tint = if (isDownloaded) Accent else Muted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TrailerCard(video: Video) {
    val context = LocalContext.current
    val thumbnailUrl = "https://img.youtube.com/vi/${video.video_key}/mqdefault.jpg"

    Box(
        modifier = Modifier
            .width(240.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(10.dp))
            .background(Card)
            .clickable {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/watch?v=${video.video_key}")
                )
                context.startActivity(intent)
            }
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = video.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Dark overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f))
        )

        // Play icon
        Box(
            modifier = Modifier
                .size(36.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = "Play trailer",
                tint = Foreground,
                modifier = Modifier.size(22.dp)
            )
        }

    }
}
