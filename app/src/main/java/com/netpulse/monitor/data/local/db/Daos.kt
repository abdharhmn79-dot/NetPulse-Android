package com.netpulse.monitor.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeedSampleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: SpeedSampleEntity)

    @Query("SELECT * FROM speed_samples WHERE timestampMs >= :sinceMs ORDER BY timestampMs DESC LIMIT :limit")
    suspend fun getSamplesSince(sinceMs: Long, limit: Int = 500): List<SpeedSampleEntity>

    @Query("SELECT MAX(downloadBytesPerSec) FROM speed_samples WHERE timestampMs >= :sinceMs")
    suspend fun getMaxDownloadSince(sinceMs: Long): Long?

    @Query("DELETE FROM speed_samples WHERE timestampMs < :olderThanMs")
    suspend fun pruneOlderThan(olderThanMs: Long)

    @Query("DELETE FROM speed_samples")
    suspend fun clearAll()
}

@Dao
interface SpeedTestResultDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: SpeedTestResultEntity)

    @Query("SELECT * FROM speed_test_results ORDER BY timestampMs DESC LIMIT 50")
    fun observeRecent(): Flow<List<SpeedTestResultEntity>>

    @Query("DELETE FROM speed_test_results")
    suspend fun clearAll()
}
