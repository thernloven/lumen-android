package com.aperture.app.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import com.aperture.app.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.aperture.app.data.model.ContentItem
import com.aperture.app.data.model.ContinueWatchingItem
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Card
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onContentClick: (String) -> Unit,
    onPlayClick: (String, Int?, Int?) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Logo in top left, floating above content
        Image(
            painter = painterResource(id = R.drawable.background_logo),
            contentDescription = "Aperture",
            modifier = Modifier
                .padding(start = 16.dp, top = 12.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .align(Alignment.TopStart)
                .zIndex(1f),
            contentScale = ContentScale.Fit
        )

        if (state.isLoading && state.library.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Accent)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Hero Banner
                state.heroItem?.let { hero ->
                    item {
                        HeroBanner(
                            hero = hero,
                            onPlay = { id, s, e -> onPlayClick(id, s, e) },
                            onClick = { id -> onContentClick(id) }
                        )
                    }
                }

                // Continue Watching (skip first item — it's shown in the hero banner)
                val remainingContinueWatching = if (state.heroItem is HeroItem.ContinueWatchingHero) {
                    state.continueWatching.drop(1)
                } else {
                    state.continueWatching
                }
                if (remainingContinueWatching.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Continue Watching")
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(remainingContinueWatching) { item ->
                                ContinueWatchingCard(
                                    item = item,
                                    onClick = {
                                        onPlayClick(
                                            item.id,
                                            if (item.type == "series") item.season_number else null,
                                            if (item.type == "series") item.episode_number else null
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Recently Added
                if (state.recentlyAdded.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Recently Added")
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.recentlyAdded) { item ->
                                PosterCard(
                                    item = item,
                                    onClick = { onContentClick(item.id) }
                                )
                            }
                        }
                    }
                }

                // Movies
                if (state.movies.isNotEmpty()) {
                    item {
                        SectionHeader(title = "Movies")
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.movies) { item ->
                                PosterCard(
                                    item = item,
                                    onClick = { onContentClick(item.id) }
                                )
                            }
                        }
                    }
                }

                // Series
                if (state.series.isNotEmpty()) {
                    item {
                        SectionHeader(title = "TV Shows")
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.series) { item ->
                                PosterCard(
                                    item = item,
                                    onClick = { onContentClick(item.id) }
                                )
                            }
                        }
                    }
                }

                // Genre sections
                state.genreSections.forEach { (genre, items) ->
                    item {
                        SectionHeader(title = genre)
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(items) { item ->
                                PosterCard(
                                    item = item,
                                    onClick = { onContentClick(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBanner(
    hero: HeroItem,
    onPlay: (String, Int?, Int?) -> Unit,
    onClick: (String) -> Unit
) {
    val title: String
    val backdropUrl: String?
    val contentId: String
    var metaText: String? = null
    var showResume = false
    var showProgress = false
    var progressPercent = 0f
    var seasonNumber: Int? = null
    var episodeNumber: Int? = null
    var isSeries = false

    when (hero) {
        is HeroItem.ContinueWatchingHero -> {
            val cw = hero.item
            contentId = cw.id
            title = cw.title
            backdropUrl = cw.backdrop_url
            showResume = true
            showProgress = true
            progressPercent = (cw.percent / 100f).coerceIn(0f, 1f)
            seasonNumber = if (cw.type == "series") cw.season_number else null
            episodeNumber = if (cw.type == "series") cw.episode_number else null

            val parts = mutableListOf<String>()
            if (cw.type == "series" && cw.season_number != null && cw.episode_number != null) {
                parts.add("S${cw.season_number} E${cw.episode_number}")
                cw.episode_title?.let { parts.add(it) }
            }
            val remainingSec = cw.duration - cw.position
            if (remainingSec > 0) {
                val mins = remainingSec / 60
                if (mins >= 60) {
                    parts.add("${mins / 60}h ${mins % 60}m remaining")
                } else {
                    parts.add("${mins}m remaining")
                }
            }
            if (parts.isNotEmpty()) metaText = parts.joinToString(" · ")
        }
        is HeroItem.LibraryHero -> {
            val item = hero.item
            contentId = item.id
            title = item.title
            backdropUrl = item.backdrop_url
            isSeries = item.type == "series"

            val parts = mutableListOf<String>()
            item.year?.let { parts.add(it.toString()) }
            item.runtime?.let { mins ->
                if (mins >= 60) parts.add("${mins / 60}h ${mins % 60}m")
                else parts.add("${mins}m")
            }
            item.rating?.let { parts.add("★ $it") }
            if (parts.isNotEmpty()) metaText = parts.joinToString(" · ")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(350.dp)
            .clickable { onClick(contentId) }
    ) {
        AsyncImage(
            model = backdropUrl,
            contentDescription = title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Full gradient overlay matching detail screen style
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

        // Content at bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            metaText?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    fontSize = 13.sp,
                    color = Foreground.copy(alpha = 0.7f)
                )
            }

            if (showProgress) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(200.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Foreground.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressPercent)
                            .background(Accent)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isSeries && !showResume) {
                    // Series without continue watching — go to details
                    Button(
                        onClick = { onClick(contentId) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Foreground
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.height(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Watch Now",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    Button(
                        onClick = { onPlay(contentId, seasonNumber, episodeNumber) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Foreground
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.height(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showResume) "Resume" else "Play",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }

                    Button(
                        onClick = { onClick(contentId) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Card,
                            contentColor = Foreground
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Details",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = Foreground,
        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 12.dp)
    )
}

@Composable
fun PosterCard(
    item: ContentItem,
    onClick: () -> Unit,
    width: Int = 130
) {
    Column(
        modifier = Modifier
            .width(width.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(10.dp))
                .background(Card)
        ) {
            AsyncImage(
                model = item.poster_url,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        item.year?.let {
            Text(
                text = it.toString(),
                fontSize = 11.sp,
                color = Muted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: ContinueWatchingItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(240.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Card)
        ) {
            AsyncImage(
                model = item.backdrop_url,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Play icon overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Play",
                    tint = Foreground,
                    modifier = Modifier.height(36.dp)
                )
            }

            // Progress bar at bottom
            val progress = if (item.duration > 0) {
                (item.position.toFloat() / item.duration).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter)
                    .background(Border)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(Accent)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (item.season_number != null && item.episode_number != null) {
            Text(
                text = "S${item.season_number} E${item.episode_number}",
                fontSize = 11.sp,
                color = Muted,
                maxLines = 1
            )
        }
    }
}
