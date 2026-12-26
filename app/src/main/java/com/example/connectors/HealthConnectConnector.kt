package com.example.connectors

import android.content.Context
import android.content.Intent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.data.local.AppRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class HealthConnectConnector(
    private val context: Context,
    private val repository: AppRepository,
) : Connector {
    override val id = "health"
    override val name = "Health Connect"
    override val supportedBindings = setOf("health.steps", "health.sleep")

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
    )

    private fun sdkStatus(): Int = HealthConnectClient.getSdkStatus(context)

    fun openHealthConnectSettingsIntent(): Intent =
        Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    suspend fun hasAllPermissions(): Boolean {
        if (sdkStatus() != HealthConnectClient.SDK_AVAILABLE) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        }.getOrDefault(false)
    }

    override suspend fun checkAvailability(): ConnectorStatus {
        val status = sdkStatus()
        val (avail, detail) = when (status) {
            HealthConnectClient.SDK_UNAVAILABLE ->
                DataAvailability.UNAVAILABLE to "Health Connect is not available on this device."
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                DataAvailability.NEEDS_SETUP to "Install or update Health Connect from Google Play."
            else -> {
                if (hasAllPermissions()) {
                    DataAvailability.READY to "Connected (steps & sleep read-only)"
                } else {
                    DataAvailability.NEEDS_PERMISSION to "Grant read access to steps and sleep"
                }
            }
        }
        return ConnectorStatus(
            id = id,
            name = name,
            description = "Reads daily step totals and last night's sleep via Android Health Connect.",
            availability = avail,
            permissionSummary = "READ_STEPS, READ_SLEEP",
            whatLeavesDevice = "Nothing leaves your phone",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = detail,
            playPolicyNote = "Uses official Health Connect SDK 1.1.0 (not deprecated Google Fit).",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        val settings = repository.preferences.current()
        val status = sdkStatus()

        if (status != HealthConnectClient.SDK_AVAILABLE) {
            val msg = if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                "Update Health Connect"
            } else {
                "Unavailable on device"
            }
            val avail = if (status == HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                DataAvailability.NEEDS_SETUP
            } else {
                DataAvailability.UNAVAILABLE
            }
            return listOf(
                BindingValue("health.steps", msg, secondaryText = "Health Connect", availability = avail, updatedAtMs = now),
                BindingValue("health.sleep", msg, secondaryText = "Health Connect", availability = avail, updatedAtMs = now),
            )
        }

        if (!hasAllPermissions()) {
            return listOf(
                BindingValue(
                    bind = "health.steps",
                    displayValue = "Locked",
                    goalValue = settings.stepsGoal.toDouble(),
                    secondaryText = "Grant Health Connect access",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
                BindingValue(
                    bind = "health.sleep",
                    displayValue = "Locked",
                    secondaryText = "Grant Health Connect access",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
            )
        }

        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val zone = ZoneId.systemDefault()
            val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant()
            val nowInstant = Instant.now()

            val stepsAgg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, nowInstant),
                )
            )
            val steps = stepsAgg[StepsRecord.COUNT_TOTAL] ?: 0L

            val sleepStart = nowInstant.minus(Duration.ofHours(36))
            val sleepResp = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(sleepStart, nowInstant),
                )
            )
            val lastSleep = sleepResp.records.maxByOrNull { it.endTime }
            val sleepMinutes = lastSleep?.let {
                Duration.between(it.startTime, it.endTime).toMinutes().coerceAtLeast(0L)
            }
            val sleepDisplay = if (sleepMinutes != null && sleepMinutes > 0) {
                "${sleepMinutes / 60}h ${sleepMinutes % 60}m"
            } else {
                "No sleep logged"
            }

            listOf(
                BindingValue(
                    bind = "health.steps",
                    displayValue = String.format(Locale.US, "%,d", steps),
                    numericValue = steps.toDouble(),
                    goalValue = settings.stepsGoal.toDouble(),
                    secondaryText = "Goal ${String.format(Locale.US, "%,d", settings.stepsGoal)}",
                    availability = DataAvailability.READY,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
                BindingValue(
                    bind = "health.sleep",
                    displayValue = sleepDisplay,
                    numericValue = sleepMinutes?.toDouble(),
                    goalValue = 480.0,
                    secondaryText = if (sleepMinutes != null) "Last session" else "Record in Health Connect",
                    availability = DataAvailability.READY,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                ),
            )
        }.getOrElse { err ->
            listOf(
                BindingValue("health.steps", "Error", secondaryText = err.localizedMessage ?: "Read failed", availability = DataAvailability.ERROR, updatedAtMs = now),
                BindingValue("health.sleep", "Error", secondaryText = err.localizedMessage ?: "Read failed", availability = DataAvailability.ERROR, updatedAtMs = now),
            )
        }
    }
}
