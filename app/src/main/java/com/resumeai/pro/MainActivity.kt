package com.resumeai.pro

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.resumeai.pro.presentation.auth.AuthViewModel
import com.resumeai.pro.presentation.navigation.NavGraph
import com.resumeai.pro.ui.theme.AntiGravityTheme
import com.resumeai.pro.ui.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // AuthViewModel lives at Activity scope so it survives the Custom Tabs redirect
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val isDarkTheme by themeViewModel.isDarkTheme.collectAsState()

            AntiGravityTheme(darkTheme = isDarkTheme) {
                NavGraph(authViewModel = authViewModel)
            }
        }
    }
}
