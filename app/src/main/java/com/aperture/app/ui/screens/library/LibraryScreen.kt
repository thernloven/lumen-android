package com.aperture.app.ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.aperture.app.data.model.ContentItem
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Card
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted

@Composable
fun LibraryScreen(
    onContentClick: (String) -> Unit,
    viewModel: LibraryViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Library",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Foreground
            )
            var showSortMenu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(
                        Icons.Filled.SortByAlpha,
                        contentDescription = "Sort",
                        tint = Foreground
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = Card
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Title",
                                color = if (state.sort == LibrarySort.TITLE) Accent else Foreground
                            )
                        },
                        onClick = {
                            viewModel.setSort(LibrarySort.TITLE)
                            showSortMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Year",
                                color = if (state.sort == LibrarySort.YEAR) Accent else Foreground
                            )
                        },
                        onClick = {
                            viewModel.setSort(LibrarySort.YEAR)
                            showSortMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Rating",
                                color = if (state.sort == LibrarySort.RATING) Accent else Foreground
                            )
                        },
                        onClick = {
                            viewModel.setSort(LibrarySort.RATING)
                            showSortMenu = false
                        }
                    )
                }
            }
        }

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { viewModel.setFilter(filter) },
                    label = {
                        Text(
                            text = when (filter) {
                                LibraryFilter.ALL -> "All"
                                LibraryFilter.MOVIES -> "Movies"
                                LibraryFilter.SERIES -> "Series"
                            },
                            fontSize = 13.sp
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Accent,
                        selectedLabelColor = Foreground,
                        containerColor = Card,
                        labelColor = Muted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = Border,
                        selectedBorderColor = Accent,
                        enabled = true,
                        selected = state.filter == filter
                    )
                )
            }
        }

        // Genre chips
        if (state.genres.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.genres.forEach { genre ->
                    FilterChip(
                        selected = state.selectedGenre == genre,
                        onClick = { viewModel.setGenre(genre) },
                        label = { Text(genre, fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Accent.copy(alpha = 0.2f),
                            selectedLabelColor = Accent,
                            containerColor = Card,
                            labelColor = Muted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = Border,
                            selectedBorderColor = Accent,
                            enabled = true,
                            selected = state.selectedGenre == genre
                        )
                    )
                }
            }
        }

        // Content grid
        if (state.isLoading && state.allItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Accent)
            }
        } else if (state.filteredItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.searchQuery.isNotBlank()) "No results found" else "Your library is empty",
                    color = Muted,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(state.filteredItems) { item ->
                    LibraryGridItem(
                        item = item,
                        onClick = { onContentClick(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryGridItem(
    item: ContentItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.clickable { onClick() }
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

            // Rating badge top-left
            item.rating?.let { rating ->
                if (rating > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "Rating",
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(8.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = String.format("%.1f", rating),
                            fontSize = 8.sp,
                            color = Color(0xFFFACC15),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = item.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val typeLabel = when (item.type) {
            "series" -> "Series"
            "movie" -> "Movie"
            "documentary" -> "Doc"
            else -> null
        }
        val meta = listOfNotNull(
            item.year?.toString(),
            typeLabel
        ).joinToString(" · ")
        if (meta.isNotEmpty()) {
            Text(text = meta, fontSize = 10.sp, color = Muted)
        }
    }
}
