package com.example.smokingdetect

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.smokingdetect.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppViewModel = viewModel()
            val s by vm.settings.collectAsStateWithLifecycle()
            val dark = if (s.followSystemDark) isSystemInDarkTheme() else false
            val activity = LocalContext.current as ComponentActivity
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            AppTheme(dark) {
                val nav = rememberNavController()
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NavHost(nav, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                onCamera = { nav.navigate("camera") },
                                onGallery = { nav.navigate("gallery") },
                                onHistory = { nav.navigate("history") },
                                onInfo = { nav.navigate("info") },
                                onSettings = { nav.navigate("settings") },
                            )
                        }
                        composable("camera") {
                            CameraScreen(
                                onStop = { nav.popBackStack("home", false) },
                                onSettings = { nav.navigate("settings") },
                                onHistory = { nav.navigate("history") },
                            )
                        }
                        composable("gallery") { GalleryScreen(onBack = { nav.popBackStack() }) }
                        composable("history") { HistoryScreen(onBack = { nav.popBackStack() }) }
                        composable("info") { ModelInfoScreen(onBack = { nav.popBackStack() }) }
                        composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
                    }
                }
            }
        }
    }
}
