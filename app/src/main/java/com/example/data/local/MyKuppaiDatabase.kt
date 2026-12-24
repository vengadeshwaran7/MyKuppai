package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        PickupEntity::class,
        ReportEntity::class,
        WasteLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NammaKuppaiDatabase : RoomDatabase() {
    abstract fun nammaKuppaiDao(): NammaKuppaiDao

    companion object {
        @Volatile
        private var INSTANCE: NammaKuppaiDatabase? = null

        fun getInstance(context: Context): NammaKuppaiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NammaKuppaiDatabase::class.java,
                    "nammakuppai_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
