package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftDao {
    @Query("SELECT * FROM shifts ORDER BY dateEpochDay DESC, startMinutesOfDay DESC, id DESC")
    fun observeAllShifts(): Flow<List<ShiftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShift(shift: ShiftEntity): Long

    @Update
    suspend fun updateShift(shift: ShiftEntity)

    @Query("DELETE FROM shifts WHERE id = :id")
    suspend fun deleteShiftById(id: Long)
}

@Dao
interface FuelingDao {
    @Query("SELECT * FROM fuelings ORDER BY dateTimeEpochMillis DESC, id DESC")
    fun observeAllFuelings(): Flow<List<FuelingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFueling(fueling: FuelingEntity): Long

    @Update
    suspend fun updateFueling(fueling: FuelingEntity)

    @Query("DELETE FROM fuelings WHERE id = :id")
    suspend fun deleteFuelingById(id: Long)
}
