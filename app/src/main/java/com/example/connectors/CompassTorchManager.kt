package com.example.connectors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.data.local.AppRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CompassSensorSample(
    val azimuthDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val magneticMicroTesla: Float = 0f,
    val source: String = "none",
)

/**
 * Hardware compass sensor-fusion engine + CameraManager torch toggle helper.
 * Priority:
 *  1) TYPE_ROTATION_VECTOR (6-axis/9-axis fused)
 *  2) TYPE_GEOMAGNETIC_ROTATION_VECTOR (low-power gyro-free — reliable in background & on wake)
 *  3) TYPE_ACCELEROMETER + TYPE_MAGNETIC_FIELD fallback (with low-pass gravity smoothing)
 *
 * Requires zero dangerous permissions.
 */
object CompassTorchManager {
    private const val LOW_PASS_ALPHA = 0.25f
    private const val ANGLE_SMOOTH_ALPHA = 0.22f

    fun normalizeDegrees(degrees: Float): Float {
        if (degrees.isNaN() || degrees.isInfinite()) return 0f
        return ((degrees % 360f) + 360f) % 360f
    }

    fun cardinalDirection(degrees: Float): String {
        val norm = normalizeDegrees(degrees)
        return when {
            norm < 22.5f || norm >= 337.5f -> "N"
            norm < 67.5f -> "NE"
            norm < 112.5f -> "E"
            norm < 157.5f -> "SE"
            norm < 202.5f -> "S"
            norm < 247.5f -> "SW"
            norm < 292.5f -> "W"
            else -> "NW"
        }
    }

    /**
     * Computes the circular mean of angles in degrees so headings near 359° and 1° average to 0° (not 180°).
     */
    internal fun circularMeanDegrees(angles: List<Float>): Float {
        val valid = angles.filter { !it.isNaN() && !it.isInfinite() }
        if (valid.isEmpty()) return 0f
        var sumSin = 0.0
        var sumCos = 0.0
        for (deg in valid) {
            val rad = deg * PI / 180.0
            sumSin += sin(rad)
            sumCos += cos(rad)
        }
        return normalizeDegrees(Math.toDegrees(atan2(sumSin, sumCos)).toFloat())
    }

    /**
     * Smoothly interpolates toward [target] using the shortest arc around 0°/360°.
     */
    internal fun smoothAngleDegrees(current: Float, target: Float, alpha: Float = ANGLE_SMOOTH_ALPHA): Float {
        val c = normalizeDegrees(current)
        val t = normalizeDegrees(target)
        var delta = t - c
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return normalizeDegrees(c + delta * alpha.coerceIn(0f, 1f))
    }

    internal fun safeRotationMatrixFromVector(rotMatrix: FloatArray, values: FloatArray) {
        val vec = if (values.size > 4) values.copyOf(4) else values
        SensorManager.getRotationMatrixFromVector(rotMatrix, vec)
    }

    internal fun calculateAzimuthFromMatrix(
        inR: FloatArray,
        displayRotation: Int,
        outR: FloatArray,
        outOri: FloatArray,
    ): Float {
        when (displayRotation) {
            Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(inR, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, outR)
            Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(inR, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, outR)
            Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(inR, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, outR)
            else -> System.arraycopy(inR, 0, outR, 0, inR.size.coerceAtMost(outR.size))
        }
        SensorManager.getOrientation(outR, outOri)
        return normalizeDegrees(Math.toDegrees(outOri[0].toDouble()).toFloat())
    }

    private fun currentDisplayRotation(context: Context): Int {
        val dm = context.getSystemService(DisplayManager::class.java)
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    private fun lowPass(input: FloatArray, output: FloatArray?): FloatArray {
        val src = if (input.size >= 3) input else return output ?: FloatArray(3)
        if (output == null) return floatArrayOf(src[0], src[1], src[2])
        for (i in 0..2) {
            output[i] = output[i] + LOW_PASS_ALPHA * (src[i] - output[i])
        }
        return output
    }

    fun hasCompassHardware(context: Context): Boolean {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        return sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            sm.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) != null ||
            (sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null && sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
    }

    /**
     * Captures a fresh, settled heading snapshot within 2.5 seconds.
     * Registers TYPE_GEOMAGNETIC_ROTATION_VECTOR (gyro-free, background-safe), TYPE_ROTATION_VECTOR,
     * AND ACCELEROMETER + MAGNETIC_FIELD concurrently so devices that starve gyro-backed sensors in
     * background still report a live, accurate heading immediately.
     */
    suspend fun readOneShotHeading(context: Context): Float? {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return null
        val geoRotSensor = sm.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val hasAccelMag = accelSensor != null && magSensor != null
        if (geoRotSensor == null && rotSensor == null && !hasAccelMag) return null

        val mainHandler = Handler(Looper.getMainLooper())
        val startedAtMs = System.currentTimeMillis()
        val fusedSamples = mutableListOf<Float>()
        val fallbackSamples = mutableListOf<Float>()

        val settled = withTimeoutOrNull(2500L) {
            suspendCancellableCoroutine<Float?> { cont ->
                val rotMatrix = FloatArray(9)
                val remapped = FloatArray(9)
                val orientation = FloatArray(3)
                var gravity: FloatArray? = null
                var geomag: FloatArray? = null
                var fusedSeen = false
                var reliableFusedCount = 0
                var done = false

                lateinit var listener: SensorEventListener
                fun finishWith(samples: List<Float>) {
                    if (done || samples.isEmpty()) return
                    done = true
                    sm.unregisterListener(listener)
                    if (cont.isActive) cont.resume(circularMeanDegrees(samples))
                }

                listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        if (done) return
                        val elapsed = System.currentTimeMillis() - startedAtMs
                        val rotation = currentDisplayRotation(context)
                        val isReliable = event.accuracy != SensorManager.SENSOR_STATUS_UNRELIABLE

                        when (event.sensor.type) {
                            Sensor.TYPE_ROTATION_VECTOR,
                            Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR,
                            -> {
                                runCatching {
                                    safeRotationMatrixFromVector(rotMatrix, event.values)
                                    val deg = calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation)
                                    if (!deg.isNaN()) {
                                        fusedSeen = true
                                        // Skip the very first sample if others follow — often a stale wake-up buffer entry.
                                        if (fusedSamples.isEmpty() && elapsed < 120L) {
                                            fusedSamples.add(deg)
                                            return
                                        }
                                        fusedSamples.add(deg)
                                        if (isReliable) reliableFusedCount++
                                        if ((reliableFusedCount >= 3 && elapsed >= 220L) ||
                                            fusedSamples.size >= 6 ||
                                            elapsed >= 1100L
                                        ) {
                                            val trimmed = if (fusedSamples.size >= 3) fusedSamples.drop(1) else fusedSamples
                                            finishWith(trimmed)
                                        }
                                    }
                                }
                            }
                            Sensor.TYPE_ACCELEROMETER -> {
                                gravity = lowPass(event.values, gravity)
                                val g = gravity
                                val m = geomag
                                if (!fusedSeen && g != null && m != null && elapsed >= 180L) {
                                    if (SensorManager.getRotationMatrix(rotMatrix, null, g, m)) {
                                        val deg = calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation)
                                        if (!deg.isNaN()) fallbackSamples.add(deg)
                                    }
                                }
                            }
                            Sensor.TYPE_MAGNETIC_FIELD -> {
                                geomag = lowPass(event.values, geomag)
                                val g = gravity
                                val m = geomag
                                if (!fusedSeen && g != null && m != null && elapsed >= 180L) {
                                    if (SensorManager.getRotationMatrix(rotMatrix, null, g, m)) {
                                        val deg = calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation)
                                        if (!deg.isNaN()) fallbackSamples.add(deg)
                                    }
                                }
                            }
                        }

                        // If no fused sensor emitted within 320ms and accel+mag produced settled samples, use them.
                        if (!done && !fusedSeen && fallbackSamples.size >= 4 && elapsed >= 450L) {
                            finishWith(fallbackSamples.takeLast(3))
                        } else if (!done && elapsed >= 1400L) {
                            when {
                                fusedSamples.isNotEmpty() -> finishWith(fusedSamples)
                                fallbackSamples.isNotEmpty() -> finishWith(fallbackSamples)
                            }
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }

                // Register gyro-free geomagnetic rotation vector FIRST (works reliably when screen wakes).
                geoRotSensor?.let {
                    sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler)
                }
                rotSensor?.let {
                    sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler)
                }
                if (hasAccelMag) {
                    sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI, mainHandler)
                    sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI, mainHandler)
                }
                cont.invokeOnCancellation {
                    done = true
                    sm.unregisterListener(listener)
                }
            }
        }

        return settled ?: when {
            fusedSamples.isNotEmpty() -> circularMeanDegrees(fusedSamples)
            fallbackSamples.isNotEmpty() -> circularMeanDegrees(fallbackSamples)
            else -> null
        }
    }

    fun azimuthFlow(context: Context): Flow<Float> = callbackFlow {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val geoRotSensor = sm?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val accelSensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val hasAccelMag = accelSensor != null && magSensor != null
        if (sm == null || (rotSensor == null && geoRotSensor == null && !hasAccelMag)) {
            trySend(0f)
            awaitClose { }
            return@callbackFlow
        }

        val rotMatrix = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var gravity: FloatArray? = null
        var geomag: FloatArray? = null
        var smoothed: Float? = null
        var lastFusedMs = 0L

        fun emitHeading(rawDeg: Float) {
            if (rawDeg.isNaN()) return
            val next = smoothed?.let { smoothAngleDegrees(it, rawDeg) } ?: normalizeDegrees(rawDeg)
            smoothed = next
            trySend(next)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                val rotation = currentDisplayRotation(context)
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        runCatching {
                            safeRotationMatrixFromVector(rotMatrix, event.values)
                            val deg = calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation)
                            lastFusedMs = now
                            emitHeading(deg)
                        }
                    }
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        if (rotSensor == null || now - lastFusedMs > 350L) {
                            runCatching {
                                safeRotationMatrixFromVector(rotMatrix, event.values)
                                val deg = calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation)
                                lastFusedMs = now
                                emitHeading(deg)
                            }
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        gravity = lowPass(event.values, gravity)
                        if (now - lastFusedMs > 500L) {
                            val g = gravity
                            val m = geomag
                            if (g != null && m != null && SensorManager.getRotationMatrix(rotMatrix, null, g, m)) {
                                emitHeading(calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation))
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        geomag = lowPass(event.values, geomag)
                        if (now - lastFusedMs > 500L) {
                            val g = gravity
                            val m = geomag
                            if (g != null && m != null && SensorManager.getRotationMatrix(rotMatrix, null, g, m)) {
                                emitHeading(calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation))
                            }
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val mainHandler = Handler(Looper.getMainLooper())
        rotSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler) }
        geoRotSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler) }
        if (hasAccelMag) {
            sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI, mainHandler)
            sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI, mainHandler)
        }
        awaitClose { sm.unregisterListener(listener) }
    }

    fun fullSensorFlow(context: Context): Flow<CompassSensorSample> = callbackFlow {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val geoRotSensor = sm?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val accelSensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (sm == null || (rotSensor == null && geoRotSensor == null && magSensor == null)) {
            trySend(CompassSensorSample())
            awaitClose { }
            return@callbackFlow
        }

        var sample = CompassSensorSample()
        val rotMatrix = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var gravity: FloatArray? = null
        var geomag: FloatArray? = null
        var smoothedAz: Float? = null
        var lastFusedMs = 0L
        val mainHandler = Handler(Looper.getMainLooper())

        fun applyMatrixAndEmit(sourceName: String) {
            val rotation = currentDisplayRotation(context)
            val rawAz = calculateAzimuthFromMatrix(rotMatrix, rotation, remapped, orientation)
            val nextAz = smoothedAz?.let { smoothAngleDegrees(it, rawAz) } ?: rawAz
            smoothedAz = nextAz
            val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
            val roll = Math.toDegrees(orientation[2].toDouble()).toFloat()
            sample = sample.copy(azimuthDeg = nextAz, pitchDeg = pitch, rollDeg = roll, source = sourceName)
            trySend(sample)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        runCatching {
                            safeRotationMatrixFromVector(rotMatrix, event.values)
                            lastFusedMs = now
                            applyMatrixAndEmit("rotation_vector")
                        }
                    }
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        if (rotSensor == null || now - lastFusedMs > 350L) {
                            runCatching {
                                safeRotationMatrixFromVector(rotMatrix, event.values)
                                lastFusedMs = now
                                applyMatrixAndEmit("geomag_vector")
                            }
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        gravity = lowPass(event.values, gravity)
                        val g = gravity
                        val m = geomag
                        if (now - lastFusedMs > 500L && g != null && m != null &&
                            SensorManager.getRotationMatrix(rotMatrix, null, g, m)
                        ) {
                            applyMatrixAndEmit("accel_mag")
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        geomag = lowPass(event.values, geomag)
                        val mag = sqrt(
                            event.values[0] * event.values[0] +
                                event.values[1] * event.values[1] +
                                event.values[2] * event.values[2],
                        )
                        sample = sample.copy(magneticMicroTesla = mag)
                        val g = gravity
                        val m = geomag
                        if (now - lastFusedMs > 500L && g != null && m != null &&
                            SensorManager.getRotationMatrix(rotMatrix, null, g, m)
                        ) {
                            applyMatrixAndEmit("accel_mag")
                        } else {
                            trySend(sample)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        rotSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler) }
        geoRotSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler) }
        accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler) }
        magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI, mainHandler) }
        awaitClose { sm.unregisterListener(listener) }
    }

    fun setTorch(context: Context, enable: Boolean): Boolean {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        return runCatching {
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(camId, enable)
            true
        }.getOrDefault(false)
    }
}

class DeviceToolsConnector(
    private val context: Context,
    private val repository: AppRepository,
) : Connector {
    override val id = "tools"
    override val name = "Compass & Quick Tools"
    override val supportedBindings = setOf("device.compass", "device.torch")

    override suspend fun checkAvailability(): ConnectorStatus {
        val hasCompass = CompassTorchManager.hasCompassHardware(context)
        return ConnectorStatus(
            id = id,
            name = name,
            description = "On-device compass (rotation vector, geomagnetic vector & magnetometer fusion), spirit level, and torch.",
            availability = DataAvailability.READY,
            permissionSummary = "None required",
            whatLeavesDevice = "Nothing — strictly local hardware APIs",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = if (hasCompass) "Compass sensor & torch ready" else "Torch ready (no compass sensor)",
            playPolicyNote = "Uses CameraManager.setTorchMode without requesting CAMERA permission.",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        val settings = repository.preferences.current()
        val heading = CompassTorchManager.readOneShotHeading(context) ?: settings.compassHeadingDeg
        repository.preferences.setCompassHeading(heading)
        val cardinal = CompassTorchManager.cardinalDirection(heading)
        return listOf(
            BindingValue(
                bind = "device.compass",
                displayValue = "${heading.toInt()}° $cardinal",
                numericValue = heading.toDouble(),
                secondaryText = "Tap dial for live 60Hz view",
                availability = DataAvailability.READY,
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "device.torch",
                displayValue = if (settings.torchEnabled) "On" else "Off",
                numericValue = if (settings.torchEnabled) 1.0 else 0.0,
                secondaryText = "Flashlight toggle",
                availability = DataAvailability.READY,
                updatedAtMs = now,
            ),
        )
    }

    override suspend fun act(action: String, params: Map<String, String>): Result<String> {
        return when (action) {
            "toggle_torch" -> {
                val next = !repository.preferences.current().torchEnabled
                val ok = CompassTorchManager.setTorch(context, next)
                repository.preferences.setTorchEnabled(if (ok) next else false)
                if (ok) Result.success(if (next) "Flashlight turned on" else "Flashlight turned off")
                else Result.failure(IllegalStateException("Flashlight unavailable on this device"))
            }
            "refresh_heading" -> {
                val deg = CompassTorchManager.readOneShotHeading(context)
                if (deg != null) {
                    repository.preferences.setCompassHeading(deg)
                    Result.success("Heading updated: ${deg.toInt()}° ${CompassTorchManager.cardinalDirection(deg)}")
                } else {
                    Result.failure(IllegalStateException("Compass sensor unavailable"))
                }
            }
            else -> Result.failure(IllegalArgumentException("Unknown tool action"))
        }
    }
}
