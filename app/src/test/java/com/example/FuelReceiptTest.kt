package com.example

import com.example.domain.ReceiptOcrParser
import com.example.ui.FuelFormState
import org.junit.Assert.*
import org.junit.Test

class FuelReceiptTest {
    private fun scan(text: String) = FuelFormState().withReceipt(ReceiptOcrParser.parse(text))

    @Test fun separateLinesKeepBothFieldsEditable() {
        val form = scan("Množstvo 32,50 L\nCena za liter 1,540 EUR/L\nCELKOM 50,05 EUR")
        assertFalse(form.calculateLiters)
        assertFalse(form.calculatePrice)
        assertEquals(32.5, form.computedLiters!!, 0.000001)
        assertEquals(1.54, form.computedPricePerLiter!!, 0.000001)
        assertTrue(form.receiptOcrHint!!.contains("litre"))
        val edited = form.copy(litersInput = "32,49", pricePerLiterInput = "1,541")
        assertEquals(32.49, edited.computedLiters!!, 0.000001)
        assertEquals(1.541, edited.computedPricePerLiter!!, 0.000001)
    }

    @Test fun roundedTotalDoesNotChangeLitersOrPrice() {
        val form = scan("30,02 L x 1,629 EUR/L\nSPOLU 48,90 EUR")
        assertEquals(30.02, form.computedLiters!!, 0.000001)
        assertEquals(1.629, form.computedPricePerLiter!!, 0.000001)
        assertEquals(48.9 / 1.629, form.copy(litersInput = "").computedLiters!!, 0.000001)
        assertEquals(48.9 / 30.02, form.copy(pricePerLiterInput = "").computedPricePerLiter!!, 0.000001)
    }

    @Test fun missingPriceIsCalculated() {
        val form = scan("28,50 L\nCELKOM 45,60 EUR")
        assertTrue(form.calculatePrice)
        assertFalse(form.calculateLiters)
        assertEquals(1.6, form.computedPricePerLiter!!, 0.000001)
    }

    @Test fun missingLitersDoNotReusePreviousScan() {
        val form = scan("20,00 L x 1,599 EUR/L\nSPOLU 31,98 EUR")
            .withReceipt(ReceiptOcrParser.parse("Cena 1,500 EUR/L\nSPOLU 45,00 EUR"))
        assertTrue(form.calculateLiters)
        assertTrue(form.litersInput.isEmpty())
        assertEquals(30.0, form.computedLiters!!, 0.000001)
    }
}
