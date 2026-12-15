package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ShiftEntity::class, FuelingEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class CourierDatabase : RoomDatabase() {
    abstract fun shiftDao(): ShiftDao
    abstract fun fuelingDao(): FuelingDao

    companion object {
        @Volatile
        private var INSTANCE: CourierDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE fuelings ADD COLUMN receiptPhotoPath TEXT")
            }
        }

        fun getInstance(context: Context): CourierDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CourierDatabase::class.java,
                    "kurier_dennik.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
