package com.example.connectors

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability

data class ConnectedGearInfo(
    val name: String,
    val batteryPct: Int?,
    val isConnected: Boolean,
)

class BluetoothBatteryConnector(private val context: Context) : Connector {
    override val id = "bluetooth"
    override val name = "Bluetooth Gear Battery"
    override val supportedBindings = setOf("bluetooth.devices")

    fun hasPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    @SuppressLint("MissingPermission")
    fun readConnectedGear(): List<ConnectedGearInfo> {
        if (!hasPermission()) return emptyList()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return emptyList()
        val adapter: BluetoothAdapter = manager.adapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()

        return runCatching {
            adapter.bondedDevices.orEmpty().mapNotNull { device ->
                val isConn = isDeviceConnected(device)
                val batt = readBatteryLevel(device)
                if (!isConn && batt == null) return@mapNotNull null
                ConnectedGearInfo(
                    name = device.name?.takeIf { it.isNotBlank() } ?: "BT Accessory",
                    batteryPct = batt,
                    isConnected = isConn,
                )
            }.sortedByDescending { it.isConnected }
        }.getOrDefault(emptyList())
    }

    private fun isDeviceConnected(device: BluetoothDevice): Boolean =
        runCatching {
            val m = device.javaClass.getMethod("isConnected")
            (m.invoke(device) as? Boolean) == true
        }.getOrDefault(false)

    private fun readBatteryLevel(device: BluetoothDevice): Int? =
        runCatching {
            val m = device.javaClass.getMethod("getBatteryLevel")
            val v = (m.invoke(device) as? Int) ?: -1
            if (v in 0..100) v else null
        }.getOrNull()

    override suspend fun checkAvailability(): ConnectorStatus {
        val granted = hasPermission()
        val gear = if (granted) readConnectedGear() else emptyList()
        return ConnectorStatus(
            id = id,
            name = name,
            description = "Battery levels for connected earbuds, headphones, and watches.",
            availability = if (granted) DataAvailability.READY else DataAvailability.NEEDS_PERMISSION,
            permissionSummary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "BLUETOOTH_CONNECT" else "None required",
            whatLeavesDevice = "Nothing — strictly local on device",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = when {
                !granted -> "Allow Bluetooth Connect to show gear battery"
                gear.isEmpty() -> "No Bluetooth gear connected"
                else -> gear.first().let { "${it.name}${it.batteryPct?.let { b -> " · $b%" } ?: ""}" }
            },
            playPolicyNote = "Uses BLUETOOTH_CONNECT only (no nearby scanning or location tracking).",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        if (!hasPermission()) {
            return listOf(
                BindingValue(
                    bind = "bluetooth.devices",
                    displayValue = "Locked",
                    secondaryText = "Allow Bluetooth Connect",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                )
            )
        }
        val gear = readConnectedGear()
        val top = gear.firstOrNull()
        return listOf(
            BindingValue(
                bind = "bluetooth.devices",
                displayValue = top?.let { "${it.batteryPct?.let { b -> "$b%" } ?: "On"}" } ?: "No gear",
                numericValue = top?.batteryPct?.toDouble(),
                secondaryText = top?.name ?: "Pair buds or watch",
                listItems = gear.take(3).map { "${it.name}${it.batteryPct?.let { b -> " · $b%" } ?: ""}" },
                availability = DataAvailability.READY,
                updatedAtMs = now,
            )
        )
    }
}
