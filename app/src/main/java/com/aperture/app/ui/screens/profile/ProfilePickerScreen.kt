package com.aperture.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aperture.app.data.model.Profile
import androidx.compose.ui.graphics.Color
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Card
import com.aperture.app.ui.theme.Destructive
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted

private val profileBgColors = listOf(
    Color(0xFFE8590C).copy(alpha = 0.25f),
    Color(0xFF6366F1).copy(alpha = 0.25f),
    Color(0xFF22C55E).copy(alpha = 0.25f),
    Color(0xFFA855F7).copy(alpha = 0.25f),
    Color(0xFFEC4899).copy(alpha = 0.25f),
)

private val profileTextColors = listOf(
    Color(0xFFE8590C),
    Color(0xFF6366F1),
    Color(0xFF22C55E),
    Color(0xFFA855F7),
    Color(0xFFEC4899),
)

@Composable
fun ProfilePickerScreen(
    onProfileSelected: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadProfiles()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Who's watching?",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Foreground
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (state.isEditMode) {
                TextButton(onClick = { viewModel.toggleEditMode() }) {
                    Text("Done", color = Accent, fontSize = 14.sp)
                }
            } else {
                TextButton(onClick = { viewModel.toggleEditMode() }) {
                    Text("Edit", color = Muted, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            if (state.isLoading && state.profiles.isEmpty()) {
                CircularProgressIndicator(
                    color = Accent,
                    modifier = Modifier.padding(top = 48.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.widthIn(max = 500.dp)
                ) {
                    items(
                        count = state.profiles.size,
                        key = { state.profiles[it].id }
                    ) { index ->
                        val profile = state.profiles[index]
                        ProfileCard(
                            profile = profile,
                            index = index,
                            isEditMode = state.isEditMode,
                            onClick = {
                                if (state.isEditMode) {
                                    viewModel.showEditDialog(profile)
                                } else {
                                    viewModel.selectProfile(profile, onProfileSelected)
                                }
                            },
                            onDelete = { viewModel.deleteProfile(profile) }
                        )
                    }

                    item {
                        AddProfileCard(
                            onClick = { viewModel.showCreateDialog() }
                        )
                    }
                }
            }
        }

        // Create/Edit profile dialog
        if (state.showCreateDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDialog() },
                containerColor = Card,
                title = {
                    Text(
                        text = if (state.editingProfile != null) "Edit Profile" else "New Profile",
                        color = Foreground
                    )
                },
                text = {
                    OutlinedTextField(
                        value = state.newProfileName,
                        onValueChange = { viewModel.updateNewProfileName(it) },
                        placeholder = { Text("Profile name", color = Muted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Foreground,
                            unfocusedTextColor = Foreground,
                            focusedBorderColor = Accent,
                            unfocusedBorderColor = Border,
                            cursorColor = Accent
                        )
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.saveProfile() },
                        enabled = state.newProfileName.isNotBlank()
                    ) {
                        Text("Save", color = Accent)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDialog() }) {
                        Text("Cancel", color = Muted)
                    }
                }
            )
        }
    }
}

@Composable
private fun ProfileCard(
    profile: Profile,
    index: Int,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val bgColor = profileBgColors[index % profileBgColors.size]
    val textColor = profileTextColors[index % profileTextColors.size]

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.name.take(1).uppercase(),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }

            if (isEditMode) {
                // Edit icon
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Accent)
                        .clickable { onClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit",
                        tint = Foreground,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Delete icon
                if (!profile.is_owner) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Destructive)
                            .clickable { onDelete() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Delete",
                            tint = Foreground,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = profile.name,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Foreground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddProfileCard(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(Foreground.copy(alpha = 0.05f))
                .border(2.dp, Foreground.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "Add Profile",
                tint = Muted,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Add",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Muted,
            textAlign = TextAlign.Center
        )
    }
}
