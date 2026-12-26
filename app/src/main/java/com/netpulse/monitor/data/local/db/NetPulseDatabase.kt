package com.netpulse.monitor.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SpeedSampleEntity::class,
        SpeedTestResultEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NetPulseDatabase : RoomDatabase() {
    abstract fun speedSampleDao(): SpeedSampleDao
    abstract fun speedTestResultDao(): SpeedTestResultDao

    companion object {
        @Volatile
        private var instance: NetPulseDatabase? = null

        fun getInstance(context: Context): NetPulseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NetPulseDatabase::class.java,
                    "netpulse.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
