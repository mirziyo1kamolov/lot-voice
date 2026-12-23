package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAllAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Long): AlarmEntity?

    @Query("SELECT COUNT(*) FROM alarms")
    suspend fun countAlarms(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Delete
    suspend fun deleteAlarm(alarm: AlarmEntity)

    @Query("UPDATE alarms SET isEnabled = :enabled WHERE id = :id")
    suspend fun setAlarmEnabled(id: Long, enabled: Boolean)
}

@Dao
interface BarcodeDao {
    @Query("SELECT * FROM saved_barcodes ORDER BY createdAt DESC")
    fun observeAllBarcodes(): Flow<List<SavedBarcodeEntity>>

    @Query("SELECT * FROM saved_barcodes ORDER BY createdAt DESC")
    suspend fun getAllBarcodes(): List<SavedBarcodeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBarcode(barcode: SavedBarcodeEntity): Long

    @Delete
    suspend fun deleteBarcode(barcode: SavedBarcodeEntity)
}

@Dao
interface WakeLogDao {
    @Query("SELECT * FROM wake_logs ORDER BY dismissedAtMillis DESC LIMIT 100")
    fun observeRecentLogs(): Flow<List<WakeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WakeLogEntity): Long

    @Query("DELETE FROM wake_logs")
    suspend fun clearAllLogs()
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE id = 1 LIMIT 1")
    fun observeCache(): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache WHERE id = 1 LIMIT 1")
    suspend fun getCache(): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCache(entity: WeatherCacheEntity)
}

@Dao
interface DeleteFeedbackDao {
    @Query("SELECT * FROM delete_feedback ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeFeedback(): Flow<List<DeleteFeedbackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(entity: DeleteFeedbackEntity): Long
}
