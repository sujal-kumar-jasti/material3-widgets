package com.example.connectors

import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.data.local.AppRepository

data class DailyQuote(val text: String, val author: String)

object DailyQuotesDeck {
    val all: List<DailyQuote> = listOf(
        DailyQuote("Small steady steps reshape entire seasons.", "Daily Note"),
        DailyQuote("Focus on what is calm, clear, and yours to move today.", "Morning Brief"),
        DailyQuote("Simplicity is choosing what matters and letting the noise drift.", "Studio"),
        DailyQuote("Rest is part of the rhythm, not a pause from it.", "Evening Note"),
        DailyQuote("Curiosity turns ordinary hours into discovery.", "Daily Note"),
        DailyQuote("Build things that feel effortless the moment someone sees them.", "Craft"),
        DailyQuote("One honest hour of deep work beats six scattered ones.", "Focus"),
        DailyQuote("Start gently. Keep going. Notice how far you came.", "Reflection"),
        DailyQuote("Energy follows attention—guard your morning screen.", "Wellbeing"),
        DailyQuote("Make room for sunlight, movement, and quiet water.", "Routine"),
    )

    fun at(index: Int): DailyQuote = all[((index % all.size) + all.size) % all.size]
}

class DailyQuoteConnector(private val repository: AppRepository) : Connector {
    override val id = "quote"
    override val name = "Daily Quotes (Local)"
    override val supportedBindings = setOf("daily.quote")

    override suspend fun checkAvailability(): ConnectorStatus = ConnectorStatus(
        id = id,
        name = name,
        description = "Curated uplifting daily affirmations and focus notes.",
        availability = DataAvailability.READY,
        permissionSummary = "None required",
        whatLeavesDevice = "Nothing — offline local deck",
        lastUpdatedMs = System.currentTimeMillis(),
        statusDetail = "${DailyQuotesDeck.all.size} quotes ready offline",
        playPolicyNote = "Zero network calls and zero permissions required.",
    )

    override suspend fun readAll(): List<BindingValue> {
        val idx = repository.preferences.current().quoteIndex
        val q = DailyQuotesDeck.at(idx)
        return listOf(
            BindingValue(
                bind = "daily.quote",
                displayValue = q.text,
                secondaryText = q.author,
                availability = DataAvailability.READY,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }
}
