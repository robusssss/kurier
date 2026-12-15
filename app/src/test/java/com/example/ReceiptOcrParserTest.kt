package com.example

import com.example.domain.CourierDateUtils
import com.example.domain.ReceiptOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class ReceiptOcrParserTest {

    @Test
    fun parse_slovnaftStyleReceipt_extractsTotalPriceLitersAndDate() {
        val raw = """
            SLOVNAFT, a.s.
            Dátum: 14.12.2026 15:42
            EVO Diesel
            32,98 l x 1,589 EUR
            Základ DPH 23%: 42,60
            DPH 23%: 9,80
            SPOLU EUR 52,40
            Platba kartou
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)
        assertEquals(52.40, parsed.totalCostEur!!, 0.001)
        assertEquals(1.589, parsed.pricePerLiterEur!!, 0.0001)
        assertEquals(32.98, parsed.liters!!, 0.001)
        assertEquals(
            CourierDateUtils.ymdToEpochDay(2026, Calendar.DECEMBER, 14),
            parsed.dateEpochDay,
        )
    }

    @Test
    fun parse_splitLineTotalWithKUhrade_extractsCorrectFields() {
        val raw = """
            OMV Slovensko
            09. 12. 2026
            MaxxMotion 95
            30,02 L
            1,629 €/l
            K ÚHRADE
            48,90 EUR
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)
        assertEquals(48.90, parsed.totalCostEur!!, 0.001)
        assertEquals(1.629, parsed.pricePerLiterEur!!, 0.0001)
        assertEquals(30.02, parsed.liters!!, 0.001)
        assertEquals(
            CourierDateUtils.ymdToEpochDay(2026, Calendar.DECEMBER, 9),
            parsed.dateEpochDay,
        )
    }

    @Test
    fun parse_litersAndCelkomWithoutExplicitUnitPrice_extractsLitersAndTotal() {
        val raw = """
            SHELL Slovakia
            01.11.2026
            FuelSave Natural 95
            28,50 l
            CELKOM 45,60
        """.trimIndent()

        val parsed = ReceiptOcrParser.parse(raw)
        assertEquals(45.60, parsed.totalCostEur!!, 0.001)
        assertEquals(28.50, parsed.liters!!, 0.001)
        assertNull(parsed.pricePerLiterEur)
        assertNotNull(parsed.dateEpochDay)
    }
}
