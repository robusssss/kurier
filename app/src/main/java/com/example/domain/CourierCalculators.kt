package com.example.domain

import com.example.data.local.FuelingEntity
import com.example.data.local.ShiftEntity

enum class PeriodFilter(val label: String) {
    TODAY("Dnes"),
    WEEK("Tento týždeň"),
    MONTH("Tento mesiac"),
    ALL("Celkovo"),
}

data class OverviewStats(
    val period: PeriodFilter,
    val grossEarningsEur: Double,
    val fuelCostEur: Double,
    val netProfitEur: Double,
    val totalDistanceKm: Double,
    val totalDurationMinutes: Int,
    val netHourlyEur: Double?,
    val netPerKmEur: Double?,
    val avgConsumptionLPer100Km: Double?,
    val shiftsCount: Int,
    val fuelingsCount: Int,
)

object CourierCalculators {

    fun calculateShiftDurationMinutes(startMinutesOfDay: Int, endMinutesOfDay: Int): Int {
        val start = startMinutesOfDay.coerceIn(0, 1439)
        val end = endMinutesOfDay.coerceIn(0, 1439)
        return if (end >= start) {
            end - start
        } else {
            (1440 - start) + end
        }
    }

    fun calculateOverviewStats(
        period: PeriodFilter,
        shifts: List<ShiftEntity>,
        fuelings: List<FuelingEntity>,
        referenceEpochDay: Long = CourierDateUtils.todayEpochDay(),
    ): OverviewStats {
        val filteredShifts = shifts.filter { shift ->
            isEpochDayInPeriod(shift.dateEpochDay, period, referenceEpochDay)
        }
        val filteredFuelings = fuelings.filter { fueling ->
            val day = CourierDateUtils.localMillisToEpochDay(fueling.dateTimeEpochMillis)
            isEpochDayInPeriod(day, period, referenceEpochDay)
        }

        val grossEarnings = filteredShifts.sumOf { it.totalEarningsEur }
        val fuelCost = filteredFuelings.sumOf { it.totalCostEur }
        val netProfit = grossEarnings - fuelCost
        val totalDistance = filteredShifts.sumOf { it.distanceKm }
        val totalDuration = filteredShifts.sumOf { it.durationMinutes }

        val netHourly = if (totalDuration > 0) {
            netProfit / (totalDuration / 60.0)
        } else {
            null
        }
        val netPerKm = if (totalDistance > 0.0) {
            netProfit / totalDistance
        } else {
            null
        }

        val avgConsumption = calculateAverageConsumption(filteredFuelings)
            ?: calculateAverageConsumption(fuelings)

        return OverviewStats(
            period = period,
            grossEarningsEur = grossEarnings,
            fuelCostEur = fuelCost,
            netProfitEur = netProfit,
            totalDistanceKm = totalDistance,
            totalDurationMinutes = totalDuration,
            netHourlyEur = netHourly,
            netPerKmEur = netPerKm,
            avgConsumptionLPer100Km = avgConsumption,
            shiftsCount = filteredShifts.size,
            fuelingsCount = filteredFuelings.size,
        )
    }

    fun calculateAverageConsumption(fuelings: List<FuelingEntity>): Double? {
        if (fuelings.size < 2) return null
        val sorted = fuelings.sortedWith(
            compareBy<FuelingEntity> { it.dateTimeEpochMillis }.thenBy { it.id },
        )
        val firstOdoIdx = sorted.indexOfFirst { it.odometerKm != null && it.odometerKm > 0.0 }
        val lastOdoIdx = sorted.indexOfLast { it.odometerKm != null && it.odometerKm > 0.0 }
        if (firstOdoIdx == -1 || lastOdoIdx <= firstOdoIdx) return null

        val firstOdo = sorted[firstOdoIdx].odometerKm ?: return null
        val lastOdo = sorted[lastOdoIdx].odometerKm ?: return null
        val distance = lastOdo - firstOdo
        if (distance <= 0.0) return null

        val litersConsumed = sorted
            .subList(firstOdoIdx + 1, lastOdoIdx + 1)
            .sumOf { it.liters }
        if (litersConsumed <= 0.0) return null

        return (litersConsumed / distance) * 100.0
    }

    fun isEpochDayInPeriod(
        epochDay: Long,
        period: PeriodFilter,
        referenceEpochDay: Long = CourierDateUtils.todayEpochDay(),
    ): Boolean {
        return when (period) {
            PeriodFilter.TODAY -> epochDay == referenceEpochDay
            PeriodFilter.WEEK -> epochDay in CourierDateUtils.weekRangeEpochDays(referenceEpochDay)
            PeriodFilter.MONTH -> epochDay in CourierDateUtils.monthRangeEpochDays(referenceEpochDay)
            PeriodFilter.ALL -> true
        }
    }
}
