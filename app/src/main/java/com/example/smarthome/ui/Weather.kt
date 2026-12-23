package com.example.smarthome.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/** Used only when location permission is denied or no location is available. */
private const val FALLBACK_LAT = -13.6544 // Dowa, Malawi
private const val FALLBACK_LON = 33.9378

data class Weather(
    val tempC: Int,
    val feelsC: Int,
    val humidity: Int,
    val condition: String,
    val code: Int,
    val isDay: Boolean,
    val airQuality: String,
)

sealed interface WeatherState {
    data object Loading : WeatherState
    data class Ready(val weather: Weather, val approximateLocation: Boolean) : WeatherState
    data object Error : WeatherState
}

/** Asks for location permission, finds the phone's position and loads live weather. */
@Composable
fun rememberWeather(refreshKey: Int): WeatherState {
    val context = LocalContext.current
    var state by remember { mutableStateOf<WeatherState>(WeatherState.Loading) }
    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    var asked by remember { mutableStateOf(granted) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        granted = result.values.any { it }
        asked = true
    }
    LaunchedEffect(Unit) {
        if (!granted) {
            launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }

    LaunchedEffect(granted, asked, refreshKey) {
        if (!asked) return@LaunchedEffect // wait for the permission dialog
        state = WeatherState.Loading
        val location = if (granted) currentLocation(context) else null
        state = try {
            val weather = fetchWeather(
                location?.latitude ?: FALLBACK_LAT,
                location?.longitude ?: FALLBACK_LON,
            )
            WeatherState.Ready(weather, approximateLocation = location == null)
        } catch (e: Exception) {
            WeatherState.Error
        }
    }
    return state
}

private fun hasLocationPermission(context: Context) =
    listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION).any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? {
    val lm = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = lm.getProviders(true).filter { it != LocationManager.PASSIVE_PROVIDER }

    val last = providers
        .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }
    if (last != null) return last

    val provider = providers.firstOrNull() ?: return null
    return withTimeoutOrNull(8_000) {
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(
                    lm, provider, signal, ContextCompat.getMainExecutor(context),
                ) { cont.resume(it) }
            } catch (e: SecurityException) {
                cont.resume(null)
            }
        }
    }
}

private suspend fun fetchWeather(lat: Double, lon: Double): Weather = coroutineScope {
    // Run both requests at the same time; air quality is optional.
    val aqiRequest = async(Dispatchers.IO) {
        var result: Double? = null
        for (attempt in 1..3) {
            result = runCatching {
                getJson(
                    "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=european_aqi",
                ).getJSONObject("current").getDouble("european_aqi")
            }.getOrNull()
            if (result != null) break
            kotlinx.coroutines.delay(1_500)
        }
        result
    }
    val forecast = withContext(Dispatchers.IO) {
        getJson(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,is_day&timezone=auto",
        ).getJSONObject("current")
    }
    val aqi = aqiRequest.await()

    val code = forecast.getInt("weather_code")
    Weather(
        tempC = forecast.getDouble("temperature_2m").roundToInt(),
        feelsC = forecast.getDouble("apparent_temperature").roundToInt(),
        humidity = forecast.getInt("relative_humidity_2m"),
        condition = conditionName(code),
        code = code,
        isDay = forecast.getInt("is_day") == 1,
        airQuality = aqiLabel(aqi),
    )
}

private fun getJson(url: String): JSONObject {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 10_000
    try {
        return JSONObject(conn.inputStream.bufferedReader().readText())
    } finally {
        conn.disconnect()
    }
}

private fun conditionName(code: Int) = when (code) {
    0 -> "Clear"
    1 -> "Mostly clear"
    2 -> "Partly cloudy"
    3 -> "Cloudy"
    45, 48 -> "Foggy"
    in 51..57 -> "Drizzle"
    in 61..67 -> "Rain"
    in 71..77 -> "Snow"
    in 80..82 -> "Showers"
    85, 86 -> "Snow showers"
    in 95..99 -> "Thunderstorm"
    else -> "Unknown"
}

private fun aqiLabel(aqi: Double?) = when {
    aqi == null -> "--"
    aqi < 20 -> "Good"
    aqi < 40 -> "Fair"
    aqi < 60 -> "Moderate"
    aqi < 80 -> "Poor"
    aqi < 100 -> "Very poor"
    else -> "Hazardous"
}

private fun iconFor(w: Weather): ImageVector = when (w.code) {
    0, 1 -> if (w.isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
    in 51..67, in 80..82 -> Icons.Filled.WaterDrop
    in 71..77, 85, 86 -> Icons.Filled.AcUnit
    in 95..99 -> Icons.Filled.Bolt
    else -> Icons.Filled.Cloud
}

@Composable
fun WeatherCard(state: WeatherState, onRefresh: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    if (state is WeatherState.Loading) {
        WeatherSkeleton()
        return
    }
    val weather = (state as? WeatherState.Ready)?.weather
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMMM dd", Locale.getDefault()))

    val headline = weather?.let { "${it.tempC}° C" } ?: "--° C"
    val condition = when (state) {
        is WeatherState.Ready -> state.weather.condition
        WeatherState.Loading -> ""
        WeatherState.Error -> "Can't load · tap to retry"
    }
    val dateLine = if (state is WeatherState.Ready && state.approximateLocation) "$date · default location" else date

    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(AppColors.Dark)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onRefresh()
            }
            .padding(18.dp),
    ) {
        Column {
            Text(headline, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(condition, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(dateLine, color = Color(0xFFBDBDBD), fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                WeatherStat("Feels like", weather?.let { "${it.feelsC}° C" } ?: "--")
                WeatherStat("Humidity", weather?.let { "${it.humidity}%" } ?: "--")
                WeatherStat("Air Quality", weather?.airQuality ?: "--")
            }
        }
        if (weather != null) {
            Box(Modifier.align(Alignment.TopEnd)) {
                Icon(iconFor(weather), null, Modifier.size(56.dp).padding(top = 4.dp), tint = Color(0xFFEDEDED))
                if (weather.code == 2 || weather.code == 3 || weather.code == 1) {
                    Icon(
                        if (weather.isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay,
                        null,
                        Modifier.align(Alignment.TopEnd).size(22.dp),
                        tint = AppColors.Accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherStat(label: String, value: String) {
    Column {
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = Color(0xFFBDBDBD), fontSize = 11.sp)
    }
}

// ---------- Skeleton / shimmer loading ----------

private val SkeletonBase = Color(0xFF3C3C3C)
private val SkeletonHighlight = Color(0xFF5C5C5C)

@Composable
private fun shimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shimmerProgress",
    )
    val width = 500f
    val start = -width + (width * 2 + 600f) * progress
    return Brush.linearGradient(
        colors = listOf(SkeletonBase, SkeletonHighlight, SkeletonBase),
        start = Offset(start, 0f),
        end = Offset(start + width, 0f),
    )
}

@Composable
private fun SkeletonBar(width: Dp, height: Dp, brush: Brush, circle: Boolean = false) {
    Box(
        Modifier.size(width, height)
            .clip(if (circle) CircleShape else RoundedCornerShape(8.dp))
            .background(brush),
    )
}

@Composable
private fun WeatherSkeleton() {
    val brush = shimmerBrush()
    Box(
        Modifier.fillMaxWidth().height(179.dp) // same height as the loaded card, so nothing jumps
            .clip(RoundedCornerShape(22.dp)).background(AppColors.Dark).padding(18.dp),
    ) {
        Column {
            SkeletonBar(96.dp, 30.dp, brush)
            Spacer(Modifier.height(8.dp))
            SkeletonBar(70.dp, 18.dp, brush)
            Spacer(Modifier.height(8.dp))
            SkeletonBar(140.dp, 12.dp, brush)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                repeat(3) {
                    Column {
                        SkeletonBar(56.dp, 10.dp, brush)
                        Spacer(Modifier.height(6.dp))
                        SkeletonBar(40.dp, 11.dp, brush)
                    }
                }
            }
        }
        Box(Modifier.align(Alignment.TopEnd)) {
            SkeletonBar(56.dp, 56.dp, brush, circle = true)
        }
    }
}
