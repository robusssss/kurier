package com.example.data

import com.example.data.local.FuelingDao
import com.example.data.local.FuelingEntity
import com.example.data.local.ShiftDao
import com.example.data.local.ShiftEntity
import kotlinx.coroutines.flow.Flow

class CourierRepository(
    private val shiftDao: ShiftDao,
    private val fuelingDao: FuelingDao,
) {
    val allShifts: Flow<List<ShiftEntity>> = shiftDao.observeAllShifts()
    val allFuelings: Flow<List<FuelingEntity>> = fuelingDao.observeAllFuelings()

    suspend fun saveShift(shift: ShiftEntity) {
        if (shift.id == 0L) {
            shiftDao.insertShift(shift)
        } else {
            shiftDao.updateShift(shift)
        }
    }

    suspend fun deleteShift(id: Long) {
        shiftDao.deleteShiftById(id)
    }

    suspend fun saveFueling(fueling: FuelingEntity) {
        if (fueling.id == 0L) {
            fuelingDao.insertFueling(fueling)
        } else {
            fuelingDao.updateFueling(fueling)
        }
    }

    suspend fun deleteFueling(id: Long) {
        fuelingDao.deleteFuelingById(id)
    }
}
