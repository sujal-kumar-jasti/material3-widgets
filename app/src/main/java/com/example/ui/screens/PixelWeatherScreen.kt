package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectors.GeocodingResult
import com.example.connectors.WeatherConnector
import com.example.connectors.WeatherDetailSnapshot
import com.example.connectors.WeatherHourlyPoint
import com.example.core.model.BindingValue
import com.example.data.local.UserSettings
import com.example.ui.components.PaletteSelectorRow
import com.example.ui.components.ShapeSelectorRow
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.WidgetShapeStyle
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.abs

private fun skyGradientColors(code: Int, isDay: Boolean): List<Color> = when {
    !isDay && code in listOf(95, 96, 99) -> listOf(Color(0xFF141326), Color(0xFF232542), Color(0xFF1A1B2E))
    !isDay && code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> listOf(Color(0xFF101B2E), Color(0xFF1B2B44), Color(0xFF263B59))
    !isDay -> listOf(Color(0xFF0E1330), Color(0xFF1C234B), Color(0xFF2E3168))
    code == 0 -> listOf(Color(0xFF2F80ED), Color(0xFF56A0F5), Color(0xFF9ACAF9))
    code in listOf(1, 2) -> listOf(Color(0xFF3A7BD5), Color(0xFF6EA3E6), Color(0xFFB3CEF0))
    code in listOf(3, 45, 48) -> listOf(Color(0xFF546E7A), Color(0xFF78909C), Color(0xFF90A4AE))
    code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> listOf(Color(0xFF2C3E50), Color(0xFF4CA1AF), Color(0xFF607D8B))
    code in listOf(71, 73, 75) -> listOf(Color(0xFF607D8B), Color(0xFF90A4AE), Color(0xFFCFD8DC))
    code in listOf(95, 96, 99) -> listOf(Color(0xFF232526), Color(0xFF414345), Color(0xFF2C3E50))
    else -> listOf(Color(0xFF3A7BD5), Color(0xFF6EA3E6), Color(0xFFA9CAF2))
}

private fun pixelWeatherIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
    0 -> if (isDay) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode
    1, 2 -> if (isDay) Icons.Outlined.WbCloudy else Icons.Outlined.NightsStay
    3, 45, 48 -> Icons.Outlined.Cloud
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Outlined.Grain
    71, 73, 75 -> Icons.Outlined.AcUnit
    95, 96, 99 -> Icons.Outlined.Thunderstorm
    else -> if (isDay) Icons.Outlined.WbCloudy else Icons.Outlined.NightsStay
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PixelWeatherScreen(
    settings: UserSettings,
    bindings: Map<String, BindingValue>,
    palette: PixelPalette,
    cityResults: List<GeocodingResult>,
    citySearching: Boolean,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefreshWeather: () -> Unit,
    onUseDeviceLocation: () -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectCity: (GeocodingResult) -> Unit,
    onSelectWeatherShape: (String) -> Unit,
    onSelectWeatherColor: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val snapshot = remember(settings.weatherDetailJson) {
        WeatherDetailSnapshot.fromJsonString(settings.weatherDetailJson)
    }
    val cityDisplay = snapshot?.city?.takeIf { it.isNotBlank() }
        ?: if (settings.hasRawCoordsCityName) "Updating city…" else settings.weatherCityName.substringBefore(',')
    val isDay = snapshot?.isDay ?: settings.weatherIsDay
    val code = snapshot?.code ?: settings.weatherConditionCode
    val tempDisplay = snapshot?.let { "${it.tempC}°" }
        ?: (bindings["weather.temperature"]?.displayValue?.replace("C", "")?.replace("F", "") ?: "—")
    val conditionLabel = snapshot?.conditionLabel
        ?: WeatherConnector.weatherCodeLabel(code, isDay)
    val skyColors = remember(code, isDay) { skyGradientColors(code, isDay) }
    val fg = Color(0xFFF7FAFF)
    val fgMuted = Color(0xFFD5E2F5)
    val tileGlass = Color.White.copy(alpha = if (isDay) 0.18f else 0.11f)

    var showCitySheet by remember { mutableStateOf(false) }
    var showShapeSheet by remember { mutableStateOf(false) }
    var cityQuery by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(skyColors)),
    ) {
        // Subtle ambient night stars or soft solar glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!isDay) {
                val starCoords = listOf(
                    0.12f to 0.08f, 0.28f to 0.14f, 0.44f to 0.06f, 0.67f to 0.11f,
                    0.83f to 0.09f, 0.91f to 0.21f, 0.18f to 0.25f, 0.56f to 0.19f,
                    0.74f to 0.28f, 0.07f to 0.34f, 0.38f to 0.30f, 0.88f to 0.37f,
                )
                starCoords.forEachIndexed { idx, (fx, fy) ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 3 == 0) 0.65f else 0.35f),
                        radius = if (idx % 4 == 0) 3.2f else 2f,
                        center = Offset(size.width * fx, size.height * fy),
                    )
                }
            } else if (code in 0..2) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF3B0).copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.14f),
                        radius = size.width * 0.55f,
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.82f, size.height * 0.14f),
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 42.dp,
                bottom = 48.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("weather_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = fg,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tileGlass)
                            .clickable { showCitySheet = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("weather_city_picker_chip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        Text(
                            text = cityDisplay,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onRefreshWeather,
                        modifier = Modifier.testTag("weather_refresh_button"),
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = fg, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather", tint = fg)
                        }
                    }
                }
            }

            // Hero Weather Display
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(OrganicShapePaths.composeShapeFor(settings.shapeForWidget("pebble_weather")))
                            .background(tileGlass),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = pixelWeatherIcon(code, isDay),
                            contentDescription = conditionLabel,
                            tint = if (!isDay && code in 0..2) Color(0xFFDCE4FF) else if (isDay && code in 0..1) Color(0xFFFFD966) else fg,
                            modifier = Modifier.size(54.dp),
                        )
                    }

                    Text(
                        text = tempDisplay,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = OutfitFontFamily,
                            fontSize = 84.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 86.sp,
                        ),
                        color = fg,
                    )

                    Text(
                        text = conditionLabel,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily),
                        color = fg,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (snapshot != null) {
                            WeatherHeroPill("H: ${snapshot.highC}°  L: ${snapshot.lowC}°", fg, tileGlass)
                            WeatherHeroPill("Feels ${snapshot.feelsLikeC}°", fg, tileGlass)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tileGlass)
                                .clickable { showShapeSheet = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("weather_widget_shape_chip"),
                        ) {
                            Text(
                                text = "Widget: ${WidgetShapeStyle.fromId(settings.shapeForWidget("pebble_weather")).label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = fg,
                            )
                        }
                    }
                }
            }

            // Hourly 24h Forecast Strip (uses per-hour isDay for moon vs sun!)
            val hourly = snapshot?.hourly.orEmpty()
            if (hourly.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Hourly forecast",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                            color = fg,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(hourly) { pt ->
                                HourlyForecastPill(point = pt, fg = fg, fgMuted = fgMuted, bg = tileGlass)
                            }
                        }
                    }
                }
            }

            // 7-Day Forecast (open hairline rows, no boxy card!)
            val daily = snapshot?.daily.orEmpty()
            if (daily.isNotEmpty()) {
                val weekMin = daily.minOf { it.lowC }
                val weekMax = daily.maxOf { it.highC }.coerceAtLeast(weekMin + 1)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .background(tileGlass)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "7-day forecast",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                            color = fg,
                        )
                        daily.forEachIndexed { idx, day ->
                            if (idx > 0) {
                                HorizontalDivider(color = fg.copy(alpha = 0.14f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = day.dayLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = fg,
                                    modifier = Modifier.width(54.dp),
                                )
                                Icon(
                                    imageVector = pixelWeatherIcon(day.code, isDay = true),
                                    contentDescription = WeatherConnector.weatherCodeLabel(day.code, true),
                                    tint = fg,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (day.precipProb > 0) "${day.precipProb}%" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB3E5FC),
                                    modifier = Modifier.width(34.dp),
                                )
                                Text(
                                    text = "${day.lowC}°",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = fgMuted,
                                    modifier = Modifier.width(32.dp),
                                )
                                ThermalRangeBar(
                                    low = day.lowC,
                                    high = day.highC,
                                    weekMin = weekMin,
                                    weekMax = weekMax,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${day.highC}°",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg,
                                    modifier = Modifier.width(32.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Expressive floating metric tiles (2x3 organic grid)
            if (snapshot != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            WeatherMetricTile(
                                icon = Icons.Outlined.WaterDrop,
                                label = "Humidity",
                                value = "${snapshot.humidityPct}%",
                                hint = if (snapshot.humidityPct > 70) "Humid air" else "Comfortable",
                                fg = fg,
                                fgMuted = fgMuted,
                                bg = tileGlass,
                                modifier = Modifier.weight(1f),
                            )
                            WeatherMetricTile(
                                icon = Icons.Outlined.Air,
                                label = "Wind",
                                value = "${snapshot.windKmh} km/h",
                                hint = WeatherConnector.windDirectionLabel(snapshot.windDirDeg),
                                fg = fg,
                                fgMuted = fgMuted,
                                bg = tileGlass,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            WeatherMetricTile(
                                icon = Icons.Outlined.WbSunny,
                                label = "UV Index",
                                value = String.format("%.1f", snapshot.uvIndex),
                                hint = when {
                                    snapshot.uvIndex < 3 -> "Low"
                                    snapshot.uvIndex < 6 -> "Moderate"
                                    snapshot.uvIndex < 8 -> "High"
                                    else -> "Very High"
                                },
                                fg = fg,
                                fgMuted = fgMuted,
                                bg = tileGlass,
                                modifier = Modifier.weight(1f),
                            )
                            WeatherMetricTile(
                                icon = Icons.Outlined.Speed,
                                label = "Pressure",
                                value = "${snapshot.pressureHpa}",
                                hint = "hPa",
                                fg = fg,
                                fgMuted = fgMuted,
                                bg = tileGlass,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            WeatherMetricTile(
                                icon = Icons.Outlined.Grain,
                                label = "Precip",
                                value = "${snapshot.precipMm} mm",
                                hint = "Current hour",
                                fg = fg,
                                fgMuted = fgMuted,
                                bg = tileGlass,
                                modifier = Modifier.weight(1f),
                            )
                            WeatherMetricTile(
                                icon = Icons.Outlined.Cloud,
                                label = "Air Quality",
                                value = snapshot.usAqi?.toString() ?: "—",
                                hint = WeatherConnector.aqiLabel(snapshot.usAqi),
                                fg = fg,
                                fgMuted = fgMuted,
                                bg = tileGlass,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Sunrise / Sunset arc tile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(tileGlass)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Sunrise", style = MaterialTheme.typography.labelSmall, color = fgMuted)
                                Text(
                                    snapshot.sunrise.ifBlank { "—" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                                    color = fg,
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(48.dp),
                            ) {
                                drawArc(
                                    color = fg.copy(alpha = 0.25f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = Offset(8f, 10f),
                                    size = Size(size.width - 16f, (size.height - 10f) * 2f),
                                    style = Stroke(width = 4f, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = if (isDay) Color(0xFFFFD966) else Color(0xFFB3C7FF),
                                    startAngle = 180f,
                                    sweepAngle = if (isDay) 105f else 180f,
                                    useCenter = false,
                                    topLeft = Offset(8f, 10f),
                                    size = Size(size.width - 16f, (size.height - 10f) * 2f),
                                    style = Stroke(width = 5f, cap = StrokeCap.Round),
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Sunset", style = MaterialTheme.typography.labelSmall, color = fgMuted)
                                Text(
                                    snapshot.sunset.ifBlank { "—" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily),
                                    color = fg,
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(tileGlass)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.WbTwilight, contentDescription = null, tint = fg, modifier = Modifier.size(32.dp))
                        Text("Tap refresh to load full hourly & 7-day forecast", style = MaterialTheme.typography.bodyMedium, color = fg)
                        Button(onClick = onRefreshWeather) {
                            Text("Load Forecast")
                        }
                    }
                }
            }

            // Location quick action
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onUseDeviceLocation,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Use GPS", color = fg)
                    }
                    OutlinedButton(
                        onClick = { showCitySheet = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Switch City", color = fg)
                    }
                }
            }
        }
    }

    if (showCitySheet) {
        ModalBottomSheet(onDismissRequest = { showCitySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Choose Weather City", style = MaterialTheme.typography.headlineSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cityQuery,
                        onValueChange = { cityQuery = it },
                        label = { Text("Search city name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onSearchCity(cityQuery) }) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search city")
                    }
                }
                if (citySearching) {
                    Text("Searching…", style = MaterialTheme.typography.labelSmall)
                }
                cityResults.forEach { res ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCity(res)
                                cityQuery = ""
                                showCitySheet = false
                            },
                    ) {
                        Text(
                            text = listOfNotNull(res.name, res.admin1, res.country).joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
                Button(
                    onClick = {
                        onUseDeviceLocation()
                        showCitySheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Use Current Location")
                }
            }
        }
    }

    if (showShapeSheet) {
        ModalBottomSheet(onDismissRequest = { showShapeSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Customize Weather Widget", style = MaterialTheme.typography.headlineSmall)
                Text("Shape", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ShapeSelectorRow(
                    selectedShapeId = settings.shapeForWidget("pebble_weather"),
                    palette = palette,
                    onSelectShape = { s -> onSelectWeatherShape(s) },
                )
                Text("Widget Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PaletteSelectorRow(
                    selectedPaletteId = settings.colorForWidget("pebble_weather"),
                    onSelectPalette = { p -> onSelectWeatherColor(p) },
                )
                Button(
                    onClick = { showShapeSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) { Text("Done") }
            }
        }
    }
}

@Composable
private fun WeatherHeroPill(text: String, fg: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

@Composable
private fun HourlyForecastPill(
    point: WeatherHourlyPoint,
    fg: Color,
    fgMuted: Color,
    bg: Color,
) {
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bg)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = point.timeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = fgMuted,
            maxLines = 1,
        )
        Icon(
            imageVector = pixelWeatherIcon(point.code, point.isDay),
            contentDescription = WeatherConnector.weatherCodeLabel(point.code, point.isDay),
            tint = if (!point.isDay && point.code in 0..2) Color(0xFFDCE4FF) else if (point.isDay && point.code in 0..1) Color(0xFFFFD966) else fg,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = "${point.tempC}°",
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
            color = fg,
        )
        if (point.precipProb > 0) {
            Text(
                text = "${point.precipProb}%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFFB3E5FC),
            )
        }
    }
}

@Composable
private fun ThermalRangeBar(
    low: Int,
    high: Int,
    weekMin: Int,
    weekMax: Int,
    modifier: Modifier = Modifier,
) {
    val span = (weekMax - weekMin).coerceAtLeast(1).toFloat()
    val startFrac = ((low - weekMin) / span).coerceIn(0f, 1f)
    val endFrac = ((high - weekMin) / span).coerceIn(startFrac + 0.08f, 1f)
    Canvas(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(50)),
    ) {
        drawRoundRect(color = Color.White.copy(alpha = 0.22f))
        val x0 = size.width * startFrac
        val w = (size.width * (endFrac - startFrac)).coerceAtLeast(abs(6f))
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF81D4FA), Color(0xFFFFD54F), Color(0xFFFF8A65)),
                startX = x0,
                endX = x0 + w,
            ),
            topLeft = Offset(x0, 0f),
            size = Size(w, size.height),
        )
    }
}

@Composable
private fun WeatherMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    hint: String,
    fg: Color,
    fgMuted: Color,
    bg: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = fgMuted, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = fgMuted)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
            color = fg,
        )
        Text(hint, style = MaterialTheme.typography.labelSmall, color = fgMuted)
    }
}
