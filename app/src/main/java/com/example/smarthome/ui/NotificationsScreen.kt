package com.example.smarthome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class AppNotification(
    val title: String,
    val body: String,
    val time: String,
    val icon: ImageVector,
    read: Boolean = false,
) {
    var read by mutableStateOf(read)
}

fun sampleNotifications() = mutableStateListOf(
    AppNotification("Smart Light turned on", "Living Room · 4 lamps at 80%", "2 min ago", Icons.Filled.Lightbulb),
    AppNotification("Smart AC left running", "Bedroom AC has been on for 3 hours", "25 min ago", Icons.Filled.AcUnit),
    AppNotification("Air quality is good", "Outdoor air quality improved this morning", "1 hr ago", Icons.Filled.Air, read = true),
    AppNotification("Energy report", "You used 5 kWh today, 12% less than yesterday", "3 hr ago", Icons.Filled.Bolt, read = true),
    AppNotification("Smart Speaker connected", "Kitchen speaker is back online", "Yesterday", Icons.Filled.Speaker, read = true),
)

@Composable
fun NotificationsScreen(notifications: List<AppNotification>, onBack: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, onBack)
            Text(
                "Notifications",
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.Dark,
            )
            RoundIconButton(Icons.Filled.DoneAll, onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                notifications.forEach { it.read = true }
            })
        }
        Spacer(Modifier.height(16.dp))

        val unread = notifications.count { !it.read }
        Text(
            if (unread == 0) "You're all caught up" else "$unread unread",
            fontSize = 12.sp,
            color = AppColors.Muted,
        )
        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(notifications) { n -> NotificationRow(n) }
        }
    }
}

@Composable
private fun NotificationRow(n: AppNotification) {
    val haptic = LocalHapticFeedback.current
    val unread = !n.read
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (unread) AppColors.Dark else AppColors.Card)
            .clickable {
                if (!n.read) haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                n.read = true
            }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(n.icon, null, Modifier.size(20.dp), tint = AppColors.Dark)
        }
        Column(Modifier.weight(1f)) {
            Text(
                n.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (unread) Color.White else AppColors.Dark,
            )
            Text(
                n.body,
                fontSize = 12.sp,
                color = if (unread) Color(0xFFBDBDBD) else AppColors.Muted,
            )
            Spacer(Modifier.height(4.dp))
            Text(n.time, fontSize = 10.sp, color = if (unread) Color(0xFF9A9A9A) else AppColors.Muted)
        }
        if (unread) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(AppColors.Accent))
        }
    }
}
