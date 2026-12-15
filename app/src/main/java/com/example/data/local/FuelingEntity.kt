package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fuelings")
data class FuelingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateTimeEpochMillis: Long,
    val totalCostEur: Double,
    val pricePerLiterEur: Double,
    val liters: Double,
    val odometerKm: Double? = null,
    val receiptPhotoPath: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
