package com.netpulse.monitor.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "speed_samples")
data class SpeedSampleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestampMs: Long,
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long,
    val networkType: String
)

@Entity(tableName = "speed_test_results")
data class SpeedTestResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestampMs: Long,
    val downloadMbps: Float,
    val uploadMbps: Float,
    val pingMs: Float,
    val jitterMs: Float,
    val networkType: String
)
