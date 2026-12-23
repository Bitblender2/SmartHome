package com.example.smarthome

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.smarthome.ui.AppColors
import com.example.smarthome.ui.HomeScreen
import com.example.smarthome.ui.NotificationsScreen
import com.example.smarthome.ui.rememberWeather
import com.example.smarthome.ui.sampleNotifications
import com.example.smarthome.ui.SmartHomeTheme
import com.example.smarthome.ui.SmartLightScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartHomeTheme {
                Box(Modifier.fillMaxSize().background(AppColors.Surface).systemBarsPadding()) {
                    App()
                }
            }
        }
    }
}

@Composable
private fun App() {
    var showLight by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    val notifications = remember { sampleNotifications() }
    // Held here so the weather isn't reloaded every time you come back to Home.
    var refresh by remember { mutableStateOf(0) }
    val weather = rememberWeather(refresh)

    when {
        showLight -> {
            BackHandler { showLight = false }
            SmartLightScreen(onBack = { showLight = false })
        }
        showNotifications -> {
            BackHandler { showNotifications = false }
            NotificationsScreen(notifications, onBack = { showNotifications = false })
        }
        else -> HomeScreen(
            weather = weather,
            onRefreshWeather = { refresh++ },
            onOpenLight = { showLight = true },
            onOpenNotifications = { showNotifications = true },
            hasUnread = notifications.any { !it.read },
        )
    }
}
