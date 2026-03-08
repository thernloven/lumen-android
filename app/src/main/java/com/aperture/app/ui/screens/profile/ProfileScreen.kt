package com.aperture.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Destructive
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted
import com.aperture.app.ui.theme.Card as CardColor

@Composable
fun ProfileScreen(
    onSwitchProfile: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadUser()
        viewModel.loadStorage()
        viewModel.loadProfiles()
    }

    val user = state.user
    val storage = state.storage
    val planName = user?.plan?.replaceFirstChar { it.uppercase() } ?: "Free"
    val planDetails = when (user?.plan) {
        "standard" -> "500GB storage · No ads · All devices"
        "ultra" -> "1TB storage · No ads · 4K quality"
        else -> "50GB storage · Ad-supported"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Profile",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Foreground
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (user == null) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Accent)
            }
        } else {
            // Card 1: User Header
            ProfileCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (user.name ?: user.email).take(1).uppercase(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Accent
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = user.name ?: "User",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Foreground
                        )
                        Text(
                            text = "$planName plan",
                            fontSize = 12.sp,
                            color = Muted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Card 2: General Info
            ProfileCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "General",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    InfoRow(label = "Name", value = user.name ?: "—")
                    Spacer(modifier = Modifier.height(16.dp))
                    InfoRow(label = "Email", value = user.email)
                    Spacer(modifier = Modifier.height(16.dp))
                    InfoRow(label = "Active Profile", value = state.profiles.firstOrNull { it.id == viewModel.getProfileId() }?.name ?: "—")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Card 3: Plan & Storage
            ProfileCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Plan & Storage",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Plan badge row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = planName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Foreground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = planDetails,
                                fontSize = 12.sp,
                                color = Muted
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Accent.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Current",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Accent
                            )
                        }
                    }

                    // Cloud Storage
                    if (storage != null) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Cloud Storage", fontSize = 12.sp, color = Muted)
                            Text(
                                text = "${String.format("%.1f", storage.used_gb)}GB / ${storage.limit_gb.toInt()}GB",
                                fontSize = 12.sp,
                                color = Muted
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val percent = if (storage.limit_gb > 0) (storage.used_gb / storage.limit_gb).toFloat().coerceIn(0f, 1f) else 0f
                        val barColor = when {
                            percent > 0.9f -> Destructive
                            percent > 0.7f -> androidx.compose.ui.graphics.Color(0xFFEAB308)
                            else -> Accent
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Foreground.copy(alpha = 0.05f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(percent)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(barColor)
                            )
                        }
                    }

                    // Downloads storage
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Downloads", fontSize = 12.sp, color = Muted)
                        Text(text = "0 KB", fontSize = 12.sp, color = Muted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Card 4: Actions
            ProfileCard {
                Column {
                    // Switch Profile
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.switchProfile(onSwitchProfile) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.People,
                            contentDescription = null,
                            tint = Foreground,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Switch Profile",
                            fontSize = 14.sp,
                            color = Foreground,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    HorizontalDivider(color = Border, thickness = 1.dp)

                    // Sign Out
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLogoutDialog = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sign Out",
                            fontSize = 14.sp,
                            color = Destructive
                        )
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = CardColor,
            title = { Text("Sign Out", color = Foreground) },
            text = { Text("Are you sure you want to sign out?", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout(onLogout)
                }) {
                    Text("Sign Out", color = Destructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = Muted)
                }
            }
        )
    }
}

@Composable
private fun ProfileCard(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardColor)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
    ) {
        content()
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            fontSize = 12.sp,
            color = Muted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            color = Foreground
        )
    }
}
