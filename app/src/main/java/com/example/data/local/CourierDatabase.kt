package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ShiftEntity::class, FuelingEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CourierDatabase : RoomDatabase() {
    abstract fun shiftDao(): ShiftDao
    abstract fun fuelingDao(): FuelingDao

    companion object {
        @Volatile
        private var INSTANCE: CourierDatabase? = null

        fun getInstance(context: Context): CourierDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CourierDatabase::class.java,
                    "kurier_dennik.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
