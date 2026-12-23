@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.example.smarthome.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val Dark = Color(0xFF2B2B2B)
    val Card = Color(0xFFE9E9E9)
    val Surface = Color(0xFFFFFFFF)
    val Accent = Color(0xFF1EA7FD)
    val Muted = Color(0xFF8A8A8A)
    val Track = Color(0xFFE3E3E3)
}

private val colors = lightColorScheme(
    primary = AppColors.Dark,
    onPrimary = Color.White,
    background = AppColors.Surface,
    surface = AppColors.Surface,
    onSurface = AppColors.Dark,
)

/** Material 3 Expressive theme: spring-based motion for every Material component. */
@Composable
fun SmartHomeTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        shapes = Shapes(),
        typography = Typography(),
        content = content,
    )
}
