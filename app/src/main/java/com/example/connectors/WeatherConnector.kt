package com.example.connectors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.data.local.AppRepository
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    val current: CurrentWeather? = null,
    val hourly: HourlyWeather? = null,
    val daily: DailyWeather? = null,
)

@JsonClass(generateAdapter = true)
data class CurrentWeather(
    @param:Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @param:Json(name = "apparent_temperature") val apparentTemperature: Double = 0.0,
    @param:Json(name = "weather_code") val weatherCode: Int = 0,
    @param:Json(name = "is_day") val isDay: Int = 1,
    @param:Json(name = "relative_humidity_2m") val humidity: Int = 0,
    @param:Json(name = "wind_speed_10m") val windSpeed: Double = 0.0,
    @param:Json(name = "wind_direction_10m") val windDirection: Int = 0,
    @param:Json(name = "surface_pressure") val pressure: Double = 1013.0,
    @param:Json(name = "precipitation") val precipitation: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class HourlyWeather(
    val time: List<String> = emptyList(),
    @param:Json(name = "temperature_2m") val temps: List<Double> = emptyList(),
    @param:Json(name = "weather_code") val codes: List<Int> = emptyList(),
    @param:Json(name = "is_day") val isDay: List<Int> = emptyList(),
    @param:Json(name = "precipitation_probability") val precipProb: List<Int> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class DailyWeather(
    val time: List<String> = emptyList(),
    @param:Json(name = "weather_code") val codes: List<Int> = emptyList(),
    @param:Json(name = "temperature_2m_max") val maxTemps: List<Double> = emptyList(),
    @param:Json(name = "temperature_2m_min") val minTemps: List<Double> = emptyList(),
    @param:Json(name = "precipitation_probability_max") val precipProb: List<Int> = emptyList(),
    @param:Json(name = "uv_index_max") val uvMax: List<Double> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OpenMeteoAirQualityResponse(
    val current: CurrentAirQuality? = null,
)

@JsonClass(generateAdapter = true)
data class CurrentAirQuality(
    @param:Json(name = "us_aqi") val usAqi: Int? = null,
    val pm2_5: Double? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResult>? = null,
)

@JsonClass(generateAdapter = true)
data class GeocodingResult(
    val name: String,
    val country: String? = null,
    val admin1: String? = null,
    val latitude: Double,
    val longitude: Double,
)

@JsonClass(generateAdapter = true)
data class BigDataCloudResponse(
    val city: String? = null,
    val locality: String? = null,
    val principalSubdivision: String? = null,
    val countryName: String? = null,
)

/** Rich parsed forecast payload stored locally for the built-in Pixel Weather screen. */
data class WeatherHourlyPoint(
    val timeLabel: String,
    val tempC: Int,
    val code: Int,
    val isDay: Boolean,
    val precipProb: Int,
)

data class WeatherDailyPoint(
    val dayLabel: String,
    val code: Int,
    val highC: Int,
    val lowC: Int,
    val precipProb: Int,
)

data class WeatherDetailSnapshot(
    val city: String,
    val tempC: Int,
    val feelsLikeC: Int,
    val highC: Int,
    val lowC: Int,
    val code: Int,
    val conditionLabel: String,
    val isDay: Boolean,
    val humidityPct: Int,
    val windKmh: Int,
    val windDirDeg: Int,
    val pressureHpa: Int,
    val precipMm: Double,
    val uvIndex: Double,
    val sunrise: String,
    val sunset: String,
    val usAqi: Int?,
    val updatedAtMs: Long,
    val hourly: List<WeatherHourlyPoint>,
    val daily: List<WeatherDailyPoint>,
) {
    fun toJsonString(): String {
        val o = JSONObject()
        o.put("city", city)
        o.put("tempC", tempC)
        o.put("feelsLikeC", feelsLikeC)
        o.put("highC", highC)
        o.put("lowC", lowC)
        o.put("code", code)
        o.put("conditionLabel", conditionLabel)
        o.put("isDay", isDay)
        o.put("humidityPct", humidityPct)
        o.put("windKmh", windKmh)
        o.put("windDirDeg", windDirDeg)
        o.put("pressureHpa", pressureHpa)
        o.put("precipMm", precipMm)
        o.put("uvIndex", uvIndex)
        o.put("sunrise", sunrise)
        o.put("sunset", sunset)
        if (usAqi != null) o.put("usAqi", usAqi)
        o.put("updatedAtMs", updatedAtMs)

        val hArr = JSONArray()
        hourly.forEach { h ->
            hArr.put(JSONObject().apply {
                put("t", h.timeLabel)
                put("temp", h.tempC)
                put("c", h.code)
                put("d", h.isDay)
                put("p", h.precipProb)
            })
        }
        o.put("hourly", hArr)

        val dArr = JSONArray()
        daily.forEach { d ->
            dArr.put(JSONObject().apply {
                put("t", d.dayLabel)
                put("c", d.code)
                put("hi", d.highC)
                put("lo", d.lowC)
                put("p", d.precipProb)
            })
        }
        o.put("daily", dArr)
        return o.toString()
    }

    companion object {
        fun fromJsonString(raw: String): WeatherDetailSnapshot? {
            if (raw.isBlank()) return null
            return runCatching {
                val o = JSONObject(raw)
                val hArr = o.optJSONArray("hourly") ?: JSONArray()
                val hourly = (0 until hArr.length()).map { i ->
                    val h = hArr.getJSONObject(i)
                    WeatherHourlyPoint(
                        timeLabel = h.optString("t"),
                        tempC = h.optInt("temp"),
                        code = h.optInt("c"),
                        isDay = h.optBoolean("d", true),
                        precipProb = h.optInt("p"),
                    )
                }
                val dArr = o.optJSONArray("daily") ?: JSONArray()
                val daily = (0 until dArr.length()).map { i ->
                    val d = dArr.getJSONObject(i)
                    WeatherDailyPoint(
                        dayLabel = d.optString("t"),
                        code = d.optInt("c"),
                        highC = d.optInt("hi"),
                        lowC = d.optInt("lo"),
                        precipProb = d.optInt("p"),
                    )
                }
                WeatherDetailSnapshot(
                    city = o.optString("city", "Local"),
                    tempC = o.optInt("tempC"),
                    feelsLikeC = o.optInt("feelsLikeC"),
                    highC = o.optInt("highC"),
                    lowC = o.optInt("lowC"),
                    code = o.optInt("code"),
                    conditionLabel = o.optString("conditionLabel", "Clear"),
                    isDay = o.optBoolean("isDay", true),
                    humidityPct = o.optInt("humidityPct"),
                    windKmh = o.optInt("windKmh"),
                    windDirDeg = o.optInt("windDirDeg"),
                    pressureHpa = o.optInt("pressureHpa", 1013),
                    precipMm = o.optDouble("precipMm", 0.0),
                    uvIndex = o.optDouble("uvIndex", 0.0),
                    sunrise = o.optString("sunrise", "06:30"),
                    sunset = o.optString("sunset", "18:30"),
                    usAqi = if (o.has("usAqi") && !o.isNull("usAqi")) o.optInt("usAqi") else null,
                    updatedAtMs = o.optLong("updatedAtMs", 0L),
                    hourly = hourly,
                    daily = daily,
                )
            }.getOrNull()
        }
    }
}

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "temperature_2m,apparent_temperature,weather_code,is_day,relative_humidity_2m,wind_speed_10m,wind_direction_10m,surface_pressure,precipitation",
        @Query("hourly") hourly: String =
            "temperature_2m,weather_code,is_day,precipitation_probability",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,uv_index_max,sunrise,sunset",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") days: Int = 7,
    ): OpenMeteoResponse
}

interface OpenMeteoAirQualityApi {
    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "us_aqi,pm2_5",
    ): OpenMeteoAirQualityResponse
}

interface OpenMeteoGeoApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") query: String,
        @Query("count") count: Int = 5,
    ): GeocodingResponse
}

interface ReverseGeoApi {
    @GET("data/reverse-geocode-client")
    suspend fun reverseGeocode(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("localityLanguage") lang: String = "en",
    ): BigDataCloudResponse
}

class WeatherConnector(
    private val context: Context,
    private val repository: AppRepository,
) : Connector {
    override val id = "weather"
    override val name = "Weather (Open-Meteo)"
    override val supportedBindings = setOf("weather.temperature", "weather.forecast")

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val forecastApi: OpenMeteoForecastApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoForecastApi::class.java)
    }

    private val aqiApi: OpenMeteoAirQualityApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://air-quality-api.open-meteo.com/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoAirQualityApi::class.java)
    }

    private val geoApi: OpenMeteoGeoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeoApi::class.java)
    }

    private val reverseGeoApi: ReverseGeoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.bigdatacloud.net/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ReverseGeoApi::class.java)
    }

    fun hasCoarseLocation(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasFineLocation(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private suspend fun getBestLocation(): Location? {
        if (!hasCoarseLocation() && !hasFineLocation()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val lastKnown = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        if (lastKnown != null && (System.currentTimeMillis() - lastKnown.time) < 5 * 60_000L) {
            return lastKnown
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val activeProvider = when {
                hasFineLocation() && runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.GPS_PROVIDER
                runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.NETWORK_PROVIDER
                runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.GPS_PROVIDER
                else -> null
            }
            if (activeProvider != null) {
                val fresh = withTimeoutOrNull(6_000L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        runCatching {
                            lm.getCurrentLocation(
                                activeProvider,
                                signal,
                                ContextCompat.getMainExecutor(context),
                            ) { location ->
                                if (cont.isActive) cont.resume(location)
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (fresh != null) return fresh
            }
        }
        return lastKnown
    }

    private suspend fun resolveCityName(lat: Double, lon: Double, fallbackName: String?): String {
        val fromGeocoder = withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale.getDefault())
            val addr: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        runCatching {
                            geocoder.getFromLocation(lat, lon, 1) { addresses ->
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
            }
            addr?.locality?.takeIf { it.isNotBlank() }
                ?: addr?.subAdminArea?.takeIf { it.isNotBlank() }
                ?: addr?.adminArea?.takeIf { it.isNotBlank() }
                ?: addr?.countryName?.takeIf { it.isNotBlank() }
        }
        if (!fromGeocoder.isNullOrBlank()) return fromGeocoder

        val fromCloud = runCatching {
            val res = reverseGeoApi.reverseGeocode(lat, lon)
            res.city?.takeIf { it.isNotBlank() }
                ?: res.locality?.takeIf { it.isNotBlank() }
                ?: res.principalSubdivision?.takeIf { it.isNotBlank() }
                ?: res.countryName?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (!fromCloud.isNullOrBlank()) return fromCloud

        val cleanFallback = fallbackName?.takeIf {
            it.isNotBlank() && !it.startsWith("Current (") &&
                !Regex("^-?\\d+\\.\\d+\\s*,\\s*-?\\d+\\.\\d+$").matches(it.trim())
        }
        return cleanFallback ?: "Local Area"
    }

    suspend fun tryUseDeviceLocation(): Result<String> {
        if (!hasCoarseLocation() && !hasFineLocation()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }
        val loc = getBestLocation()
            ?: return Result.failure(IllegalStateException("No location fix available yet — search a city manually"))
        val current = repository.preferences.current()
        val city = resolveCityName(loc.latitude, loc.longitude, current.weatherCityName)
        repository.preferences.setWeatherLocation(city, loc.latitude, loc.longitude, autoTrack = true)
        return Result.success(city)
    }

    suspend fun searchCities(query: String): Result<List<GeocodingResult>> = runCatching {
        if (query.trim().length < 2) return@runCatching emptyList()
        geoApi.searchCity(query.trim()).results.orEmpty()
    }

    override suspend fun checkAvailability(): ConnectorStatus {
        val settings = repository.preferences.current()
        val mode = when {
            settings.autoWeatherLocation && hasFineLocation() -> "Fine GPS"
            settings.autoWeatherLocation && hasCoarseLocation() -> "Coarse GPS"
            else -> "Manual city"
        }
        return ConnectorStatus(
            id = id,
            name = name,
            description = "Live temperature, hourly & 7-day forecast, UV, wind, and AQI from Open-Meteo.",
            availability = DataAvailability.READY,
            permissionSummary = "No key needed; optional foreground Fine/Coarse location",
            whatLeavesDevice = "Selected city or foreground coordinates sent to open-meteo.com & reverse geocoder",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = "$mode · Active city: ${settings.weatherCityName}",
            playPolicyNote = "Foreground location only; automatically shows city name and day/night icons.",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        var settings = repository.preferences.current()

        if (settings.autoWeatherLocation && (hasCoarseLocation() || hasFineLocation())) {
            val freshLoc = getBestLocation()
            if (freshLoc != null) {
                val movedSignificantly = kotlin.math.abs(freshLoc.latitude - settings.weatherLat) > 0.015 ||
                    kotlin.math.abs(freshLoc.longitude - settings.weatherLon) > 0.015
                if (movedSignificantly || settings.hasRawCoordsCityName) {
                    val city = resolveCityName(freshLoc.latitude, freshLoc.longitude, settings.weatherCityName)
                    repository.preferences.setWeatherLocation(city, freshLoc.latitude, freshLoc.longitude, autoTrack = true)
                    settings = settings.copy(
                        weatherCityName = city,
                        weatherLat = freshLoc.latitude,
                        weatherLon = freshLoc.longitude,
                    )
                }
            }
        } else if (settings.hasRawCoordsCityName) {
            val city = resolveCityName(settings.weatherLat, settings.weatherLon, null)
            repository.preferences.setWeatherLocation(city, settings.weatherLat, settings.weatherLon)
            settings = settings.copy(weatherCityName = city)
        }

        return runCatching {
            val resp = forecastApi.getForecast(settings.weatherLat, settings.weatherLon)
            val aqiResp = runCatching { aqiApi.getAirQuality(settings.weatherLat, settings.weatherLon) }.getOrNull()
            val current = resp.current
            val temp = current?.temperature2m ?: 0.0
            val feels = current?.apparentTemperature ?: temp
            val code = current?.weatherCode ?: 0
            val isDay = (current?.isDay ?: fallbackIsDay()) == 1
            val desc = weatherCodeLabel(code, isDay)

            val hourlyPoints = buildHourlyPoints(resp.hourly)
            val dailyPoints = buildDailyPoints(resp.daily)
            val daily = resp.daily
            val hi = daily?.maxTemps?.firstOrNull()?.toInt() ?: temp.toInt()
            val lo = daily?.minTemps?.firstOrNull()?.toInt() ?: temp.toInt()
            val uv = daily?.uvMax?.firstOrNull() ?: 0.0
            val sunrise = daily?.sunrise?.firstOrNull()?.substringAfter('T', "06:30") ?: "06:30"
            val sunset = daily?.sunset?.firstOrNull()?.substringAfter('T', "18:30") ?: "18:30"

            val snapshot = WeatherDetailSnapshot(
                city = settings.weatherCityName,
                tempC = temp.toInt(),
                feelsLikeC = feels.toInt(),
                highC = hi,
                lowC = lo,
                code = code,
                conditionLabel = desc,
                isDay = isDay,
                humidityPct = current?.humidity ?: 0,
                windKmh = (current?.windSpeed ?: 0.0).toInt(),
                windDirDeg = current?.windDirection ?: 0,
                pressureHpa = (current?.pressure ?: 1013.0).toInt(),
                precipMm = current?.precipitation ?: 0.0,
                uvIndex = uv,
                sunrise = sunrise,
                sunset = sunset,
                usAqi = aqiResp?.current?.usAqi,
                updatedAtMs = now,
                hourly = hourlyPoints,
                daily = dailyPoints,
            )

            repository.preferences.setWeatherCondition(code, desc, isDay, snapshot.toJsonString())

            val forecastLines = dailyPoints.take(3).map { d ->
                "${d.dayLabel} · ${d.highC}° / ${d.lowC}° · ${d.precipProb}% rain"
            }
            val trend = daily?.maxTemps?.map { it.toFloat() }.orEmpty()

            listOf(
                BindingValue(
                    bind = "weather.temperature",
                    displayValue = "${temp.toInt()}°C",
                    numericValue = temp,
                    secondaryText = "$desc · Feels ${feels.toInt()}° in ${settings.weatherCityName}",
                    availability = DataAvailability.READY,
                    updatedAtMs = now,
                ),
                BindingValue(
                    bind = "weather.forecast",
                    displayValue = forecastLines.firstOrNull() ?: desc,
                    secondaryText = settings.weatherCityName,
                    listItems = forecastLines,
                    trendPoints = trend,
                    availability = DataAvailability.READY,
                    updatedAtMs = now,
                ),
            )
        }.getOrElse { err ->
            listOf(
                BindingValue(
                    bind = "weather.temperature",
                    displayValue = "Offline",
                    secondaryText = err.localizedMessage?.take(48) ?: "Weather unreachable",
                    availability = DataAvailability.ERROR,
                    updatedAtMs = now,
                ),
                BindingValue(
                    bind = "weather.forecast",
                    displayValue = "Cached only",
                    secondaryText = "Tap refresh when online",
                    availability = DataAvailability.ERROR,
                    updatedAtMs = now,
                ),
            )
        }
    }

    private fun buildHourlyPoints(hourly: HourlyWeather?): List<WeatherHourlyPoint> {
        if (hourly == null) return emptyList()
        val nowKey = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
        val startIdx = hourly.time.indexOfFirst { it >= nowKey }.coerceAtLeast(0)
        return (startIdx until minOf(hourly.time.size, startIdx + 24)).map { i ->
            val rawTime = hourly.time[i].substringAfter('T', "00:00").take(5)
            val label = if (i == startIdx) "Now" else rawTime
            WeatherHourlyPoint(
                timeLabel = label,
                tempC = hourly.temps.getOrNull(i)?.toInt() ?: 0,
                code = hourly.codes.getOrNull(i) ?: 0,
                isDay = (hourly.isDay.getOrNull(i) ?: 1) == 1,
                precipProb = hourly.precipProb.getOrNull(i) ?: 0,
            )
        }
    }

    private fun buildDailyPoints(daily: DailyWeather?): List<WeatherDailyPoint> {
        if (daily == null) return emptyList()
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        return (0 until minOf(daily.time.size, 7)).map { i ->
            val label = if (i == 0) {
                "Today"
            } else {
                runCatching {
                    val d = parser.parse(daily.time[i])
                    if (d != null) dayFmt.format(d) else daily.time[i].takeLast(5)
                }.getOrDefault(daily.time[i].takeLast(5))
            }
            WeatherDailyPoint(
                dayLabel = label,
                code = daily.codes.getOrNull(i) ?: 0,
                highC = daily.maxTemps.getOrNull(i)?.toInt() ?: 0,
                lowC = daily.minTemps.getOrNull(i)?.toInt() ?: 0,
                precipProb = daily.precipProb.getOrNull(i) ?: 0,
            )
        }
    }

    companion object {
        fun fallbackIsDay(): Boolean {
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return h in 6..18
        }

        fun weatherCodeLabel(code: Int, isDay: Boolean = true): String = when (code) {
            0 -> if (isDay) "Clear sky" else "Clear night"
            1, 2 -> if (isDay) "Partly cloudy" else "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Light drizzle"
            61, 63, 65 -> "Rain"
            71, 73, 75 -> "Snow"
            80, 81, 82 -> "Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Variable"
        }

        fun windDirectionLabel(deg: Int): String {
            val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val idx = (((deg % 360) + 360) % 360 + 22) / 45 % 8
            return dirs[idx]
        }

        fun aqiLabel(aqi: Int?): String = when {
            aqi == null -> "—"
            aqi <= 50 -> "Good"
            aqi <= 100 -> "Moderate"
            aqi <= 150 -> "Sensitive"
            aqi <= 200 -> "Unhealthy"
            else -> "Poor"
        }
    }
}
