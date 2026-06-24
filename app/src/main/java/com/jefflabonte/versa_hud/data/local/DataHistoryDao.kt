package com.jefflabonte.versa_hud.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for the DataHistoryEntity (Room database).
 * Defines methods to interact with the telemetry history table.
 */
@Dao
interface DataHistoryDao {
    
    /** Inserts a list of new historical records. */
    @Insert
    suspend fun insert(historyList: List<DataHistoryEntity>)

    /** Updates existing records (though usually not needed for time-series append). */
    @Update
    suspend fun update(entity: DataHistoryEntity)

    /** Retrieves all history entities, sorted by timestamp. */
    @Query("SELECT * FROM telemetry_history ORDER BY timestampMs ASC")
    fun getAllHistory(): Flow<List<DataHistoryEntity>>

    /** 
     * Query to retrieve data within a specific time range for calculation.
     * @param startTimeMs Start timestamp (inclusive).
     * @param endTimeMs End timestamp (inclusive).
     */
    @Query("SELECT * FROM telemetry_history WHERE timestampMs BETWEEN :startTimeMs AND :endTimeMs ORDER BY timestampMs ASC")
    fun getHistoryInTimeRange(startTimeMs: Long, endTimeMs: Long): Flow<List<DataHistoryEntity>>

    /** Clears all records from the history table. */
    @Query("DELETE FROM telemetry_history")
    suspend fun clearAllHistory()
}