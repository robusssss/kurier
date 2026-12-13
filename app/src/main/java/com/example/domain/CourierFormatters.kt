package com.example.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val SK_LOCALE = Locale("sk", "SK")
private const val MILLIS_PER_DAY = 86_400_000L

object CourierDateUtils {
    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val local = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return ymdToEpochDay(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun ymdToEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return utc.timeInMillis / MILLIS_PER_DAY
    }

    fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun utcMillisToEpochDay(utcMillis: Long): Long = Math.floorDiv(utcMillis, MILLIS_PER_DAY)

    fun localMillisToEpochDay(epochMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return ymdToEpochDay(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun combineLocalDateAndTime(epochDay: Long, minutesOfDay: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        val local = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, utc.get(Calendar.YEAR))
            set(Calendar.MONTH, utc.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return local.timeInMillis
    }

    fun localMillisToMinutesOfDay(epochMillis: Long): Int {
        val local = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return local.get(Calendar.HOUR_OF_DAY) * 60 + local.get(Calendar.MINUTE)
    }

    fun currentMinutesOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        return localMillisToMinutesOfDay(nowMillis)
    }

    fun weekRangeEpochDays(referenceEpochDay: Long = todayEpochDay()): LongRange {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = referenceEpochDay * MILLIS_PER_DAY
        }
        // Calendar.DAY_OF_WEEK: SUNDAY=1, MONDAY=2 ... SATURDAY=7
        val dow = utc.get(Calendar.DAY_OF_WEEK)
        val daysSinceMonday = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        val start = referenceEpochDay - daysSinceMonday
        return start..(start + 6)
    }

    fun monthRangeEpochDays(referenceEpochDay: Long = todayEpochDay()): LongRange {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = referenceEpochDay * MILLIS_PER_DAY
        }
        val year = utc.get(Calendar.YEAR)
        val month = utc.get(Calendar.MONTH)
        val maxDay = utc.getActualMaximum(Calendar.DAY_OF_MONTH)
        val start = ymdToEpochDay(year, month, 1)
        val end = ymdToEpochDay(year, month, maxDay)
        return start..end
    }

    fun formatSkDate(epochDay: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        val sdf = SimpleDateFormat("dd.MM.yyyy", SK_LOCALE).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(cal.time)
    }

    fun formatSkShortDateWithDay(epochDay: Long): String {
        val today = todayEpochDay()
        return when (epochDay) {
            today -> "Dnes (${formatSkDate(epochDay)})"
            today - 1 -> "Včera (${formatSkDate(epochDay)})"
            else -> {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    timeInMillis = epochDay * MILLIS_PER_DAY
                }
                val sdf = SimpleDateFormat("EEE dd.MM.yyyy", SK_LOCALE).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.format(cal.time).replaceFirstChar { it.titlecase(SK_LOCALE) }
            }
        }
    }

    fun formatSkDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd.MM.yyyy • HH:mm", SK_LOCALE)
        return sdf.format(epochMillis)
    }

    fun formatMinutesOfDay(minutesOfDay: Int): String {
        val normalized = ((minutesOfDay % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return String.format(SK_LOCALE, "%02d:%02d", h, m)
    }
}

object CourierNumberUtils {
    private val skSymbols = DecimalFormatSymbols(SK_LOCALE).apply {
        decimalSeparator = ','
        groupingSeparator = ' '
    }

    private val twoDecimals = DecimalFormat("#,##0.00", skSymbols)
    private val threeDecimals = DecimalFormat("#,##0.000", skSymbols)
    private val oneDecimal = DecimalFormat("#,##0.0", skSymbols)
    private val upToTwoDecimals = DecimalFormat("#,##0.##", skSymbols)

    fun parseDecimalInput(raw: String): Double? {
        val cleaned = raw.trim().replace(" ", "").replace(',', '.')
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()
    }

    fun formatInputDecimal(value: Double, decimals: Int = 2): String {
        val pattern = when (decimals) {
            3 -> "0.###"
            1 -> "0.#"
            else -> "0.##"
        }
        val symbols = DecimalFormatSymbols(SK_LOCALE).apply { decimalSeparator = ',' }
        return DecimalFormat(pattern, symbols).format(value)
    }

    fun formatEuro(amount: Double, signed: Boolean = false): String {
        val formatted = twoDecimals.format(amount)
        return if (signed && amount > 0.004) "+$formatted €" else "$formatted €"
    }

    fun formatHourlyEuro(amount: Double): String = "${twoDecimals.format(amount)} €/hod"

    fun formatPerKmEuro(amount: Double): String = "${twoDecimals.format(amount)} €/km"

    fun formatPricePerLiter(amount: Double): String = "${threeDecimals.format(amount)} €/l"

    fun formatLiters(liters: Double): String = "${twoDecimals.format(liters)} l"

    fun formatKm(km: Double): String = "${upToTwoDecimals.format(km)} km"

    fun formatConsumption(litersPer100Km: Double): String = "${oneDecimal.format(litersPer100Km)} l/100 km"

    fun formatDuration(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "$hours h $mins min"
            hours > 0 -> "$hours h 0 min"
            else -> "$mins min"
        }
    }
}
