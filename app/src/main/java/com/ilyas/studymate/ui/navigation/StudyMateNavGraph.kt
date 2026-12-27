package com.ilyas.studymate.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ilyas.studymate.di.AppContainer
import com.ilyas.studymate.domain.repository.AuthSessionState
import com.ilyas.studymate.ui.screens.AdminHomeScreen
import com.ilyas.studymate.ui.screens.ArchitectureStatusScreen
import com.ilyas.studymate.ui.screens.LoginScreen
import com.ilyas.studymate.ui.screens.RegisterScreen
import com.ilyas.studymate.ui.screens.SplashScreen
import com.ilyas.studymate.ui.screens.StudentHomeScreen
import com.ilyas.studymate.ui.viewmodel.AuthViewModel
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
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.factory(appContainer.authRepository)
    )

    val sessionState by authViewModel.sessionState.collectAsState()
    val authUiState by authViewModel.uiState.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(Unit) {
        authViewModel.restoreSession()
    }

    LaunchedEffect(sessionState, currentRoute) {
        when (val state = sessionState) {
            is AuthSessionState.Checking -> Unit
            is AuthSessionState.Authenticated -> {
                val targetRoute = StudyMateDestination.authenticatedDestinationFor(state.user.role).route
                if (currentRoute != targetRoute &&
                    currentRoute != StudyMateDestination.ArchitectureStatus.route
                ) {
                    navController.navigate(targetRoute) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            is AuthSessionState.Unauthenticated -> {
                if (currentRoute != StudyMateDestination.Login.route &&
                    currentRoute != StudyMateDestination.Register.route &&
                    currentRoute != StudyMateDestination.ArchitectureStatus.route
                ) {
                    navController.navigate(StudyMateDestination.Login.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = StudyMateDestination.Splash.route,
        modifier = modifier
    ) {
        composable(StudyMateDestination.Splash.route) {
            SplashScreen()
        }
        composable(StudyMateDestination.Login.route) {
            val sessionMessage = (sessionState as? AuthSessionState.Unauthenticated)?.message
            LoginScreen(
                uiState = authUiState,
                sessionMessage = sessionMessage,
                onLogin = authViewModel::login,
                onNavigateToRegister = {
                    authViewModel.clearFeedback()
                    navController.navigate(StudyMateDestination.Register.route)
                },
                onFieldEdited = authViewModel::clearFieldError
            )
        }
        composable(StudyMateDestination.Register.route) {
            RegisterScreen(
                uiState = authUiState,
                onRegister = authViewModel::registerStudent,
                onNavigateBack = {
                    authViewModel.clearFeedback()
                    navController.popBackStack()
                },
                onFieldEdited = authViewModel::clearFieldError
            )
        }
        composable(StudyMateDestination.StudentHome.route) {
            val authenticated = sessionState as? AuthSessionState.Authenticated
            if (authenticated != null) {
                StudentHomeScreen(
                    user = authenticated.user,
                    isOfflineSession = authenticated.isOfflineSession,
                    uiState = authUiState,
                    onRefreshProfile = authViewModel::refreshProfile,
                    onOpenArchitectureStatus = {
                        navController.navigate(StudyMateDestination.ArchitectureStatus.route)
                    },
                    onLogout = { authViewModel.logout() }
                )
            }
        }
        composable(StudyMateDestination.AdminHome.route) {
            val authenticated = sessionState as? AuthSessionState.Authenticated
            if (authenticated != null) {
                AdminHomeScreen(
                    user = authenticated.user,
                    isOfflineSession = authenticated.isOfflineSession,
                    uiState = authUiState,
                    onRefreshProfile = authViewModel::refreshProfile,
                    onOpenArchitectureStatus = {
                        navController.navigate(StudyMateDestination.ArchitectureStatus.route)
                    },
                    onLogout = { authViewModel.logout() }
                )
            }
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
