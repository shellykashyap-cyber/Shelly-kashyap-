package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ReportEntity::class], version = 1, exportSchema = false)
abstract class VaelorisDatabase : RoomDatabase() {
    abstract fun reportDao(): ReportDao

    companion object {
        @Volatile
        private var INSTANCE: VaelorisDatabase? = null

        fun getInstance(context: Context): VaelorisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VaelorisDatabase::class.java,
                    "vaeloris_reports.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
