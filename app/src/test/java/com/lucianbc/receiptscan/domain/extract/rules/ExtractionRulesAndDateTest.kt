package com.lucianbc.receiptscan.domain.extract.rules

import com.lucianbc.receiptscan.domain.extract.Extractor
import com.lucianbc.receiptscan.domain.extract.OcrElement
import com.lucianbc.receiptscan.domain.extract.ReceiptDefaults
import com.lucianbc.receiptscan.domain.model.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.*

class ExtractionRulesAndDateTest {

    @Test
    fun `findDatesWithPatterns normalizes O and o to zero and enforces boundaries`() {
        val dates = findDatesWithPatterns("Date: 12/O5/202O").toList()
        assertEquals(1, dates.size)
        assertEquals("12-05-2020", dates.first().show())

        val isoDates = findDatesWithPatterns("2025-05-26").toList()
        assertEquals(1, isoDates.size)
        assertEquals("26-05-2025", isoDates.first().show())
    }

    @Test
    fun `findDatesWithPatterns rejects invalid lenient dates and arbitrary 8-digit numbers`() {
        assertTrue(findDatesWithPatterns("32/13/2020").toList().isEmpty())
        assertTrue(findDatesWithPatterns("Code: 87651201").toList().isEmpty())
    }

    @Test
    fun `RawReceipt sorts final flushed line by left coordinate and handles empty input`() {
        val empty = RawReceipt.create(emptySequence())
        assertEquals("", empty.text)

        val elements = sequenceOf(
            OcrElement("RIGHT", top = 100, bottom = 120, left = 200, right = 260),
            OcrElement("LEFT", top = 102, bottom = 122, left = 10, right = 80)
        )
        val raw = RawReceipt.create(elements)
        val lines = raw.toList()
        assertEquals(1, lines.size)
        assertEquals("LEFT RIGHT", lines.first().text)
    }

    @Test
    fun `ProductsAndTotalStrategy recognizes amount, clears lastKey, and handles empty receipt`() {
        val emptyResult = ProductsAndTotalStrategy(RawReceipt.create(emptySequence())).execute()
        assertNull(emptyResult.first)
        assertTrue(emptyResult.second.isEmpty())

        val elements = sequenceOf(
            OcrElement("Coffee", top = 10, bottom = 30, left = 0, right = 60),
            OcrElement("12.50", top = 12, bottom = 32, left = 240, right = 300),
            OcrElement("99.99", top = 15, bottom = 35, left = 240, right = 300),
            OcrElement("Amount", top = 60, bottom = 80, left = 0, right = 70),
            OcrElement("12.50", top = 62, bottom = 82, left = 240, right = 300)
        )
        val (total, products) = ProductsAndTotalStrategy(RawReceipt.create(elements)).execute()
        assertEquals(12.50f, total)
        assertEquals(1, products.size)
        assertEquals("COFFEE", products.first().name)
        assertEquals(12.50f, products.first().price)
    }

    @Test
    fun `Extractor handles single-use constrainedOnce sequence without throwing`() {
        val defaults = object : ReceiptDefaults {
            override val currency: Currency = Currency.getInstance("RON")
            override val category: Category = Category.Grocery
        }
        val singleUse = sequenceOf(
            OcrElement("ACME MARKET", top = 0, bottom = 30, left = 0, right = 200),
            OcrElement("TOTAL", top = 100, bottom = 120, left = 0, right = 80),
            OcrElement("25.00", top = 100, bottom = 120, left = 220, right = 300)
        ).constrainOnce()

        val draft = Extractor(defaults).invoke(singleUse)
        assertEquals("ACME MARKET", draft.merchantName)
        assertNotNull(draft.date)
        assertEquals(3, draft.ocrElements.size)
    }
}
