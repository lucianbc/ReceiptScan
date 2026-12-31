package com.lucianbc.receiptscan.ui.model

import java.util.Locale

data class ReceiptLineItemUi(
    val id: String,
    val name: String,
    val price: Double,
)

data class ReceiptUi(
    val id: String,
    val merchant: String,
    val category: ReceiptCategory,
    val dateIso: String,
    val monthLabel: String,
    val currency: String,
    val items: List<ReceiptLineItemUi>,
) {
    val total: Double
        get() = items.sumOf { it.price }
}

data class DraftUi(
    val id: String,
    val merchant: String,
    val category: ReceiptCategory,
    val dateIso: String,
    val currency: String,
    val confidencePercent: Int,
    val items: List<ReceiptLineItemUi>,
) {
    val total: Double
        get() = items.sumOf { it.price }
}

enum class ExportStatusUi(val label: String) {
    UPLOADING("Uploading…"),
    WAITING_DOWNLOAD("Ready"),
    COMPLETE("Complete"),
}

data class ExportItemUi(
    val id: String,
    val rangeLabel: String,
    val format: String,
    val contents: List<String>,
    val status: ExportStatusUi,
    val sizeLabel: String,
)

data class NewExportRequestUi(
    val rangeLabel: String,
    val format: String,
    val includeReceipts: Boolean,
    val includeItems: Boolean,
    val includeImages: Boolean,
)

enum class OcrFilter(val label: String) {
    ALL("All OCR"),
    MERCHANT("Merchant"),
    DATE("Date"),
    ITEMS("Items"),
    TOTAL("Total"),
}

data class TransactionsUiState(
    val availableCurrencies: List<String> = listOf("RON", "EUR", "GBP"),
    val availableMonths: List<String> = listOf("Dec 2026", "Nov 2026", "Oct 2026"),
    val selectedCurrency: String = "RON",
    val selectedMonth: String = "Dec 2026",
    val selectedCategory: ReceiptCategory? = null,
    val searchOpen: Boolean = false,
    val searchQuery: String = "",
    val receipts: List<ReceiptUi> = emptyList(),
) {
    val monthReceipts: List<ReceiptUi>
        get() = receipts.filter { it.currency == selectedCurrency && it.monthLabel == selectedMonth }

    val categoryTotals: Map<ReceiptCategory, Double>
        get() = monthReceipts.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.total } }

    val monthTotal: Double
        get() = monthReceipts.sumOf { it.total }

    val filteredReceipts: List<ReceiptUi>
        get() {
            val query = searchQuery.trim().lowercase(Locale.ROOT)
            return monthReceipts.filter { receipt ->
                val matchesCategory = selectedCategory == null || receipt.category == selectedCategory
                val matchesQuery = query.isEmpty() ||
                    receipt.merchant.lowercase(Locale.ROOT).contains(query) ||
                    receipt.category.displayName.lowercase(Locale.ROOT).contains(query) ||
                    receipt.items.any { it.name.lowercase(Locale.ROOT).contains(query) }
                matchesCategory && matchesQuery
            }
        }

    val shownTotal: Double
        get() = filteredReceipts.sumOf { it.total }
}

data class DraftsUiState(
    val drafts: List<DraftUi> = emptyList(),
)

data class DraftReviewUiState(
    val draft: DraftUi,
    val showOcrOverlay: Boolean = false,
    val ocrFilter: OcrFilter = OcrFilter.ALL,
    val availableCurrencies: List<String> = listOf("RON", "EUR", "GBP"),
)

data class ReceiptDetailUiState(
    val receipt: ReceiptUi,
    val showOcrOverlay: Boolean = false,
    val ocrFilter: OcrFilter = OcrFilter.ALL,
)

data class ExportsUiState(
    val exports: List<ExportItemUi> = emptyList(),
    val showNewExportSheet: Boolean = false,
)

data class SettingsUiState(
    val defaultCurrency: String = "RON",
    val defaultCategory: ReceiptCategory = ReceiptCategory.Grocery,
    val sendReceiptAnonymously: Boolean = false,
    val availableCurrencies: List<String> = listOf("RON", "EUR", "GBP"),
)

fun formatAmount(value: Double): String = String.format(Locale.US, "%.2f", value)

fun formatDateLabel(dateIso: String): String {
    val parts = dateIso.split("-")
    if (parts.size != 3) return dateIso
    val months = listOf(
        "Jan",
        "Feb",
        "Mar",
        "Apr",
        "May",
        "Jun",
        "Jul",
        "Aug",
        "Sep",
        "Oct",
        "Nov",
        "Dec",
    )
    val year = parts[0]
    val monthIdx = parts[1].toIntOrNull()?.minus(1) ?: return dateIso
    val day = parts[2].toIntOrNull() ?: return dateIso
    val monthName = months.getOrNull(monthIdx) ?: return dateIso
    return "$day $monthName $year"
}

fun monthLabelFromIso(dateIso: String, fallback: String): String {
    val parts = dateIso.split("-")
    if (parts.size < 2) return fallback
    val months = listOf(
        "Jan",
        "Feb",
        "Mar",
        "Apr",
        "May",
        "Jun",
        "Jul",
        "Aug",
        "Sep",
        "Oct",
        "Nov",
        "Dec",
    )
    val year = parts[0]
    val monthIdx = parts[1].toIntOrNull()?.minus(1) ?: return fallback
    val monthName = months.getOrNull(monthIdx) ?: return fallback
    return "$monthName $year"
}
