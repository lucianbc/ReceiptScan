package com.lucianbc.receiptscan.presentation

import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.presentation.home.exports.form.extractDateRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.*

class FragmentsAndPickersTest {

    @Test
    fun `DateRangeFragment extractDateRange handles empty and unsorted lists`() {
        assertNull(extractDateRange(emptyList()))
        val d1 = Date(1000)
        val d2 = Date(2000)
        val d3 = Date(3000)
        assertEquals(d1 to d1, extractDateRange(listOf(d1)))
        assertEquals(d1 to d3, extractDateRange(listOf(d3, d1, d2)))
    }

    @Test
    fun `filterCategories matches displayName case-insensitively`() {
        val all = Category.values().toList()
        val matched = filterCategories("others", all)
        assertEquals(listOf(Category.NotAssigned), matched)
        assertEquals(all, filterCategories("   ", all))
    }
}
