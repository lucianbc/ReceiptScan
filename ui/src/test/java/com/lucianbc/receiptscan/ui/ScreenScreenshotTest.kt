package com.lucianbc.receiptscan.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.lucianbc.receiptscan.ui.fixtures.MockReceiptData
import com.lucianbc.receiptscan.ui.model.DraftReviewUiState
import com.lucianbc.receiptscan.ui.model.DraftsUiState
import com.lucianbc.receiptscan.ui.model.ExportsUiState
import com.lucianbc.receiptscan.ui.model.ReceiptDetailUiState
import com.lucianbc.receiptscan.ui.model.TransactionsUiState
import com.lucianbc.receiptscan.ui.screens.DraftReviewScreen
import com.lucianbc.receiptscan.ui.screens.DraftsScreen
import com.lucianbc.receiptscan.ui.screens.ExportsScreen
import com.lucianbc.receiptscan.ui.screens.ReceiptDetailScreen
import com.lucianbc.receiptscan.ui.screens.ScannerScreen
import com.lucianbc.receiptscan.ui.screens.SettingsScreen
import com.lucianbc.receiptscan.ui.screens.TransactionsScreen
import com.lucianbc.receiptscan.ui.theme.ReceiptScanTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class ScreenScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun transactionsLight() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                TransactionsScreen(
                    state = TransactionsUiState(receipts = MockReceiptData.receipts),
                    onCurrencySelected = {},
                    onMonthSelected = {},
                    onCategorySelected = {},
                    onToggleSearch = {},
                    onSearchQueryChange = {},
                    onReceiptClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/transactions_light.png")
    }

    @Test
    fun transactionsDark() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = true) {
                TransactionsScreen(
                    state = TransactionsUiState(receipts = MockReceiptData.receipts),
                    onCurrencySelected = {},
                    onMonthSelected = {},
                    onCategorySelected = {},
                    onToggleSearch = {},
                    onSearchQueryChange = {},
                    onReceiptClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/transactions_dark.png")
    }

    @Test
    fun transactionsEmpty() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                TransactionsScreen(
                    state = TransactionsUiState(receipts = emptyList()),
                    onCurrencySelected = {},
                    onMonthSelected = {},
                    onCategorySelected = {},
                    onToggleSearch = {},
                    onSearchQueryChange = {},
                    onReceiptClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/transactions_empty.png")
    }

    @Test
    fun receiptDetailDigitalLight() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                ReceiptDetailScreen(
                    state = ReceiptDetailUiState(receipt = MockReceiptData.receipts.first()),
                    onBackClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onShowOcrChange = {},
                    onOcrFilterSelected = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/receipt_detail_digital_light.png")
    }

    @Test
    fun receiptDetailDigitalDark() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = true) {
                ReceiptDetailScreen(
                    state = ReceiptDetailUiState(receipt = MockReceiptData.receipts.first()),
                    onBackClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onShowOcrChange = {},
                    onOcrFilterSelected = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/receipt_detail_digital_dark.png")
    }

    @Test
    fun receiptDetailOcrOverlay() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                ReceiptDetailScreen(
                    state = ReceiptDetailUiState(
                        receipt = MockReceiptData.receipts.first(),
                        showOcrOverlay = true,
                    ),
                    onBackClick = {},
                    onShareClick = {},
                    onDeleteClick = {},
                    onShowOcrChange = {},
                    onOcrFilterSelected = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/receipt_detail_ocr_overlay.png")
    }

    @Test
    fun scannerViewfinder() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                ScannerScreen(
                    flashOn = false,
                    isScanning = false,
                    onCloseClick = {},
                    onToggleFlash = {},
                    onCaptureClick = {},
                    onGalleryClick = {},
                    onAutoCropClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/scanner_viewfinder.png")
    }

    @Test
    fun scannerScanning() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                ScannerScreen(
                    flashOn = true,
                    isScanning = true,
                    onCloseClick = {},
                    onToggleFlash = {},
                    onCaptureClick = {},
                    onGalleryClick = {},
                    onAutoCropClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/scanner_scanning.png")
    }

    @Test
    fun draftsLight() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                DraftsScreen(
                    state = DraftsUiState(drafts = MockReceiptData.drafts),
                    onDraftClick = {},
                    onScanClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/drafts_light.png")
    }

    @Test
    fun draftsEmpty() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                DraftsScreen(
                    state = DraftsUiState(drafts = emptyList()),
                    onDraftClick = {},
                    onScanClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/drafts_empty.png")
    }

    @Test
    fun draftReviewLight() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                DraftReviewScreen(
                    state = DraftReviewUiState(draft = MockReceiptData.drafts.first()),
                    onBackClick = {},
                    onToggleOcrOverlay = {},
                    onOcrFilterSelected = {},
                    onMerchantChange = {},
                    onDateChange = {},
                    onCurrencySelected = {},
                    onCategorySelected = {},
                    onItemNameChange = { _, _ -> },
                    onItemPriceChange = { _, _ -> },
                    onRemoveItem = {},
                    onAddItem = {},
                    onDiscard = {},
                    onApproveSave = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/draft_review_light.png")
    }

    @Test
    fun draftReviewDark() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = true) {
                DraftReviewScreen(
                    state = DraftReviewUiState(draft = MockReceiptData.drafts.first()),
                    onBackClick = {},
                    onToggleOcrOverlay = {},
                    onOcrFilterSelected = {},
                    onMerchantChange = {},
                    onDateChange = {},
                    onCurrencySelected = {},
                    onCategorySelected = {},
                    onItemNameChange = { _, _ -> },
                    onItemPriceChange = { _, _ -> },
                    onRemoveItem = {},
                    onAddItem = {},
                    onDiscard = {},
                    onApproveSave = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/draft_review_dark.png")
    }

    @Test
    fun exportsLight() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                ExportsScreen(
                    state = ExportsUiState(exports = MockReceiptData.exports),
                    onOpenNewExportSheet = {},
                    onDismissNewExportSheet = {},
                    onStartExport = {},
                    onDownloadClick = {},
                    onCopyLinkClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/exports_light.png")
    }

    @Test
    fun exportsDark() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = true) {
                ExportsScreen(
                    state = ExportsUiState(exports = MockReceiptData.exports),
                    onOpenNewExportSheet = {},
                    onDismissNewExportSheet = {},
                    onStartExport = {},
                    onDownloadClick = {},
                    onCopyLinkClick = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/exports_dark.png")
    }

    @Test
    fun settingsLight() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = false) {
                SettingsScreen(
                    state = MockReceiptData.defaultSettings,
                    onDefaultCurrencySelected = {},
                    onDefaultCategorySelected = {},
                    onSendReceiptAnonymouslyChange = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/settings_light.png")
    }

    @Test
    fun settingsDark() {
        composeRule.setContent {
            ReceiptScanTheme(darkTheme = true) {
                SettingsScreen(
                    state = MockReceiptData.defaultSettings,
                    onDefaultCurrencySelected = {},
                    onDefaultCategorySelected = {},
                    onSendReceiptAnonymouslyChange = {},
                )
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/settings_dark.png")
    }
}
