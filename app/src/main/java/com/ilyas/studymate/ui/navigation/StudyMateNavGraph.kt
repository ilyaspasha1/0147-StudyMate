package com.ilyas.studymate.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ilyas.studymate.di.AppContainer
import com.ilyas.studymate.ui.screens.ArchitectureStatusScreen
import com.ilyas.studymate.ui.screens.HomePlaceholderScreen
import com.ilyas.studymate.ui.screens.SplashScreen
import com.ilyas.studymate.ui.viewmodel.FoundationViewModel

@Composable
fun StudyMateNavGraph(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val foundationViewModel: FoundationViewModel = viewModel(
        factory = FoundationViewModel.factory(appContainer)
    )

    NavHost(
        navController = navController,
        startDestination = StudyMateDestination.Splash.route,
        modifier = modifier
    ) {
        composable(StudyMateDestination.Splash.route) {
            SplashScreen(
                onNavigateToHome = {
                    navController.navigate(StudyMateDestination.Home.route) {
                        popUpTo(StudyMateDestination.Splash.route) { inclusive = true }
                    }
                }
            )
        }
        composable(StudyMateDestination.Home.route) {
            HomePlaceholderScreen(
                onOpenArchitectureStatus = {
                    navController.navigate(StudyMateDestination.ArchitectureStatus.route)
                }
            )
        }
        composable(StudyMateDestination.ArchitectureStatus.route) {
            val uiState by foundationViewModel.uiState.collectAsState()
            ArchitectureStatusScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onRefreshStatus = foundationViewModel::refreshStatus,
                onCheckApiHealth = foundationViewModel::checkApiHealth
            )
        }
    }
}
