package com.example

import com.example.data.local.FuelingEntity
import com.example.data.local.ShiftEntity
import com.example.domain.CourierCalculators
import com.example.domain.CourierDateUtils
import com.example.domain.CourierNumberUtils
import com.example.domain.PeriodFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class CourierCalculatorsTest {

    @Test
    fun parseDecimalInput_handlesSlovakCommaAndDot() {
        assertEquals(12.5, CourierNumberUtils.parseDecimalInput("12,50")!!, 0.0001)
        assertEquals(1.589, CourierNumberUtils.parseDecimalInput("1.589")!!, 0.0001)
        assertEquals(184500.0, CourierNumberUtils.parseDecimalInput("184 500")!!, 0.0001)
        assertNull(CourierNumberUtils.parseDecimalInput("   "))
    }

    @Test
    fun calculateShiftDuration_handlesStandardAndOvernightShifts() {
        assertEquals(480, CourierCalculators.calculateShiftDurationMinutes(8 * 60, 16 * 60))
        assertEquals(390, CourierCalculators.calculateShiftDurationMinutes(20 * 60, 2 * 60 + 30))
        assertEquals(0, CourierCalculators.calculateShiftDurationMinutes(10 * 60, 10 * 60))
    }

    @Test
    fun calculateOverviewStats_filtersPeriodsAndComputesKpis() {
        // Reference date: Wednesday 2026-12-09
        val refDay = CourierDateUtils.ymdToEpochDay(2026, Calendar.DECEMBER, 9)
        val sameWeekMonday = CourierDateUtils.ymdToEpochDay(2026, Calendar.DECEMBER, 7)
        val sameMonthEarlier = CourierDateUtils.ymdToEpochDay(2026, Calendar.DECEMBER, 1)
        val prevMonth = CourierDateUtils.ymdToEpochDay(2026, Calendar.NOVEMBER, 25)

        val shifts = listOf(
            ShiftEntity(
                id = 1,
                dateEpochDay = refDay,
                startMinutesOfDay = 480,
                endMinutesOfDay = 720,
                durationMinutes = 240, // 4h
                distanceKm = 80.0,
                baseEarningsEur = 60.0,
                tipsEur = 10.0, // 70 €
            ),
            ShiftEntity(
                id = 2,
                dateEpochDay = sameWeekMonday,
                startMinutesOfDay = 480,
                endMinutesOfDay = 600,
                durationMinutes = 120, // 2h
                distanceKm = 40.0,
                baseEarningsEur = 30.0,
                tipsEur = 0.0, // 30 €
            ),
            ShiftEntity(
                id = 3,
                dateEpochDay = sameMonthEarlier,
                startMinutesOfDay = 480,
                endMinutesOfDay = 600,
                durationMinutes = 120, // 2h
                distanceKm = 30.0,
                baseEarningsEur = 20.0,
                tipsEur = 0.0,
            ),
            ShiftEntity(
                id = 4,
                dateEpochDay = prevMonth,
                startMinutesOfDay = 480,
                endMinutesOfDay = 600,
                durationMinutes = 120, // 2h
                distanceKm = 50.0,
                baseEarningsEur = 50.0,
                tipsEur = 0.0,
            ),
        )

        val fuelings = listOf(
            FuelingEntity(
                id = 1,
                dateTimeEpochMillis = CourierDateUtils.combineLocalDateAndTime(refDay, 600),
                totalCostEur = 20.0,
                pricePerLiterEur = 1.60,
                liters = 12.5,
                odometerKm = 10200.0,
            ),
            FuelingEntity(
                id = 2,
                dateTimeEpochMillis = CourierDateUtils.combineLocalDateAndTime(sameMonthEarlier, 600),
                totalCostEur = 30.0,
                pricePerLiterEur = 1.50,
                liters = 20.0,
                odometerKm = 10000.0,
            ),
        )

        val todayStats = CourierCalculators.calculateOverviewStats(
            period = PeriodFilter.TODAY,
            shifts = shifts,
            fuelings = fuelings,
            referenceEpochDay = refDay,
        )
        assertEquals(70.0, todayStats.grossEarningsEur, 0.001)
        assertEquals(20.0, todayStats.fuelCostEur, 0.001)
        assertEquals(50.0, todayStats.netProfitEur, 0.001)
        assertEquals(80.0, todayStats.totalDistanceKm, 0.001)
        assertEquals(240, todayStats.totalDurationMinutes)
        assertEquals(12.5, todayStats.netHourlyEur!!, 0.001) // 50 / 4h
        assertEquals(0.625, todayStats.netPerKmEur!!, 0.001) // 50 / 80km

        val weekStats = CourierCalculators.calculateOverviewStats(
            period = PeriodFilter.WEEK,
            shifts = shifts,
            fuelings = fuelings,
            referenceEpochDay = refDay,
        )
        assertEquals(100.0, weekStats.grossEarningsEur, 0.001)
        assertEquals(80.0, weekStats.netProfitEur, 0.001)
        assertEquals(120.0, weekStats.totalDistanceKm, 0.001)
        assertEquals(360, weekStats.totalDurationMinutes)

        val monthStats = CourierCalculators.calculateOverviewStats(
            period = PeriodFilter.MONTH,
            shifts = shifts,
            fuelings = fuelings,
            referenceEpochDay = refDay,
        )
        assertEquals(120.0, monthStats.grossEarningsEur, 0.001)
        assertEquals(50.0, monthStats.fuelCostEur, 0.001)
        assertEquals(70.0, monthStats.netProfitEur, 0.001)

        val allStats = CourierCalculators.calculateOverviewStats(
            period = PeriodFilter.ALL,
            shifts = shifts,
            fuelings = fuelings,
            referenceEpochDay = refDay,
        )
        assertEquals(170.0, allStats.grossEarningsEur, 0.001)
        assertEquals(120.0, allStats.netProfitEur, 0.001)
        assertNotNull(allStats.avgConsumptionLPer100Km)
        // 12.5 liters / (10200 - 10000 = 200 km) * 100 = 6.25 l/100km
        assertEquals(6.25, allStats.avgConsumptionLPer100Km!!, 0.001)
    }
}
