package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WidgetEntity::class,
        WidgetVersionEntity::class,
        GoalEntity::class,
        ManualLogEntity::class,
        AutomationRuleEntity::class,
        ConnectorCacheEntity::class,
        ActivityEventEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun widgetDao(): WidgetDao
    abstract fun widgetVersionDao(): WidgetVersionDao
    abstract fun goalDao(): GoalDao
    abstract fun manualLogDao(): ManualLogDao
    abstract fun automationRuleDao(): AutomationRuleDao
    abstract fun connectorCacheDao(): ConnectorCacheDao
    abstract fun activityEventDao(): ActivityEventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "material3_widgets.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
