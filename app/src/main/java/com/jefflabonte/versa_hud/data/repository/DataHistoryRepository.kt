package com.jefflabonte.versa_hud.data.repository

import com.jefflabonte.versa_hud.data.local.DataHistoryDao
import com.jefflabonte.versa_hud.data.local.DataHistoryEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Repository responsible for managing interactions with the local Data History database.
 */
class DataHistoryRepository @Inject constructor(
    private val dataHistoryDao: DataHistoryDao // Assumed dependency on the DAO
) {
    // Expose flow of all historical data
    fun getAllHistory(): Flow<List<DataHistoryEntity>> {
        return dataHistoryDao.getAllHistory()
    }

    /**
     * Inserts a batch of new telemetry records into history.
     */
    suspend fun saveHistory(historyList: List<DataHistoryEntity>) {
        dataHistoryDao.insert(historyList)
    }

    /**
     * Retrieves all data within the specified time window.
     */
    fun getHistoryInTimeRange(startTimeMs: Long, endTimeMs: Long): Flow<List<DataHistoryEntity>> {
        return dataHistoryDao.getHistoryInTimeRange(startTimeMs, endTimeMs)
    }

    /**
     * Clears all accumulated history data.
     */
    suspend fun clearAllHistory() {
        dataHistoryDao.clearAllHistory()
    }
}
