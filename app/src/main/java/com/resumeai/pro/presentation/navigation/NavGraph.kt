package com.resumeai.pro.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.resumeai.pro.presentation.auth.AuthViewModel
import com.resumeai.pro.presentation.splash.SplashScreen
import com.resumeai.pro.presentation.home.HomeScreen
import com.resumeai.pro.presentation.builder.BuilderScreen
import com.resumeai.pro.presentation.generation.GenerationScreen
import com.resumeai.pro.presentation.preview.PreviewScreen
import com.resumeai.pro.presentation.templates.TemplatesScreen
import com.resumeai.pro.presentation.myresumes.MyResumesScreen
import com.resumeai.pro.presentation.settings.SettingsScreen
import com.resumeai.pro.presentation.ailoader.AILoaderScreen
import com.resumeai.pro.presentation.tailor.TailorResumeScreen

@Composable
fun NavGraph(authViewModel: AuthViewModel? = null) {
    val navController = rememberNavController()
    // Logged-in users land on the Home screen (2x2 quick-action grid).
    val startDestination = if (com.resumeai.pro.data.local.TokenManager.isLoggedIn()) Screen.Home.route else Screen.Auth.route

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(navController = navController)
        }
        composable(Screen.Auth.route) {
            com.resumeai.pro.presentation.auth.AuthScreen(
                onAuthSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Auth.route) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                // Use the Activity-scoped ViewModel when available so OAuth callbacks work
                viewModel = authViewModel ?: androidx.hilt.navigation.compose.hiltViewModel()
            )
        }
        // Main Home Screen — 2x2 quick-action grid
        composable(Screen.Home.route) {
            HomeScreen(navController = navController)
        }
        // Onboarding kept for legacy back-stack references only
        composable(Screen.Onboarding.route) {
            com.resumeai.pro.presentation.onboarding.OnboardingScreen(
                navController = navController,
                onNavigateToPreview = { resumeId ->
                    navController.navigate(Screen.Preview.createRoute(resumeId)) {
                        popUpTo(Screen.Onboarding.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Screen.Builder.route) {
            BuilderScreen(navController = navController)
        }
        composable(Screen.Generation.route) { backStackEntry ->
            val resumeId = backStackEntry.arguments?.getString("resumeId") ?: ""
            GenerationScreen(navController = navController, resumeId = resumeId)
        }
        composable(Screen.Preview.route) { backStackEntry ->
            val resumeId = backStackEntry.arguments?.getString("resumeId") ?: ""
            PreviewScreen(navController = navController, resumeId = resumeId)
        }
        composable(Screen.Templates.route) {
            TemplatesScreen(navController = navController)
        }
        composable(Screen.MyResumes.route) {
            MyResumesScreen(navController = navController)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                navController = navController,
                authViewModel = authViewModel
            )
        }
        composable(Screen.AILoader.route) { backStackEntry ->
            val type = backStackEntry.arguments?.getString("loaderType") ?: "default"
            AILoaderScreen(navController = navController, loaderType = type)
        }
        // Dedicated resume tailoring screen
        composable(Screen.TailorResume.route) {
            TailorResumeScreen(navController = navController)
        }
    }
}
