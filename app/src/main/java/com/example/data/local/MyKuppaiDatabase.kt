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
abstract class MyKuppaiDatabase : RoomDatabase() {
    abstract fun myKuppaiDao(): MyKuppaiDao

    companion object {
        @Volatile
        private var INSTANCE: MyKuppaiDatabase? = null

        fun getInstance(context: Context): MyKuppaiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MyKuppaiDatabase::class.java,
                    "mykuppai_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
