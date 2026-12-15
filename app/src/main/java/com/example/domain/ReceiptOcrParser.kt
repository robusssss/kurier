package com.example.domain

import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

data class ParsedReceiptData(
    val totalCostEur: Double? = null,
    val pricePerLiterEur: Double? = null,
    val liters: Double? = null,
    val dateEpochDay: Long? = null,
    val derivedTotal: Boolean = false,
) {
    val hasAnyField: Boolean
        get() = totalCostEur != null || pricePerLiterEur != null || liters != null || dateEpochDay != null
}

object ReceiptOcrParser {

    // ML Kit may return the label column first, followed by all values.
    data class Fragment(val text: String, val left: Int, val centerY: Float, val height: Int)

    fun readRows(parts: List<Fragment>): String {
        val rows = mutableListOf<MutableList<Fragment>>()
        for (part in parts.sortedBy { it.centerY }) {
            val row = rows.lastOrNull()
            val anchor = row?.firstOrNull()
            if (row != null && anchor != null &&
                part.centerY - anchor.centerY <= minOf(part.height, anchor.height) * 0.62f
            ) {
                row.add(part)
            } else {
                rows.add(mutableListOf(part))
            }
        }
        return rows.joinToString("\n") { row ->
            row.sortedBy { it.left }.joinToString(" ") { it.text }
        }
    }

    private val dateRegex = Regex("""\b(0?[1-9]|[12]\d|3[01])\s*\.\s*(0?[1-9]|1[0-2])\s*\.\s*(20\d{2})\b""")
    private val decimalNumberRegex = Regex("""(?<!\d)(\d{1,5}\s*[.,]\s*\d{2,3})(?!\d)""")
    private val twoDecimalNumberRegex = Regex("""(?<!\d)(\d{1,5}\s*[.,]\s*\d{2})(?!\d)""")
    private val litersAndPriceRegex = Regex(
        """(\d{1,3}\s*[.,]\s*\d{1,3})\s*(?:l|ltr)\b[^0-9\n]{0,12}[xX*×]\s*(\d\s*[.,]\s*\d{2,3})""",
        RegexOption.IGNORE_CASE,
    )
    private val litersRegex = Regex(
        """(\d{1,3}\s*[.,]\s*\d{1,3})\s*(?:l|ltr)(?![a-zA-Z])""",
        RegexOption.IGNORE_CASE,
    )
    private val unitPriceExplicitRegex = Regex(
        """(?<!\d)([0-9IiLl|]\s*[.,]\s*\d{2,3})\s*(?:€|EUR)?\s*/\s*[lLiI1|](?!\w)""",
        RegexOption.IGNORE_CASE,
    )
    private val multiplyPriceRegex = Regex(
        """[xX*×]\s*(\d\s*[.,]\s*\d{2,3})(?!\d)""",
    )

    private val priceLabel = Regex("""\bCENA\s+ZA\s+LITER\b""")
    private val amountWithCurrency = Regex("""(?<!\d)(\d{1,5}\s*[.,]\s*\d{2})(?!\d)\s*(?:EUR|€)(?!\s*/)""", RegexOption.IGNORE_CASE)

    private val totalTier1Keywords = listOf("K UHRADE", "CELKOM", "SPOLU", "CELKOVA SUMA", "SUMA SPOLU")
    private val totalTier2Keywords = listOf("PLATBA", "KARTOU", "HOTOVOST", "ZAPLATENE", "SUMA")
    private val ignoredTotalKeywords = listOf("DPH", "ZAKLAD", "ZLAVA", "BODY", "IC DPH", "ICO", "DIC", "DKP", "/L")

    fun parse(rawText: String): ParsedReceiptData {
        if (rawText.isBlank()) return ParsedReceiptData()

        val lines = rawText
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val normalizedLines = lines.map { normalizeForKeywords(it) }

        val dateEpochDay = extractDateEpochDay(lines)
        var totalCost = extractTotalCost(lines, normalizedLines)
        val (liters, explicitPrice) = extractLitersAndPrice(lines, normalizedLines, totalCost)

        val pricePerLiter = explicitPrice
            ?: extractFallbackFuelPrice(lines, normalizedLines, totalCost, liters)

        // A column mix-up can put the quantity into the amount field.
        if (liters != null && totalCost == liters && pricePerLiter != 1.0) {
            totalCost = null
        }
        val derivedTotal = totalCost == null && liters != null && pricePerLiter != null
        if (totalCost == null && liters != null && pricePerLiter != null) {
            totalCost = liters * pricePerLiter
        }

        return ParsedReceiptData(
            totalCostEur = totalCost,
            pricePerLiterEur = pricePerLiter,
            liters = liters,
            dateEpochDay = dateEpochDay,
            derivedTotal = derivedTotal,
        )
    }

    private fun extractDateEpochDay(lines: List<String>): Long? {
        for (line in lines) {
            val match = dateRegex.find(line) ?: continue
            val day = match.groupValues[1].toIntOrNull() ?: continue
            val month = match.groupValues[2].toIntOrNull() ?: continue
            val year = match.groupValues[3].toIntOrNull() ?: continue
            if (isValidCalendarDate(year, month, day)) {
                return CourierDateUtils.ymdToEpochDay(year, month - 1, day)
            }
        }
        return null
    }

    private fun isValidCalendarDate(year: Int, monthOneBased: Int, day: Int): Boolean {
        return try {
            val cal = Calendar.getInstance().apply {
                isLenient = false
                clear()
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, monthOneBased - 1)
                set(Calendar.DAY_OF_MONTH, day)
            }
            cal.timeInMillis
            true
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun extractTotalCost(
        lines: List<String>,
        normalizedLines: List<String>,
    ): Double? {
        // Tier 1: SPOLU, CELKOM, K ÚHRADE
        findAmountNearKeywords(lines, normalizedLines, totalTier1Keywords)?.let { return it }

        // Tier 2: PLATBA, KARTOU, HOTOVOSŤ, SUMA
        findAmountNearKeywords(lines, normalizedLines, totalTier2Keywords)?.let { return it }

        // A detached currency amount is stronger evidence than a nearby quantity.
        return lines.indices.reversed().firstNotNullOfOrNull { i ->
            if (ignoredTotalKeywords.any { normalizedLines[i].contains(it) }) null
            else moneyOnLine(lines[i], normalizedLines[i], requireCurrency = true)
        }
    }

    private fun moneyOnLine(line: String, norm: String, requireCurrency: Boolean): Double? {
        val cleaned = dateRegex.replace(line, " ")
        val currency = amountWithCurrency.findAll(cleaned).lastOrNull()
        if (currency != null) return parseOcrNumber(currency.groupValues[1])?.takeIf { it in 0.01..5000.0 }
        if (requireCurrency || litersRegex.containsMatchIn(cleaned) ||
            unitPriceExplicitRegex.containsMatchIn(cleaned) || priceLabel.containsMatchIn(norm) ||
            norm.contains("MNOZSTVO")) return null
        return twoDecimalNumberRegex.findAll(cleaned).lastOrNull()?.let {
            parseOcrNumber(it.groupValues[1])?.takeIf { n -> n in 0.01..5000.0 }
        }
    }

    private fun findAmountNearKeywords(
        lines: List<String>,
        normalizedLines: List<String>,
        keywords: List<String>,
    ): Double? {
        val labels = lines.indices.reversed().filter { i ->
            val norm = normalizedLines[i]
            ignoredTotalKeywords.none { norm.contains(it) } && keywords.any { norm.contains(it) }
        }
        for (i in labels) {
            moneyOnLine(lines[i], normalizedLines[i], false)?.let { return it }
        }
        for (currencyOnly in listOf(true, false)) {
            for (i in labels) {
                for (j in i + 1..minOf(i + 4, lines.lastIndex)) {
                    val norm = normalizedLines[j]
                    if (ignoredTotalKeywords.any { norm.contains(it) }) continue
                    if (!currencyOnly && j > i + 2) continue
                    moneyOnLine(lines[j], norm, currencyOnly)?.let { return it }
                }
            }
        }
        return null
    }

    private fun extractLitersAndPrice(
        lines: List<String>,
        normalizedLines: List<String>,
        totalCost: Double?,
    ): Pair<Double?, Double?> {
        var foundLiters: Double? = null
        var foundPrice: Double? = null

        // 1. Check combined "31,45 l x 1,589" pattern
        for (line in lines) {
            val combined = litersAndPriceRegex.find(line)
            if (combined != null) {
                val l = parseOcrNumber(combined.groupValues[1])
                val p = parseOcrNumber(combined.groupValues[2])
                if (l != null && l in 0.5..500.0) foundLiters = l
                if (p != null && p in 1.0..2.6) foundPrice = p
                if (foundLiters != null && foundPrice != null) {
                    return foundLiters to foundPrice
                }
            }
        }

        // 2. Check explicit liters ("31,45 l" / "31.45 L")
        for (i in lines.indices) {
            val norm = normalizedLines[i]
            if (norm.contains("SPOLU") || norm.contains("CELKOM") || norm.contains("UHRADE")) continue
            val lMatch = litersRegex.find(lines[i])
            if (lMatch != null) {
                val l = parseOcrNumber(lMatch.groupValues[1])
                if (l != null && l in 0.5..500.0) {
                    foundLiters = l
                    break
                }
            }
        }

        // 3. Check explicit unit price ("1,589 €/l" or "x 1,589")
        for (line in lines) {
            val explicitMatch = unitPriceExplicitRegex.find(line) ?: multiplyPriceRegex.find(line)
            if (explicitMatch != null) {
                val digits = explicitMatch.groupValues[1].replace(Regex("[IiLl|]"), "1")
                val p = parseOcrNumber(digits)
                if (p != null && p in 1.0..2.6) {
                    foundPrice = p
                    break
                }
            }
        }

        // 4. If liters keyword exists without "L" suffix on same line
        if (foundLiters == null) {
            for (i in lines.indices) {
                val norm = normalizedLines[i]
                if (norm.contains("MNOZSTVO") || norm.contains("LITRE") || norm.contains("LITROV")) {
                    val nums = decimalNumberRegex.findAll(lines[i])
                        .mapNotNull { parseOcrNumber(it.groupValues[1]) }
                        .filter { it in 0.5..500.0 && it != totalCost }
                        .toList()
                    if (nums.isNotEmpty()) {
                        foundLiters = nums.first()
                        break
                    }
                }
            }
        }

        return foundLiters to foundPrice
    }

    private fun extractFallbackFuelPrice(
        lines: List<String>,
        normalizedLines: List<String>,
        totalCost: Double?,
        liters: Double?,
    ): Double? {
        val threeDecimalPreferred = mutableListOf<Double>()
        val twoDecimalPreferred = mutableListOf<Double>()
        val widerThreeDecimal = mutableListOf<Double>()

        for (i in lines.indices) {
            val norm = normalizedLines[i]
            // Skip metadata/tax/total lines
            if (norm.contains("DPH") || norm.contains("ZAKLAD") ||
                norm.contains("SPOLU") || norm.contains("CELKOM") || norm.contains("UHRADE")
            ) {
                continue
            }
            for (match in decimalNumberRegex.findAll(lines[i])) {
                val rawNum = match.groupValues[1].replace(" ", "")
                val value = parseOcrNumber(rawNum) ?: continue
                if (totalCost != null && kotlin.math.abs(value - totalCost) < 0.001 && (liters == null || kotlin.math.abs(liters - 1.0) > 0.05)) {
                    continue
                }
                if (liters != null && kotlin.math.abs(value - liters) < 0.001) {
                    continue
                }
                val decimalPartLen = rawNum.substringAfterLast('.', rawNum.substringAfterLast(',', "")).length
                if (value in 1.30..1.90) {
                    if (decimalPartLen == 3) threeDecimalPreferred.add(value)
                    else twoDecimalPreferred.add(value)
                } else if (value in 1.10..2.50 && decimalPartLen == 3) {
                    widerThreeDecimal.add(value)
                }
            }
        }

        return threeDecimalPreferred.firstOrNull()
            ?: twoDecimalPreferred.firstOrNull()
            ?: widerThreeDecimal.firstOrNull()
    }

    private fun parseOcrNumber(raw: String): Double? {
        return CourierNumberUtils.parseDecimalInput(raw)
    }

    private fun normalizeForKeywords(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .uppercase(Locale.US)
    }
}
