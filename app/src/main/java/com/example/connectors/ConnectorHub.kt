package com.example.connectors

import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.data.local.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ConnectorHub(
    val device: DeviceStatsConnector,
    val manual: ManualEntryConnector,
    val calendar: CalendarConnector,
    val contacts: ContactsConnector,
    val usage: UsageStatsConnector,
    val health: HealthConnectConnector,
    val weather: WeatherConnector,
    val media: MediaConnector,
    val bluetooth: BluetoothBatteryConnector,
    val tools: DeviceToolsConnector,
    val quote: DailyQuoteConnector,
    private val repository: AppRepository,
) {
    val all: List<Connector> = listOf(
        device, manual, contacts, calendar, usage, health, weather,
        media, bluetooth, tools, quote,
    )

    suspend fun getAllStatuses(): List<ConnectorStatus> = withContext(Dispatchers.IO) {
        all.map { it.checkAvailability() }
    }

    suspend fun refreshAll(logEvent: Boolean = false): Map<String, BindingValue> =
        withContext(Dispatchers.IO) {
            val existing = repository.getCachedBindingsSnapshot().toMutableMap()
            val updated = mutableListOf<BindingValue>()

            all.forEach { connector ->
                runCatching { connector.readAll() }.onSuccess { values ->
                    values.forEach { v ->
                        // Keep previous successful value if a transient network error occurred for weather
                        val prev = existing[v.bind]
                        if (v.availability == com.example.core.model.DataAvailability.ERROR &&
                            prev != null && prev.availability == com.example.core.model.DataAvailability.READY
                        ) {
                            updated.add(prev.copy(isStale = true))
                        } else {
                            updated.add(v)
                            existing[v.bind] = v
                        }
                    }
                }
            }

            if (updated.isNotEmpty()) {
                repository.cacheBindingValues(updated)
            }
            if (logEvent) {
                repository.logActivity("CONNECTOR", "Refreshed all connectors", "${updated.size} bindings updated")
            }
            existing
        }

    suspend fun refreshConnector(connectorId: String): List<BindingValue> = withContext(Dispatchers.IO) {
        val target = all.firstOrNull { it.id == connectorId } ?: return@withContext emptyList()
        val values = runCatching { target.readAll() }.getOrDefault(emptyList())
        if (values.isNotEmpty()) {
            repository.cacheBindingValues(values)
        }
        values
    }

    suspend fun quickLog(bindingKey: String, amount: Double? = null, label: String? = null): Result<String> {
        val action = when (bindingKey) {
            "manual.water" -> "log_water"
            "manual.focus" -> "log_focus"
            "manual.habit" -> "log_habit"
            "manual.expense" -> "log_expense"
            else -> return Result.failure(IllegalArgumentException("Unsupported log binding '$bindingKey'"))
        }
        val params = buildMap {
            amount?.let { put("amount", it.toString()) }
            label?.let { put("label", it) }
        }
        val res = manual.act(action, params)
        if (res.isSuccess) {
            refreshConnector("manual")
        }
        return res
    }
}
