package com.aperture.app.ui.screens.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Card
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    contentId: String,
    seasonNumber: Int?,
    episodeNumber: Int?,
    onBack: () -> Unit,
    onNextEpisode: (Int, Int) -> Unit,
    viewModel: PlayerViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    // Force landscape + hide system bars
    DisposableEffect(Unit) {
        val originalOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val controller = window?.insetsController
            controller?.hide(WindowInsets.Type.systemBars())
            controller?.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            @Suppress("DEPRECATION")
            window?.decorView?.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
        }

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation =
                originalOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window?.insetsController?.show(WindowInsets.Type.systemBars())
            } else {
                @Suppress("DEPRECATION")
                window?.decorView?.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
            }
        }
    }

    // Load playback data
    LaunchedEffect(contentId, seasonNumber, episodeNumber) {
        viewModel.loadPlayback(contentId, seasonNumber, episodeNumber)
    }

    // ExoPlayer
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
        }
    }

    // Set media when stream URL is available
    LaunchedEffect(state.streamUrl) {
        state.streamUrl?.let { url ->
            val uri = if (url.startsWith("/")) {
                Uri.fromFile(File(url))
            } else {
                Uri.parse(url)
            }
            val mediaItem = MediaItem.fromUri(uri)
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()

            // Seek to saved position
            if (state.initialSeekMs > 0) {
                exoPlayer.seekTo(state.initialSeekMs)
            }
        }
    }

    // Set playback speed
    LaunchedEffect(state.playbackSpeed) {
        exoPlayer.setPlaybackSpeed(state.playbackSpeed)
    }

    // Periodic position update
    LaunchedEffect(exoPlayer) {
        while (isActive) {
            if (exoPlayer.isPlaying || exoPlayer.playbackState == Player.STATE_BUFFERING) {
                viewModel.updatePlaybackState(
                    isPlaying = exoPlayer.isPlaying,
                    positionMs = exoPlayer.currentPosition,
                    durationMs = exoPlayer.duration.coerceAtLeast(0)
                )
            }
            delay(250)
        }
    }

    // Progress saving lifecycle
    LaunchedEffect(state.isPlaying) {
        if (state.isPlaying) {
            viewModel.startProgressSaving()
        } else {
            viewModel.stopProgressSaving()
        }
    }

    // Player listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                viewModel.updatePlaybackState(
                    isPlaying = exoPlayer.isPlaying,
                    positionMs = exoPlayer.currentPosition,
                    durationMs = exoPlayer.duration.coerceAtLeast(0)
                )
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                viewModel.updatePlaybackState(
                    isPlaying = isPlaying,
                    positionMs = exoPlayer.currentPosition,
                    durationMs = exoPlayer.duration.coerceAtLeast(0)
                )
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            viewModel.stopProgressSaving()
            exoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video player
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Tap to toggle controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { viewModel.toggleControls() }
                    )
                }
        )

        // Subtitle text
        state.currentSubtitleText?.let { text ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (state.showControls) 100.dp else 40.dp)
                    .padding(horizontal = 32.dp)
            ) {
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        // Controls overlay
        AnimatedVisibility(
            visible = state.showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(top = 16.dp, start = 8.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = state.title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Center controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    // Skip back 10s
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo(
                                (exoPlayer.currentPosition - 10_000).coerceAtLeast(0)
                            )
                            viewModel.showControls()
                        }
                    ) {
                        Icon(
                            Icons.Filled.Replay10,
                            contentDescription = "Skip back 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    // Play/Pause
                    if (exoPlayer.playbackState == Player.STATE_BUFFERING) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(56.dp),
                            strokeWidth = 3.dp
                        )
                    } else {
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    exoPlayer.play()
                                }
                                viewModel.showControls()
                            },
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f))
                        ) {
                            Icon(
                                if (exoPlayer.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (exoPlayer.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    // Skip forward 10s
                    IconButton(
                        onClick = {
                            exoPlayer.seekTo(
                                (exoPlayer.currentPosition + 10_000).coerceAtMost(
                                    exoPlayer.duration
                                )
                            )
                            viewModel.showControls()
                        }
                    ) {
                        Icon(
                            Icons.Filled.Forward10,
                            contentDescription = "Skip forward 10 seconds",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                // Bottom controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Custom scrubber
                    var isSeeking by remember { mutableStateOf(false) }
                    var seekPosition by remember { mutableStateOf(0f) }
                    val displayProgress = if (isSeeking) seekPosition else state.progressPercent
                    val trackHeight = if (isSeeking) 8.dp else 4.dp
                    val thumbSize = 14.dp

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                                    val seekMs = (fraction * state.durationMs).toLong()
                                    exoPlayer.seekTo(seekMs)
                                    viewModel.showControls()
                                }
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        isSeeking = true
                                        seekPosition = (offset.x / size.width).coerceIn(0f, 1f)
                                        viewModel.showControls()
                                    },
                                    onDragEnd = {
                                        val seekMs = (seekPosition * state.durationMs).toLong()
                                        exoPlayer.seekTo(seekMs)
                                        isSeeking = false
                                    },
                                    onDragCancel = { isSeeking = false },
                                    onHorizontalDrag = { _, dragAmount ->
                                        seekPosition = (seekPosition + dragAmount / size.width).coerceIn(0f, 1f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val trackWidth = maxWidth
                        // Track background
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(trackHeight)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(displayProgress.coerceIn(0.001f, 1f))
                                    .background(Accent)
                            )
                        }
                        // Thumb
                        val thumbOffset = (trackWidth - thumbSize) * displayProgress.coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .offset(x = thumbOffset)
                                .size(thumbSize)
                                .clip(CircleShape)
                                .background(Accent)
                        )
                    }

                    // Time + buttons row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Time display
                        Text(
                            text = "${formatTime(state.currentPositionMs)} / ${formatTime(state.durationMs)}",
                            color = Color.White,
                            fontSize = 13.sp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Subtitle button (always visible)
                            IconButton(onClick = { viewModel.toggleSubtitlePicker() }) {
                                Icon(
                                    Icons.Filled.Subtitles,
                                    contentDescription = "Subtitles",
                                    tint = if (state.activeSubtitleLanguage != null) Accent else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // Speed button
                            Box {
                                IconButton(onClick = { viewModel.toggleSpeedPicker() }) {
                                    Icon(
                                        Icons.Filled.Settings,
                                        contentDescription = "Settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtitle picker overlay
        if (state.showSubtitlePicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { viewModel.toggleSubtitlePicker() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Card)
                        .padding(20.dp)
                        .width(250.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Subtitles",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Off option
                    SubtitleOption(
                        label = "Off",
                        isSelected = state.activeSubtitleLanguage == null,
                        onClick = { viewModel.selectSubtitle(null) }
                    )

                    state.subtitleTracks.forEach { track ->
                        SubtitleOption(
                            label = track.language.uppercase(),
                            isSelected = state.activeSubtitleLanguage == track.language,
                            onClick = { viewModel.selectSubtitle(track.language) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Border)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Add Subtitles option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.showSubtitleSearch() }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Add Subtitles\u2026",
                            fontSize = 15.sp,
                            color = Accent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Subtitle search overlay
        if (state.showSubtitleSearch) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { viewModel.dismissSubtitleSearch() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Card)
                        .padding(20.dp)
                        .width(320.dp)
                        .heightIn(max = 300.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {},
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Add Subtitles",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.isSearchingSubtitles) {
                        CircularProgressIndicator(
                            color = Accent,
                            modifier = Modifier
                                .size(32.dp)
                                .padding(vertical = 16.dp),
                            strokeWidth = 2.dp
                        )
                    } else if (state.subtitleSearchResults.isEmpty()) {
                        Text(
                            text = "No subtitles found",
                            fontSize = 14.sp,
                            color = Muted,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                        ) {
                        state.subtitleSearchResults.forEach { result ->
                            val alreadyAdded = state.subtitleTracks.any {
                                it.language.equals(result.language, ignoreCase = true)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!alreadyAdded && !state.isAddingSubtitle)
                                            Modifier.clickable { viewModel.addSubtitle(result) }
                                        else Modifier
                                    )
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = result.language.uppercase(),
                                        fontSize = 15.sp,
                                        color = if (alreadyAdded) Muted else Foreground,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = result.release,
                                        fontSize = 12.sp,
                                        color = Muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (state.addingSubtitleId == result.id) {
                                    CircularProgressIndicator(
                                        color = Accent,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else if (alreadyAdded) {
                                    Text(
                                        text = "Added",
                                        fontSize = 12.sp,
                                        color = Muted
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }

        // Speed picker overlay
        if (state.showSpeedPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { viewModel.toggleSpeedPicker() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Card)
                        .padding(20.dp)
                        .width(200.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Playback Speed",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        SpeedOption(
                            speed = speed,
                            isSelected = state.playbackSpeed == speed,
                            onClick = { viewModel.setPlaybackSpeed(speed) }
                        )
                    }
                }
            }
        }

        // Next episode countdown
        if (state.showNextEpisodeCountdown && state.nextEpisode != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 120.dp)
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Card.copy(alpha = 0.95f))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Next Episode in ${state.nextEpisodeCountdown}s",
                        fontSize = 13.sp,
                        color = Muted
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "S${state.nextEpisode!!.season_number}E${state.nextEpisode!!.episode_number}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground
                    )

                    state.nextEpisode!!.title?.let {
                        Text(
                            text = it,
                            fontSize = 12.sp,
                            color = Muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.dismissNextEpisodeCountdown()
                                val ep = state.nextEpisode!!
                                onNextEpisode(ep.season_number, ep.episode_number)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent,
                                contentColor = Foreground
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play Next", fontSize = 13.sp)
                        }

                        Button(
                            onClick = { viewModel.dismissNextEpisodeCountdown() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Border,
                                contentColor = Foreground
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Cancel", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Loading state
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Accent)
            }
        }

        // Error state
        state.error?.let { error ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = error, color = Foreground, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) {
                        Text("Go Back")
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtitleOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = if (isSelected) Accent else Foreground,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Accent)
            )
        }
    }
}

@Composable
private fun SpeedOption(
    speed: Float,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${speed}x",
            fontSize = 15.sp,
            color = if (isSelected) Accent else Foreground,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Accent)
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}
