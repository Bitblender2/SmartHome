@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.example.smarthome.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val watts = listOf(8, 9, 12, 17, 20)

@Composable
fun SmartLightScreen(onBack: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    var intensity by remember { mutableFloatStateOf(0.8f) }
    var watt by remember { mutableIntStateOf(8) }
    var mode by remember { mutableIntStateOf(0) }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        TopBar(onBack)
        Spacer(Modifier.height(16.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(watts) { w ->
                WattChip("$w watt", selected = w == watt) { watt = w }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Controller",
            Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.Dark,
        )
        Spacer(Modifier.height(6.dp))
        IntensityDial(intensity, onValueChange = { intensity = it })

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ModeButton("Auto", null, mode == 0) { mode = 0 }
            ModeButton("Cool", Icons.Filled.AcUnit, mode == 1) { mode = 1 }
            ModeButton("Day", Icons.Filled.WbSunny, mode == 2) { mode = 2 }
            ModeButton("Night", Icons.Filled.NightsStay, mode == 3) { mode = 3 }
        }

        Spacer(Modifier.height(16.dp))
        PowerCard(watt)

        Spacer(Modifier.weight(1f))
        Button(
            onClick = { haptic.performHapticFeedback(HapticFeedbackType.Confirm) },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Dark, contentColor = Color.White),
        ) {
            Text("Add new device", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TopBar(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, onBack)
        Text(
            "Smart Light",
            Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.Dark,
        )
        RoundIconButton(Icons.Filled.MoreVert, onClick = { })
    }
}

@Composable
private fun WattChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (selected) AppColors.Dark else Color.White)
            .then(if (selected) Modifier else Modifier.border(BorderStroke(1.dp, AppColors.Track), RoundedCornerShape(10.dp)))
            .clickable {
                if (!selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else AppColors.Dark,
        )
    }
}

private const val START_ANGLE = 135f
private const val SWEEP = 270f

/** 270° dial. Drag or tap anywhere on it to set the intensity (0f..1f). */
@Composable
private fun IntensityDial(value: Float, onValueChange: (Float) -> Unit) {
    val haptic = LocalHapticFeedback.current
    var lastStep by remember { mutableIntStateOf((value * 20).roundToInt()) }
    // A light tick every 5% as the dial moves.
    val onChange: (Float) -> Unit = { v ->
        val step = (v * 20).roundToInt()
        if (step != lastStep) {
            lastStep = step
            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
        onValueChange(v)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(250.dp)
                .pointerInput(Unit) {
                    fun update(pos: Offset) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val deg = Math.toDegrees(atan2(pos.y - c.y, pos.x - c.x).toDouble()).toFloat()
                        val rel = ((deg - START_ANGLE) % 360f + 360f) % 360f
                        onChange(
                            when {
                                rel <= SWEEP -> rel / SWEEP
                                rel > SWEEP + (360f - SWEEP) / 2f -> 0f
                                else -> 1f
                            },
                        )
                    }
                    detectTapGestures { update(it) }
                }
                .pointerInput(Unit) {
                    fun update(pos: Offset) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val deg = Math.toDegrees(atan2(pos.y - c.y, pos.x - c.x).toDouble()).toFloat()
                        val rel = ((deg - START_ANGLE) % 360f + 360f) % 360f
                        onChange(
                            when {
                                rel <= SWEEP -> rel / SWEEP
                                rel > SWEEP + (360f - SWEEP) / 2f -> 0f
                                else -> 1f
                            },
                        )
                    }
                    detectDragGestures(
                        onDragStart = { update(it) },
                        onDragEnd = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) },
                    ) { change, _ ->
                        update(change.position)
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                val pad = stroke + 6.dp.toPx()
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                val topLeft = Offset(pad, pad)

                drawArc(
                    color = AppColors.Track, startAngle = START_ANGLE, sweepAngle = SWEEP,
                    useCenter = false, topLeft = topLeft, size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = AppColors.Accent, startAngle = START_ANGLE, sweepAngle = SWEEP * value,
                    useCenter = false, topLeft = topLeft, size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )

                val radius = arcSize.width / 2f
                val theta = Math.toRadians((START_ANGLE + SWEEP * value).toDouble())
                val handle = Offset(
                    center.x + radius * cos(theta).toFloat(),
                    center.y + radius * sin(theta).toFloat(),
                )
                drawCircle(Color.White, radius = 11.dp.toPx(), center = handle)
                drawCircle(AppColors.Accent, radius = 8.dp.toPx(), center = handle)
            }

            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${(value * 100).roundToInt()}%", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = AppColors.Dark)
                Text("light Intensity", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Dark)
            }
            Text(
                "Min", Modifier.align(Alignment.BottomStart).padding(start = 0.dp, bottom = 22.dp),
                fontSize = 11.sp, color = AppColors.Dark,
            )
            Text(
                "Max", Modifier.align(Alignment.BottomEnd).padding(end = 0.dp, bottom = 22.dp),
                fontSize = 11.sp, color = AppColors.Dark,
            )
        }
    }
}

@Composable
private fun ModeButton(label: String, icon: ImageVector?, selected: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(62.dp).clip(RoundedCornerShape(16.dp))
                .background(if (selected) AppColors.Dark else AppColors.Card)
                .clickable {
                    if (!selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (icon == null) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape)
                        .background(if (selected) Color.White else AppColors.Dark),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("A", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (selected) AppColors.Dark else Color.White)
                }
            } else {
                Icon(icon, null, Modifier.size(26.dp), tint = if (selected) Color.White else AppColors.Dark)
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(label, fontSize = 11.sp, color = AppColors.Muted)
    }
}

@Composable
private fun PowerCard(watt: Int) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Card).padding(16.dp),
    ) {
        Text("Power consumption", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppColors.Dark)
        Text("$watt Watt Smart Light", fontSize = 11.sp, color = AppColors.Muted)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PowerStat(Icons.Filled.Bolt, "5kWh", "Today", Modifier.weight(1f))
            PowerStat(Icons.Filled.Power, "120kWh", "This month", Modifier.weight(1f))
        }
    }
}

@Composable
private fun PowerStat(icon: ImageVector, value: String, label: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(AppColors.Dark),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = Color.White)
        }
        Spacer(Modifier.size(8.dp))
        Column {
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.Dark)
            Text(label, fontSize = 10.sp, color = AppColors.Muted)
        }
    }
}
