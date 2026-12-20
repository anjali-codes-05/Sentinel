package com.alexa.sentinel.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.alexa.sentinel.AppContainer
import com.alexa.sentinel.ui.screens.HistoryScreen
import com.alexa.sentinel.ui.screens.HomeScreen
import com.alexa.sentinel.ui.screens.LearnScreen
import com.alexa.sentinel.ui.screens.ResultsScreen
import com.alexa.sentinel.ui.screens.SettingsScreen
import com.alexa.sentinel.ui.viewmodel.HistoryViewModel
import com.alexa.sentinel.ui.viewmodel.LearnViewModel
import com.alexa.sentinel.ui.viewmodel.MainViewModel
import com.alexa.sentinel.ui.viewmodel.SettingsViewModel

private sealed class SentinelRoute(
    val route: String,
    val label: String,
    val icon: ImageVector? = null
) {
    data object Home : SentinelRoute("home", "Home", Icons.Outlined.Shield)
    data object History : SentinelRoute("history", "History", Icons.Outlined.History)
    data object Learn : SentinelRoute("learn", "Learn", Icons.Outlined.MenuBook)
    data object Settings : SentinelRoute("settings", "Settings", Icons.Outlined.Settings)
    data object Results : SentinelRoute("results", "Results")
}

private val bottomNavItems = listOf(
    SentinelRoute.Home,
    SentinelRoute.History,
    SentinelRoute.Learn,
    SentinelRoute.Settings
)

@Composable
fun SentinelApp(
    container: AppContainer,
    mainViewModel: MainViewModel
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val stats by mainViewModel.stats.collectAsStateWithLifecycle()
    val recentAnalyses by mainViewModel.recentAnalyses.collectAsStateWithLifecycle()

    val historyViewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(container))
    val learnViewModel: LearnViewModel = viewModel(factory = LearnViewModel.Factory(container))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))

    val historyUiState by historyViewModel.uiState.collectAsStateWithLifecycle()
    val learnUiState by learnViewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val saveHistoryEnabled by settingsViewModel.saveHistoryEnabled.collectAsStateWithLifecycle()
    val settingsMessage by settingsViewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(mainUiState.feedbackMessage) {
        mainUiState.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearFeedback()
        }
    }

    LaunchedEffect(settingsMessage) {
        settingsMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            settingsViewModel.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute != SentinelRoute.Results.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                item.icon?.let { icon ->
                                    Icon(imageVector = icon, contentDescription = item.label)
                                }
                            },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SentinelRoute.Home.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None }
        ) {
            composable(SentinelRoute.Home.route) {
                HomeScreen(
                    uiState = mainUiState,
                    stats = stats,
                    recentAnalyses = recentAnalyses,
                    onInputChange = mainViewModel::updateInput,
                    onClearInput = mainViewModel::clearInput,
                    onPaste = mainViewModel::pasteText,
                    onAnalyze = {
                        mainViewModel.analyzeCurrentInput {
                            navController.navigate(SentinelRoute.Results.route)
                        }
                    },
                    onScreenshotSelected = mainViewModel::extractTextFromScreenshot,
                    onOcrTextChange = mainViewModel::updateOcrReviewText,
                    onConfirmOcr = {
                        mainViewModel.confirmOcrAndAnalyze {
                            navController.navigate(SentinelRoute.Results.route)
                        }
                    },
                    onDismissOcr = mainViewModel::dismissOcrReview,
                    onOpenRecent = { item ->
                        mainViewModel.openHistoryResult(item) {
                            navController.navigate(SentinelRoute.Results.route)
                        }
                    },
                    onViewAllHistory = {
                        navController.navigate(SentinelRoute.History.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable(SentinelRoute.History.route) {
                HistoryScreen(
                    uiState = historyUiState,
                    onQueryChange = historyViewModel::updateQuery,
                    onSelectRisk = historyViewModel::selectRisk,
                    onSelectCategory = historyViewModel::selectCategory,
                    onSelectSort = historyViewModel::setSortOption,
                    onClearFilters = historyViewModel::clearFilters,
                    onToggleSelection = historyViewModel::toggleSelection,
                    onClearSelection = historyViewModel::clearSelection,
                    onDeleteSelected = historyViewModel::deleteSelected,
                    onDeleteSingle = historyViewModel::deleteSingle,
                    onClearAll = historyViewModel::clearAllHistory,
                    onOpenResult = { item ->
                        mainViewModel.openHistoryResult(item) {
                            navController.navigate(SentinelRoute.Results.route)
                        }
                    }
                )
            }

            composable(SentinelRoute.Learn.route) {
                LearnScreen(
                    uiState = learnUiState,
                    onSelectTab = learnViewModel::setTab,
                    onSearchChange = learnViewModel::updateSearch,
                    onOpenGuide = learnViewModel::openGuide,
                    onCloseGuide = learnViewModel::closeGuide,
                    onToggleChecklist = learnViewModel::toggleChecklistItem,
                    onAnswerQuestion = learnViewModel::answerQuestion,
                    onNextQuestion = learnViewModel::nextQuestion,
                    onRestartQuiz = learnViewModel::restartQuiz
                )
            }

            composable(SentinelRoute.Settings.route) {
                SettingsScreen(
                    themeMode = themeMode,
                    saveHistoryEnabled = saveHistoryEnabled,
                    onThemeModeChange = settingsViewModel::setThemeMode,
                    onSaveHistoryChange = settingsViewModel::setSaveHistoryEnabled,
                    onClearAllData = settingsViewModel::clearAllLocalData
                )
            }

            composable(SentinelRoute.Results.route) {
                val activeResult = mainUiState.activeResult
                if (activeResult != null) {
                    ResultsScreen(
                        result = activeResult,
                        onBack = { navController.popBackStack() },
                        onToggleSave = mainViewModel::toggleSaveActiveResult,
                        onDelete = {
                            mainViewModel.deleteActiveResult {
                                navController.popBackStack()
                            }
                        },
                        onCopyFeedback = mainViewModel::showFeedback
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }
        }
    }
}
