package com.yourbrand.cinetime

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.yourbrand.cinetime.data.local.AppDatabase
import com.yourbrand.cinetime.data.local.PreferencesManager
import com.yourbrand.cinetime.data.repository.MediaRepository
import com.yourbrand.cinetime.ui.screens.*
import com.yourbrand.cinetime.ui.theme.CineTimeTheme
import com.yourbrand.cinetime.ui.viewmodel.ViewModelFactory
import com.yourbrand.cinetime.ui.viewmodel.HomeViewModel
import com.yourbrand.cinetime.ui.viewmodel.SearchViewModel
import com.yourbrand.cinetime.ui.viewmodel.DetailsViewModel
import com.yourbrand.cinetime.ui.viewmodel.ProfileViewModel
import com.yourbrand.cinetime.ui.viewmodel.ImportViewModel
import com.yourbrand.cinetime.ui.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create database, preferences, and repository instances manually
        val database = AppDatabase.getDatabase(applicationContext)
        val preferencesManager = PreferencesManager(applicationContext)
        val repository = MediaRepository(
            watchlistDao = database.watchlistDao(),
            cachedContentDao = database.cachedContentDao(),
            recentSearchDao = database.recentSearchDao(),
            preferencesManager = preferencesManager,
            context = applicationContext
        )

        setContent {
            val factory = ViewModelFactory(repository, preferencesManager, applicationContext)
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            val darkModeState by settingsViewModel.darkMode.collectAsState()
            val dynamicColorsState by settingsViewModel.dynamicColors.collectAsState()

            CineTimeTheme(
                darkMode = darkModeState,
                dynamicColor = dynamicColorsState
            ) {
                MainAppScaffold(
                    factory = factory,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}

@Composable
fun MainAppScaffold(
    factory: ViewModelFactory,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Tab list for navigation
    val navigationTabs = listOf("home", "search", "watchlist", "profile", "settings")

    Scaffold(
        bottomBar = {
            // Only show bottom navigation on core tabs to allow full immersive details screen
            if (currentRoute in navigationTabs) {
                NavigationBar(
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = currentRoute == "home",
                        onClick = { navController.navigate("home") { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Discover") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "search",
                        onClick = { navController.navigate("search") { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search") },
                        label = { Text("Search") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "watchlist",
                        onClick = { navController.navigate("watchlist") { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(imageVector = Icons.Default.Bookmark, contentDescription = "Library") },
                        label = { Text("Library") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "profile",
                        onClick = { navController.navigate("profile") { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(imageVector = Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "settings",
                        onClick = { navController.navigate("settings") { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true } },
                        icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") }
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "splash",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("splash") {
                SplashScreen(onNavigateToHome = {
                    navController.navigate("home") {
                        popUpTo("splash") { inclusive = true }
                    }
                })
            }

            composable("home") {
                val homeViewModel: HomeViewModel = viewModel(factory = factory)
                HomeScreen(
                    viewModel = homeViewModel,
                    onNavigateToDetails = { id, isMovie ->
                        navController.navigate("details/$id/$isMovie")
                    },
                    onNavigateToSearch = {
                        navController.navigate("search")
                    }
                )
            }

            composable("search") {
                val searchViewModel: SearchViewModel = viewModel(factory = factory)
                SearchScreen(
                    viewModel = searchViewModel,
                    onNavigateToDetails = { id, isMovie ->
                        navController.navigate("details/$id/$isMovie")
                    }
                )
            }

            composable("watchlist") {
                val homeViewModel: HomeViewModel = viewModel(factory = factory)
                WatchlistScreen(
                    viewModel = homeViewModel,
                    onNavigateToDetails = { id, isMovie ->
                        navController.navigate("details/$id/$isMovie")
                    }
                )
            }

            composable("profile") {
                val profileViewModel: ProfileViewModel = viewModel(factory = factory)
                ProfileScreen(
                    viewModel = profileViewModel,
                    onNavigateToDetails = { id, isMovie ->
                        navController.navigate("details/$id/$isMovie")
                    },
                    onNavigateToImport = {
                        navController.navigate("import")
                    }
                )
            }

            composable("import") {
                val importViewModel: ImportViewModel = viewModel(factory = factory)
                ImportScreen(
                    viewModel = importViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable("settings") {
                SettingsScreen(viewModel = settingsViewModel)
            }

            composable(
                route = "details/{id}/{isMovie}",
                arguments = listOf(
                    navArgument("id") { type = NavType.IntType },
                    navArgument("isMovie") { type = NavType.BoolType }
                )
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getInt("id") ?: 0
                val isMovie = backStackEntry.arguments?.getBoolean("isMovie") ?: true
                val detailsViewModel: DetailsViewModel = viewModel(factory = factory)
                
                DetailsScreen(
                    id = id,
                    isMovie = isMovie,
                    viewModel = detailsViewModel,
                    onNavigateToDetails = { detailId, detailIsMovie ->
                        navController.navigate("details/$detailId/$detailIsMovie")
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
