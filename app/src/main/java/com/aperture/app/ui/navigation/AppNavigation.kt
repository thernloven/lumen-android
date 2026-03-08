package com.aperture.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aperture.app.R
import com.aperture.app.data.api.TokenManager
import com.aperture.app.ui.screens.auth.LoginScreen
import com.aperture.app.ui.screens.detail.DetailScreen
import com.aperture.app.ui.screens.downloads.DownloadsScreen
import com.aperture.app.ui.screens.home.HomeScreen
import com.aperture.app.ui.screens.library.LibraryScreen
import com.aperture.app.ui.screens.player.PlayerScreen
import com.aperture.app.ui.screens.profile.ProfilePickerScreen
import com.aperture.app.ui.screens.profile.ProfileScreen
import com.aperture.app.ui.screens.search.SearchScreen
import com.aperture.app.ui.theme.Accent
import com.aperture.app.ui.theme.Background
import com.aperture.app.ui.theme.Border
import com.aperture.app.ui.theme.Foreground
import com.aperture.app.ui.theme.Muted
import kotlinx.coroutines.delay

data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem("library", "Library", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary),
    BottomNavItem("search", "Search", Icons.Filled.Search, Icons.Outlined.Search),
    BottomNavItem("downloads", "Downloads", Icons.Filled.Download, Icons.Outlined.Download),
    BottomNavItem("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val tokenManager = remember { TokenManager.getInstance(context) }

    // Use cached values as initial state to prevent auth flash
    val cachedLoggedIn = remember { tokenManager.getAccessToken() != null }
    val cachedProfileId = remember { tokenManager.getProfileId() }

    val isLoggedIn by tokenManager.isLoggedIn.collectAsState(initial = cachedLoggedIn)
    val profileId by tokenManager.profileIdFlow.collectAsState(initial = cachedProfileId)

    val startDestination = when {
        !isLoggedIn -> "login"
        profileId == null -> "profile_picker"
        else -> "main"
    }

    // Splash screen state
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1500)
        showSplash = false
    }

    val navController = rememberNavController()

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    tween(300)
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    tween(300)
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    tween(300)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    tween(300)
                )
            }
        ) {
            composable("login") {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate("profile_picker") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable("profile_picker") {
                ProfilePickerScreen(
                    onProfileSelected = {
                        navController.navigate("main") {
                            popUpTo("profile_picker") { inclusive = true }
                        }
                    },
                    onLogout = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable("main") {
                MainScreen(
                    rootNavController = navController
                )
            }

            composable(
                route = "player/{contentId}?season={season}&episode={episode}",
                arguments = listOf(
                    navArgument("contentId") { type = NavType.StringType },
                    navArgument("season") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("episode") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val contentId = backStackEntry.arguments?.getString("contentId") ?: return@composable
                val season = backStackEntry.arguments?.getString("season")?.toIntOrNull()
                val episode = backStackEntry.arguments?.getString("episode")?.toIntOrNull()
                PlayerScreen(
                    contentId = contentId,
                    seasonNumber = season,
                    episodeNumber = episode,
                    onBack = { navController.popBackStack() },
                    onNextEpisode = { nextSeason, nextEpisode ->
                        navController.navigate("player/$contentId?season=$nextSeason&episode=$nextEpisode") {
                            popUpTo("player/{contentId}?season={season}&episode={episode}") {
                                inclusive = true
                            }
                        }
                    }
                )
            }
        }

        // Splash screen overlay
        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(500))
        ) {
            SplashScreen()
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Background image
        Image(
            painter = painterResource(id = R.drawable.auth_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.4f
        )

        // Logo
        Image(
            painter = painterResource(id = R.drawable.light_logo),
            contentDescription = "Aperture",
            modifier = Modifier.widthIn(max = 200.dp),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun MainScreen(rootNavController: NavHostController) {
    val tabNavController = rememberNavController()
    val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(
                containerColor = Background,
                tonalElevation = 0.dp
            ) {
                bottomNavItems.forEach { item ->
                    val selected = currentRoute == item.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (currentRoute != item.route) {
                                tabNavController.navigate(item.route) {
                                    popUpTo(tabNavController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Accent,
                            selectedTextColor = Accent,
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted,
                            indicatorColor = Background
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = tabNavController,
                startDestination = "home"
            ) {
                composable("home") {
                    HomeScreen(
                        onContentClick = { id -> tabNavController.navigate("detail/$id") },
                        onPlayClick = { id, season, episode ->
                            val route = if (season != null && episode != null) {
                                "player/$id?season=$season&episode=$episode"
                            } else {
                                "player/$id"
                            }
                            rootNavController.navigate(route)
                        }
                    )
                }
                composable("library") {
                    LibraryScreen(
                        onContentClick = { id -> tabNavController.navigate("detail/$id") }
                    )
                }
                composable("search") {
                    SearchScreen(
                        onContentClick = { id -> tabNavController.navigate("detail/$id") }
                    )
                }
                composable("downloads") {
                    DownloadsScreen(
                        onPlayDownload = { item ->
                            val route = if (item.seasonNumber != null && item.episodeNumber != null) {
                                "player/${item.contentId}?season=${item.seasonNumber}&episode=${item.episodeNumber}"
                            } else {
                                "player/${item.contentId}"
                            }
                            rootNavController.navigate(route)
                        }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        onSwitchProfile = {
                            rootNavController.navigate("profile_picker") {
                                popUpTo("main") { inclusive = true }
                            }
                        },
                        onLogout = {
                            rootNavController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
                composable(
                    route = "detail/{contentId}",
                    arguments = listOf(navArgument("contentId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val contentId = backStackEntry.arguments?.getString("contentId") ?: return@composable
                    DetailScreen(
                        contentId = contentId,
                        onBack = { tabNavController.popBackStack() },
                        onPlay = { id, season, episode ->
                            val route = if (season != null && episode != null) {
                                "player/$id?season=$season&episode=$episode"
                            } else {
                                "player/$id"
                            }
                            rootNavController.navigate(route)
                        }
                    )
                }
            }
        }
    }
}
