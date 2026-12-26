package com.example

import android.content.Context
import com.example.ai.AiProvider
import com.example.ai.FirebaseAiProvider
import com.example.connectors.BluetoothBatteryConnector
import com.example.connectors.CalendarConnector
import com.example.connectors.ConnectorHub
import com.example.connectors.ContactsConnector
import com.example.connectors.DailyQuoteConnector
import com.example.connectors.DeviceStatsConnector
import com.example.connectors.DeviceToolsConnector
import com.example.connectors.HealthConnectConnector
import com.example.connectors.ManualEntryConnector
import com.example.connectors.MediaConnector
import com.example.connectors.UsageStatsConnector
import com.example.connectors.WeatherConnector
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.AppRepository
import com.example.engine.AppScheduler
import com.example.engine.AutomationEngine
import com.example.engine.GoalEngine
import com.example.engine.NotificationHelper

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database = AppDatabase.getInstance(appContext)
    val preferences = AppPreferences(appContext)
    val repository = AppRepository(database, preferences)

    val notificationHelper = NotificationHelper(appContext)
    val scheduler = AppScheduler(appContext)

    val deviceConnector = DeviceStatsConnector(appContext)
    val manualConnector = ManualEntryConnector(repository)
    val calendarConnector = CalendarConnector(appContext)
    val contactsConnector = ContactsConnector(appContext)
    val usageConnector = UsageStatsConnector(appContext)
    val healthConnector = HealthConnectConnector(appContext, repository)
    val weatherConnector = WeatherConnector(appContext, repository)
    val mediaConnector = MediaConnector(appContext)
    val bluetoothConnector = BluetoothBatteryConnector(appContext)
    val toolsConnector = DeviceToolsConnector(appContext, repository)
    val quoteConnector = DailyQuoteConnector(repository)

    val connectorHub = ConnectorHub(
        device = deviceConnector,
        manual = manualConnector,
        calendar = calendarConnector,
        contacts = contactsConnector,
        usage = usageConnector,
        health = healthConnector,
        weather = weatherConnector,
        media = mediaConnector,
        bluetooth = bluetoothConnector,
        tools = toolsConnector,
        quote = quoteConnector,
        repository = repository,
    )

    val aiProvider: AiProvider = FirebaseAiProvider()
    val goalEngine = GoalEngine(repository, scheduler)
    val automationEngine = AutomationEngine(repository, notificationHelper)
}
