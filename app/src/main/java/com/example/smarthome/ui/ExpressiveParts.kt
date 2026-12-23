@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.example.smarthome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Round grey icon button built on Material 3 Expressive's IconButton:
 * its shape morphs while pressed and it uses the theme's spring motion.
 * [badge] draws the small blue "unread" dot.
 */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    badge: Boolean = false,
    description: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    Box(modifier) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            },
            modifier = Modifier.size(size),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = AppColors.Card,
                contentColor = AppColors.Dark,
            ),
        ) {
            Icon(icon, contentDescription = description, Modifier.size(20.dp))
        }
        if (badge) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(8.dp)
                    .clip(CircleShape).background(AppColors.Accent),
            )
        }
    }
}
