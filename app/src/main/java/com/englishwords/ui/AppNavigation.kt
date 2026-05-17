package com.englishwords.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.englishwords.ui.screens.*
import com.englishwords.viewmodel.WordViewModel

/**
 * 导航目标
 */
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Study : Screen("study")
    data object Review : Screen("review")
    data object WordList : Screen("word_list")
    data object Favorites : Screen("favorites")
    data object Settings : Screen("settings")
    data object Test : Screen("test")
    data object TestResult : Screen("test_result")
}

/**
 * 应用导航
 */
@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    val viewModel: WordViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToStudy = { navController.navigate(Screen.Study.route) },
                onNavigateToReview = { navController.navigate(Screen.Review.route) },
                onNavigateToList = { navController.navigate(Screen.WordList.route) },
                onNavigateToFavorites = { navController.navigate(Screen.Favorites.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToTest = { navController.navigate(Screen.Test.route) }
            )
        }

        composable(Screen.Study.route) {
            StudyScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }


        
        composable(Screen.Review.route) {
            ReviewScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.WordList.route) {
            WordListScreen(
                onNavigateBack = { navController.popBackStack() },
                onWordClick = { /* 可以跳转到详情 */ }
            )
        }

        composable(Screen.Favorites.route) {
            FavoritesScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Test.route) {
            TestScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToResult = {
                    navController.navigate(Screen.TestResult.route) {
                        popUpTo(Screen.Test.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.TestResult.route) {
            TestResultScreen(
                correctCount = viewModel.testCorrect.value,
                wrongCount = viewModel.testWrong.value,
                onRetry = {
                    viewModel.startTest()
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}