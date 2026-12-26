package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WidgetDao {
    @Query("SELECT * FROM widgets ORDER BY isPinnedOnHome DESC, sortOrder ASC, updatedAtMs DESC")
    fun observeAll(): Flow<List<WidgetEntity>>

    @Query("SELECT * FROM widgets ORDER BY isPinnedOnHome DESC, sortOrder ASC, updatedAtMs DESC")
    suspend fun getAll(): List<WidgetEntity>

    @Query("SELECT * FROM widgets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WidgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(widget: WidgetEntity)

    @Query("DELETE FROM widgets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM widgets")
    suspend fun count(): Int

    @Query("DELETE FROM widgets")
    suspend fun clearAll()
}

@Dao
interface WidgetVersionDao {
    @Query("SELECT * FROM widget_versions WHERE widgetId = :widgetId ORDER BY versionId DESC LIMIT 20")
    fun observeForWidget(widgetId: String): Flow<List<WidgetVersionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(version: WidgetVersionEntity)

    @Query("DELETE FROM widget_versions WHERE widgetId = :widgetId")
    suspend fun deleteForWidget(widgetId: String)

    @Query("DELETE FROM widget_versions")
    suspend fun clearAll()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY updatedAtMs DESC")
    suspend fun getAll(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM goals")
    suspend fun count(): Int

    @Query("DELETE FROM goals")
    suspend fun clearAll()
}

@Dao
interface ManualLogDao {
    @Query("SELECT * FROM manual_logs WHERE bindingKey = :bindingKey ORDER BY timestampMs DESC LIMIT 100")
    fun observeForBinding(bindingKey: String): Flow<List<ManualLogEntity>>

    @Query("SELECT * FROM manual_logs WHERE bindingKey = :bindingKey AND timestampMs >= :sinceMs ORDER BY timestampMs DESC")
    suspend fun getSince(bindingKey: String, sinceMs: Long): List<ManualLogEntity>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM manual_logs WHERE bindingKey = :bindingKey AND timestampMs >= :sinceMs")
    suspend fun sumSince(bindingKey: String, sinceMs: Long): Double

    @Query("SELECT * FROM manual_logs ORDER BY timestampMs DESC LIMIT 200")
    suspend fun getAll(): List<ManualLogEntity>

    @Insert
    suspend fun insert(entry: ManualLogEntity): Long

    @Query("DELETE FROM manual_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM manual_logs")
    suspend fun clearAll()
}

@Dao
interface AutomationRuleDao {
    @Query("SELECT * FROM automation_rules ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1")
    suspend fun getEnabled(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rules")
    suspend fun getAll(): List<AutomationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AutomationRuleEntity)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM automation_rules")
    suspend fun count(): Int

    @Query("DELETE FROM automation_rules")
    suspend fun clearAll()
}

@Dao
interface ConnectorCacheDao {
    @Query("SELECT * FROM connector_cache")
    fun observeAll(): Flow<List<ConnectorCacheEntity>>

    @Query("SELECT * FROM connector_cache")
    suspend fun getAll(): List<ConnectorCacheEntity>

    @Query("SELECT * FROM connector_cache WHERE bindingKey = :key LIMIT 1")
    suspend fun getByKey(key: String): ConnectorCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ConnectorCacheEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ConnectorCacheEntity)

    @Query("DELETE FROM connector_cache")
    suspend fun clearAll()
}

@Dao
interface ActivityEventDao {
    @Query("SELECT * FROM activity_events ORDER BY timestampMs DESC LIMIT 150")
    fun observeRecent(): Flow<List<ActivityEventEntity>>

    @Query("SELECT * FROM activity_events ORDER BY timestampMs DESC LIMIT 500")
    suspend fun getAll(): List<ActivityEventEntity>

    @Insert
    suspend fun insert(event: ActivityEventEntity)

    @Query("DELETE FROM activity_events")
    suspend fun clearAll()
}
