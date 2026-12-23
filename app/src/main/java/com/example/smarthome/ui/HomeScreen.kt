@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.example.smarthome.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tv
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Device(
    val name: String,
    val room: String,
    val subtitle: String,
    val icon: ImageVector,
    on: Boolean,
) {
    var on by mutableStateOf(on)
}

@Composable
fun HomeScreen(
    weather: WeatherState,
    onRefreshWeather: () -> Unit,
    onOpenLight: () -> Unit,
    onOpenNotifications: () -> Unit,
    hasUnread: Boolean,
) {
    val devices = remember {
        mutableStateListOf(
            Device("Smart Light", "Living Room", "4 Lamps", Icons.Filled.Lightbulb, true),
            Device("Smart AC", "Bedroom", "2 Device", Icons.Filled.AcUnit, false),
            Device("Smart TV", "Living Room", "1 Device", Icons.Filled.Tv, false),
            Device("Smart Speaker", "Kitchen", "2 Device", Icons.Filled.Speaker, false),
            Device("Smart Light", "Bedroom", "2 Lamps", Icons.Filled.Lightbulb, false),
            Device("Smart Light", "Kitchen", "3 Lamps", Icons.Filled.Lightbulb, true),
            Device("Smart Speaker", "Living Room", "1 Device", Icons.Filled.Speaker, false),
        )
    }
    val rooms = remember { listOf("Living Room", "Bedroom", "Kitchen") }
    var room by remember { mutableStateOf(rooms.first()) }
    var showDevices by remember { mutableStateOf(true) }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Header(hasUnread, onOpenNotifications)
        Spacer(Modifier.height(16.dp))
        WeatherCard(weather, onRefreshWeather)
        Spacer(Modifier.height(16.dp))
        RoomDeviceToggle(showDevices) { showDevices = it }
        Spacer(Modifier.height(16.dp))

        val shown = if (showDevices) devices else devices.filter { it.room == room }

        if (!showDevices) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rooms) { name ->
                    val count = devices.count { it.room == name && it.on }
                    RoomChip(name, count, selected = name == room) { room = name }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "${shown.size} devices · ${shown.count { it.on }} on",
                fontSize = 12.sp,
                color = AppColors.Muted,
            )
            Spacer(Modifier.height(10.dp))
        }

        if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No devices in this room", color = AppColors.Muted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(shown) { device ->
                    DeviceCard(
                        device = device,
                        showRoom = showDevices,
                        onClick = { if (device.name == "Smart Light") onOpenLight() },
                    )
                }
            }
        }

    }
    BottomBar(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp))
    }
}

@Composable
private fun Header(hasUnread: Boolean, onOpenNotifications: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Hello, Rocky", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AppColors.Dark)
        RoundIconButton(
            icon = Icons.Filled.Notifications,
            onClick = onOpenNotifications,
            badge = hasUnread,
            description = "Notifications",
        )
    }
}

@Composable
private fun RoomDeviceToggle(showDevices: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val colors = ToggleButtonDefaults.colors(
        containerColor = AppColors.Card,
        contentColor = AppColors.Dark,
        checkedContainerColor = AppColors.Dark,
        checkedContentColor = Color.White,
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        ToggleButton(
            checked = !showDevices,
            onCheckedChange = {
                if (showDevices) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onChange(false)
            },
            modifier = Modifier.weight(1f),
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            colors = colors,
        ) { Text("Room", fontWeight = FontWeight.SemiBold) }
        ToggleButton(
            checked = showDevices,
            onCheckedChange = {
                if (!showDevices) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onChange(true)
            },
            modifier = Modifier.weight(1f),
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            colors = colors,
        ) { Text("Devices", fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun RoomChip(name: String, onCount: Int, selected: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (selected) AppColors.Dark else AppColors.Card)
            .clickable {
                if (!selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            name,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else AppColors.Dark,
        )
        if (onCount > 0) {
            Box(
                Modifier.size(18.dp).clip(CircleShape).background(AppColors.Accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("$onCount", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun DeviceCard(device: Device, showRoom: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val selected = device.on
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by animateColorAsState(if (selected) AppColors.Dark else AppColors.Card, effects, label = "card")
    val fg by animateColorAsState(if (selected) Color.White else AppColors.Dark, effects, label = "fg")
    val sub by animateColorAsState(if (selected) Color(0xFFBDBDBD) else AppColors.Muted, effects, label = "sub")

    Column(
        Modifier.fillMaxWidth().aspectRatio(1.05f)
            .clip(RoundedCornerShape(22.dp))
            .background(container)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(device.icon, null, Modifier.size(18.dp), tint = AppColors.Dark)
            }
            VerticalSwitch(device.on) { device.on = it }
        }
        Column {
            Text(device.name, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                if (showRoom) "${device.room} · ${device.subtitle}" else device.subtitle,
                color = sub,
                fontSize = 11.sp,
            )
        }
    }
}

/** Small vertical pill switch: dot at the top = on, at the bottom = off. The dot slides on a spring. */
@Composable
private fun VerticalSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val travel by animateDpAsState(
        targetValue = if (on) 0.dp else 20.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "switchTravel",
    )
    val dot by animateColorAsState(
        if (on) AppColors.Accent else AppColors.Dark,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "switchDot",
    )
    Box(
        Modifier.size(width = 24.dp, height = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .clickable {
                haptic.performHapticFeedback(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onChange(!on)
            }
            .padding(3.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.offset(y = travel).size(18.dp).clip(CircleShape).background(dot))
    }
}

/** Floating, centred pill. Only the active tab expands to show its label. */
@Composable
private fun BottomBar(modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    var selected by remember { mutableStateOf(0) }
    val items = listOf(
        Icons.Filled.Home to "Home",
        Icons.Filled.BarChart to "Stats",
        Icons.Filled.Settings to "Settings",
        Icons.Filled.Person to "Profile",
    )

    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, (icon, label) ->
            val active = index == selected
            Row(
                Modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                    .clip(RoundedCornerShape(50))
                    .background(if (active) Color.White else Color.Transparent)
                    .clickable {
                        if (selected != index) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        selected = index
                    }
                    .padding(horizontal = if (active) 16.dp else 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, label, Modifier.size(22.dp), tint = if (active) AppColors.Accent else Color.White)
                if (active) {
                    Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Dark, maxLines = 1)
                }
            }
        }
    }
}
