package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shifts")
data class ShiftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val startMinutesOfDay: Int,
    val endMinutesOfDay: Int,
    val durationMinutes: Int,
    val distanceKm: Double,
    val odometerStartKm: Double? = null,
    val odometerEndKm: Double? = null,
    val baseEarningsEur: Double,
    val tipsEur: Double = 0.0,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val totalEarningsEur: Double
        get() = baseEarningsEur + tipsEur
}
