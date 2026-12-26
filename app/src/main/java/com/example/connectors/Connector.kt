package com.example.connectors

import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus

interface Connector {
    val id: String
    val name: String
    val supportedBindings: Set<String>

    suspend fun checkAvailability(): ConnectorStatus
    suspend fun readAll(): List<BindingValue>
    suspend fun act(action: String, params: Map<String, String> = emptyMap()): Result<String> =
        Result.failure(UnsupportedOperationException("Connector $id does not support action '$action'"))
}
