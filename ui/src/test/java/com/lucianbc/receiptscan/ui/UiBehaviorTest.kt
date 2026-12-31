package com.lucianbc.receiptscan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.lucianbc.receiptscan.ui.fixtures.MockReceiptData
import com.lucianbc.receiptscan.ui.model.DraftReviewUiState
import com.lucianbc.receiptscan.ui.model.ExportsUiState
import com.lucianbc.receiptscan.ui.model.NewExportRequestUi
import com.lucianbc.receiptscan.ui.model.ReceiptDetailUiState
import com.lucianbc.receiptscan.ui.model.ReceiptLineItemUi
import com.lucianbc.receiptscan.ui.model.TransactionsUiState
import com.lucianbc.receiptscan.ui.screens.DraftReviewScreen
import com.lucianbc.receiptscan.ui.screens.ExportsScreen
import com.lucianbc.receiptscan.ui.screens.ReceiptDetailScreen
import com.lucianbc.receiptscan.ui.screens.SettingsScreen
import com.lucianbc.receiptscan.ui.screens.TransactionsScreen
import com.lucianbc.receiptscan.ui.theme.ReceiptScanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class UiBehaviorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun transactionsCategoryAndSearchFiltering() {
        var state by mutableStateOf(TransactionsUiState(receipts = MockReceiptData.receipts))

        composeRule.setContent {
            ReceiptScanTheme {
                TransactionsScreen(
                    state = state,
                    onCurrencySelected = { state = state.copy(selectedCurrency = it) },
                    onMonthSelected = { state = state.copy(selectedMonth = it) },
                    onCategorySelected = { state = state.copy(selectedCategory = it) },
                    onToggleSearch = {
                        val open = !state.searchOpen
                        state = state.copy(searchOpen = open, searchQuery = if (open) state.searchQuery else "")
                    },
                    onSearchQueryChange = { state = state.copy(searchQuery = it) },
                    onReceiptClick = {},
                )
            }
        }

        // Initially shows all December RON receipts (total = 377.80)
        composeRule.onNodeWithTag("summary_total").assertTextContains("377.80")

        // Filter to Coffee (5 to go = 30.00)
        composeRule.onNodeWithTag("cat_chip_coffee").performClick()
        composeRule.onNodeWithTag("summary_total").assertTextContains("30.00")
        composeRule.onNodeWithText("5 to go — Victoriei").assertIsDisplayed()

        // Reset to All and search for "Bolt"
        composeRule.onNodeWithTag("cat_chip_all").performClick()
        composeRule.onNodeWithTag("btn_toggle_search").performClick()
        composeRule.onNodeWithTag("search_input").performTextReplacement("Bolt")
        composeRule.onNodeWithTag("summary_total").assertTextContains("38.00")
        composeRule.onNodeWithText("Bolt Ride — Bucharest").assertIsDisplayed()
    }

    @Test
    fun draftReviewEditAddRemoveAndApprove() {
        var state by mutableStateOf(DraftReviewUiState(draft = MockReceiptData.drafts.first()))
        var approved = false

        composeRule.setContent {
            ReceiptScanTheme {
                DraftReviewScreen(
                    state = state,
                    onBackClick = {},
                    onToggleOcrOverlay = { state = state.copy(showOcrOverlay = !state.showOcrOverlay) },
                    onOcrFilterSelected = { state = state.copy(ocrFilter = it) },
                    onMerchantChange = { state = state.copy(draft = state.draft.copy(merchant = it)) },
                    onDateChange = { state = state.copy(draft = state.draft.copy(dateIso = it)) },
                    onCurrencySelected = { state = state.copy(draft = state.draft.copy(currency = it)) },
                    onCategorySelected = { state = state.copy(draft = state.draft.copy(category = it)) },
                    onItemNameChange = { id, name ->
                        state = state.copy(
                            draft = state.draft.copy(
                                items = state.draft.items.map { if (it.id == id) it.copy(name = name) else it },
                            ),
                        )
                    },
                    onItemPriceChange = { id, priceText ->
                        val parsed = priceText.toDoubleOrNull() ?: 0.0
                        state = state.copy(
                            draft = state.draft.copy(
                                items = state.draft.items.map { if (it.id == id) it.copy(price = parsed) else it },
                            ),
                        )
                    },
                    onRemoveItem = { id ->
                        state = state.copy(
                            draft = state.draft.copy(
                                items = state.draft.items.filterNot { it.id == id },
                            ),
                        )
                    },
                    onAddItem = {
                        state = state.copy(
                            draft = state.draft.copy(
                                items = state.draft.items + ReceiptLineItemUi("new", "New item", 0.0),
                            ),
                        )
                    },
                    onDiscard = {},
                    onApproveSave = { approved = true },
                )
            }
        }

        // Initial total: 14.99 + 16.49 + 19.50 + 9.89 = 60.87
        composeRule.onNodeWithTag("draft_live_total").performScrollTo().assertTextContains("60.87 RON")

        // Add item and set price to 10.00 -> total becomes 70.87
        composeRule.onNodeWithTag("draft_add_item").performScrollTo().performClick()
        composeRule.onNodeWithTag("draft_item_price_4").performScrollTo().performTextReplacement("10.00")
        composeRule.onNodeWithTag("draft_live_total").performScrollTo().assertTextContains("70.87 RON")

        // Remove first item (14.99) -> total becomes 55.88
        composeRule.onNodeWithTag("draft_remove_item_0").performScrollTo().performClick()
        composeRule.onNodeWithTag("draft_live_total").performScrollTo().assertTextContains("55.88 RON")

        // Approve triggers callback
        composeRule.onNodeWithTag("draft_approve_save").performClick()
        assertTrue(approved)
    }

    @Test
    fun receiptDetailTogglesDigitalAndOcrOverlay() {
        var state by mutableStateOf(ReceiptDetailUiState(receipt = MockReceiptData.receipts.first()))

        composeRule.setContent {
            ReceiptScanTheme {
                ReceiptDetailScreen(
                    state = state,
                    onBackClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onShowOcrChange = { state = state.copy(showOcrOverlay = it) },
                    onOcrFilterSelected = { state = state.copy(ocrFilter = it) },
                )
            }
        }

        composeRule.onNodeWithTag("detail_digital_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_original_ocr").performClick()
        composeRule.onNodeWithTag("detail_ocr_card").assertIsDisplayed()
        composeRule.onNodeWithText("Detected OCR Bounding Boxes").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_digital_receipt").performClick()
        composeRule.onNodeWithTag("detail_digital_card").assertIsDisplayed()
    }

    @Test
    fun exportsOpensSheetAndSubmitsRequest() {
        var state by mutableStateOf(ExportsUiState(exports = MockReceiptData.exports))
        var submittedRequest: NewExportRequestUi? = null

        composeRule.setContent {
            ReceiptScanTheme {
                ExportsScreen(
                    state = state,
                    onOpenNewExportSheet = { state = state.copy(showNewExportSheet = true) },
                    onDismissNewExportSheet = { state = state.copy(showNewExportSheet = false) },
                    onStartExport = {
                        submittedRequest = it
                        state = state.copy(showNewExportSheet = false)
                    },
                    onDownloadClick = {},
                    onCopyLinkClick = {},
                )
            }
        }

        composeRule.onNodeWithTag("btn_new_export").performClick()
        composeRule.onNodeWithTag("export_fmt_json").performClick()
        composeRule.onNodeWithTag("btn_start_export").performClick()

        assertNotNull(submittedRequest)
        assertEquals("JSON", submittedRequest?.format)
        assertFalse(state.showNewExportSheet)
    }

    @Test
    fun settingsAnonymousSharingDefaultsOffAndToggles() {
        var state by mutableStateOf(MockReceiptData.defaultSettings)

        composeRule.setContent {
            ReceiptScanTheme {
                SettingsScreen(
                    state = state,
                    onDefaultCurrencySelected = { state = state.copy(defaultCurrency = it) },
                    onDefaultCategorySelected = { state = state.copy(defaultCategory = it) },
                    onSendReceiptAnonymouslyChange = { state = state.copy(sendReceiptAnonymously = it) },
                )
            }
        }

        composeRule.onNodeWithText("Send Receipt Anonymously").assertIsDisplayed()
        composeRule.onNodeWithTag("switch_send_anonymously").assertIsOff()
        composeRule.onNodeWithTag("switch_send_anonymously").performClick()
        composeRule.onNodeWithTag("switch_send_anonymously").assertIsOn()
        assertTrue(state.sendReceiptAnonymously)
    }
}
