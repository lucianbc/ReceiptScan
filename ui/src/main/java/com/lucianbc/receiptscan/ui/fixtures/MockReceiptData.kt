package com.lucianbc.receiptscan.ui.fixtures

import com.lucianbc.receiptscan.ui.model.DraftUi
import com.lucianbc.receiptscan.ui.model.ExportItemUi
import com.lucianbc.receiptscan.ui.model.ExportStatusUi
import com.lucianbc.receiptscan.ui.model.ReceiptCategory
import com.lucianbc.receiptscan.ui.model.ReceiptLineItemUi
import com.lucianbc.receiptscan.ui.model.ReceiptUi
import com.lucianbc.receiptscan.ui.model.SettingsUiState

object MockReceiptData {
    val currencies = listOf("RON", "EUR", "GBP")
    val months = listOf("Dec 2026", "Nov 2026", "Oct 2026")

    val receipts = listOf(
        ReceiptUi(
            id = "r1",
            merchant = "S.C. PROFI ROM FOOD S.R.L.",
            category = ReceiptCategory.Grocery,
            dateIso = "2026-12-28",
            monthLabel = "Dec 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r1-i1", "Organic Milk 1L", 11.90),
                ReceiptLineItemUi("r1-i2", "Sourdough Bread", 14.50),
                ReceiptLineItemUi("r1-i3", "Cherry Tomatoes 500g", 16.20),
                ReceiptLineItemUi("r1-i4", "Olive Oil 500ml", 42.90),
                ReceiptLineItemUi("r1-i5", "Greek Yogurt 400g", 9.40),
            ),
        ),
        ReceiptUi(
            id = "r2",
            merchant = "5 to go — Victoriei",
            category = ReceiptCategory.Coffee,
            dateIso = "2026-12-27",
            monthLabel = "Dec 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r2-i1", "Flat White Oat", 18.00),
                ReceiptLineItemUi("r2-i2", "Butter Croissant", 12.00),
            ),
        ),
        ReceiptUi(
            id = "r3",
            merchant = "Bistro Ateneu",
            category = ReceiptCategory.Restaurant,
            dateIso = "2026-12-24",
            monthLabel = "Dec 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r3-i1", "Mushroom Risotto", 58.00),
                ReceiptLineItemUi("r3-i2", "Grilled Salmon", 76.00),
                ReceiptLineItemUi("r3-i3", "Sparkling Water x2", 24.00),
                ReceiptLineItemUi("r3-i4", "Espresso Tonic", 22.00),
            ),
        ),
        ReceiptUi(
            id = "r4",
            merchant = "Bolt Ride — Bucharest",
            category = ReceiptCategory.Transportation,
            dateIso = "2026-12-22",
            monthLabel = "Dec 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r4-i1", "Trip: Unirii → Pipera", 34.50),
                ReceiptLineItemUi("r4-i2", "City Service Fee", 3.50),
            ),
        ),
        ReceiptUi(
            id = "r5",
            merchant = "Mega Image Shop & Go",
            category = ReceiptCategory.Snack,
            dateIso = "2026-12-19",
            monthLabel = "Dec 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r5-i1", "Roasted Almonds 200g", 21.50),
                ReceiptLineItemUi("r5-i2", "Dark Chocolate 85%", 13.40),
            ),
        ),
        ReceiptUi(
            id = "r6",
            merchant = "Kaufland Barbu Vacarescu",
            category = ReceiptCategory.Grocery,
            dateIso = "2026-11-26",
            monthLabel = "Nov 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r6-i1", "Weekly Produce Box", 112.40),
                ReceiptLineItemUi("r6-i2", "Chicken Breast 1kg", 38.90),
                ReceiptLineItemUi("r6-i3", "Pasta & Sauce Bundle", 29.70),
            ),
        ),
        ReceiptUi(
            id = "r7",
            merchant = "Origo Coffee Roasters",
            category = ReceiptCategory.Coffee,
            dateIso = "2026-11-18",
            monthLabel = "Nov 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r7-i1", "V60 Ethiopia Filter", 24.00),
                ReceiptLineItemUi("r7-i2", "House Beans 250g", 65.00),
            ),
        ),
        ReceiptUi(
            id = "r8",
            merchant = "Carrefour Express",
            category = ReceiptCategory.Grocery,
            dateIso = "2026-10-15",
            monthLabel = "Oct 2026",
            currency = "RON",
            items = listOf(
                ReceiptLineItemUi("r8-i1", "Avocado x2", 17.80),
                ReceiptLineItemUi("r8-i2", "Eggs Free Range 10pk", 18.20),
                ReceiptLineItemUi("r8-i3", "Wholegrain Oats", 12.00),
            ),
        ),
        ReceiptUi(
            id = "r9",
            merchant = "REWE Markt Berlin",
            category = ReceiptCategory.Grocery,
            dateIso = "2026-12-14",
            monthLabel = "Dec 2026",
            currency = "EUR",
            items = listOf(
                ReceiptLineItemUi("r9-i1", "Fresh Pretzels x3", 3.60),
                ReceiptLineItemUi("r9-i2", "Bavarian Cheese", 5.90),
                ReceiptLineItemUi("r9-i3", "Orange Juice 1L", 2.85),
            ),
        ),
        ReceiptUi(
            id = "r10",
            merchant = "Monmouth Coffee Co.",
            category = ReceiptCategory.Coffee,
            dateIso = "2026-12-10",
            monthLabel = "Dec 2026",
            currency = "GBP",
            items = listOf(
                ReceiptLineItemUi("r10-i1", "Filter Coffee", 4.10),
                ReceiptLineItemUi("r10-i2", "Cardamom Bun", 3.80),
            ),
        ),
        ReceiptUi(
            id = "r11",
            merchant = "TfL Oyster Top-Up",
            category = ReceiptCategory.Transportation,
            dateIso = "2026-12-09",
            monthLabel = "Dec 2026",
            currency = "GBP",
            items = listOf(
                ReceiptLineItemUi("r11-i1", "Zone 1-2 Day Cap", 8.50),
            ),
        ),
    )

    val drafts = listOf(
        DraftUi(
            id = "d1",
            merchant = "LIDL DISCOUNT S.R.L.",
            category = ReceiptCategory.Grocery,
            dateIso = "2026-12-30",
            currency = "RON",
            confidencePercent = 92,
            items = listOf(
                ReceiptLineItemUi("d1-i1", "Fresh Berries 250g", 14.99),
                ReceiptLineItemUi("d1-i2", "Halloumi Cheese", 16.49),
                ReceiptLineItemUi("d1-i3", "Sparkling Water 6pk", 19.50),
                ReceiptLineItemUi("d1-i4", "Wholewheat Wraps", 9.89),
            ),
        ),
        DraftUi(
            id = "d2",
            merchant = "TUCANO COFFEE",
            category = ReceiptCategory.Coffee,
            dateIso = "2026-12-29",
            currency = "RON",
            confidencePercent = 78,
            items = listOf(
                ReceiptLineItemUi("d2-i1", "Cappuccino Large", 19.00),
                ReceiptLineItemUi("d2-i2", "Carrot Cake Slice", 24.00),
            ),
        ),
    )

    val exports = listOf(
        ExportItemUi(
            id = "e1",
            rangeLabel = "01 Dec – 28 Dec 2026",
            format = "CSV",
            contents = listOf("Receipts", "Line items"),
            status = ExportStatusUi.COMPLETE,
            sizeLabel = "142 KB",
        ),
        ExportItemUi(
            id = "e2",
            rangeLabel = "01 Nov – 30 Nov 2026",
            format = "ZIP",
            contents = listOf("Receipts", "Images"),
            status = ExportStatusUi.WAITING_DOWNLOAD,
            sizeLabel = "18.4 MB",
        ),
        ExportItemUi(
            id = "e3",
            rangeLabel = "Q3 2026",
            format = "JSON",
            contents = listOf("Receipts", "Line items", "Categories"),
            status = ExportStatusUi.COMPLETE,
            sizeLabel = "488 KB",
        ),
    )

    val defaultSettings = SettingsUiState(
        defaultCurrency = "RON",
        defaultCategory = ReceiptCategory.Grocery,
        sendReceiptAnonymously = false,
        availableCurrencies = currencies,
    )

    fun createScannedDraft(
        id: String,
        sourceLabel: String,
        defaultCurrency: String,
        defaultCategory: ReceiptCategory,
    ): DraftUi = DraftUi(
        id = id,
        merchant = if (sourceLabel == "gallery") "CARREFOUR MARKET" else "MEGA IMAGE",
        category = defaultCategory,
        dateIso = "2026-12-31",
        currency = defaultCurrency,
        confidencePercent = 95,
        items = listOf(
            ReceiptLineItemUi("$id-i1", "Avocado x2", 16.80),
            ReceiptLineItemUi("$id-i2", "Kombucha Ginger", 12.50),
            ReceiptLineItemUi("$id-i3", "Almond Granola", 21.20),
            ReceiptLineItemUi("$id-i4", "Single Espresso", 9.50),
        ),
    )
}
