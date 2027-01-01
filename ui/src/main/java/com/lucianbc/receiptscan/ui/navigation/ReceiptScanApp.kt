package com.lucianbc.receiptscan.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lucianbc.receiptscan.ui.components.ReceiptScanBottomBar
import com.lucianbc.receiptscan.ui.components.ReceiptScanTab
import com.lucianbc.receiptscan.ui.fixtures.MockReceiptData
import com.lucianbc.receiptscan.ui.model.DraftReviewUiState
import com.lucianbc.receiptscan.ui.model.DraftUi
import com.lucianbc.receiptscan.ui.model.DraftsUiState
import com.lucianbc.receiptscan.ui.model.ExportItemUi
import com.lucianbc.receiptscan.ui.model.ExportStatusUi
import com.lucianbc.receiptscan.ui.model.ExportsUiState
import com.lucianbc.receiptscan.ui.model.OcrFilter
import com.lucianbc.receiptscan.ui.model.ReceiptDetailUiState
import com.lucianbc.receiptscan.ui.model.ReceiptLineItemUi
import com.lucianbc.receiptscan.ui.model.ReceiptUi
import com.lucianbc.receiptscan.ui.model.TransactionsUiState
import com.lucianbc.receiptscan.ui.model.monthLabelFromIso
import com.lucianbc.receiptscan.ui.screens.DraftReviewScreen
import com.lucianbc.receiptscan.ui.screens.DraftsScreen
import com.lucianbc.receiptscan.ui.screens.ExportsScreen
import com.lucianbc.receiptscan.ui.screens.ReceiptDetailScreen
import com.lucianbc.receiptscan.ui.screens.ScannerScreen
import com.lucianbc.receiptscan.ui.screens.SettingsScreen
import com.lucianbc.receiptscan.ui.screens.TransactionsScreen
import com.lucianbc.receiptscan.ui.theme.ReceiptScanTheme
import com.lucianbc.receiptscan.ui.theme.ScannerBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ReceiptScanApp(darkTheme: Boolean = false) {
    ReceiptScanTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()
        val scope = rememberCoroutineScope()

        var transactionsState by remember {
            mutableStateOf(TransactionsUiState(receipts = MockReceiptData.receipts))
        }
        var draftsState by remember {
            mutableStateOf(DraftsUiState(drafts = MockReceiptData.drafts))
        }
        var exportsState by remember {
            mutableStateOf(ExportsUiState(exports = MockReceiptData.exports))
        }
        var settingsState by remember { mutableStateOf(MockReceiptData.defaultSettings) }

        var activeReceiptId by remember { mutableStateOf<String?>(null) }
        var detailShowOcr by remember { mutableStateOf(false) }
        var detailOcrFilter by remember { mutableStateOf(OcrFilter.ALL) }

        var activeDraftId by remember { mutableStateOf<String?>(null) }
        var draftShowOcr by remember { mutableStateOf(false) }
        var draftOcrFilter by remember { mutableStateOf(OcrFilter.ALL) }

        var scannerFlashOn by remember { mutableStateOf(false) }
        var isScanning by remember { mutableStateOf(false) }

        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: ReceiptScanTab.Home.route
        val selectedTab = ReceiptScanTab.entries.firstOrNull { it.route == currentRoute }

        fun triggerMockScan(sourceLabel: String) {
            if (isScanning) return
            isScanning = true
            scope.launch {
                delay(900)
                val newId = "d-${System.currentTimeMillis()}"
                val newDraft = MockReceiptData.createScannedDraft(
                    id = newId,
                    sourceLabel = sourceLabel,
                    defaultCurrency = settingsState.defaultCurrency,
                    defaultCategory = settingsState.defaultCategory,
                )
                draftsState = draftsState.copy(drafts = listOf(newDraft) + draftsState.drafts)
                activeDraftId = newId
                draftShowOcr = false
                isScanning = false
                navController.navigate("draft_review") {
                    popUpTo("scanner") { inclusive = true }
                }
            }
        }

        Scaffold(
            bottomBar = {
                if (selectedTab != null) {
                    ReceiptScanBottomBar(
                        selectedTab = selectedTab,
                        draftCount = draftsState.drafts.size,
                        onTabSelected = { tab ->
                            navController.navigate(tab.route) {
                                popUpTo(ReceiptScanTab.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onScanClick = {
                            navController.navigate("scanner")
                        },
                    )
                }
            },
        ) { innerPadding ->
            val rootBg = if (currentRoute == "scanner") {
                ScannerBackground
            } else {
                MaterialTheme.colorScheme.background
            }
            val bottomModifier = when {
                selectedTab != null -> Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                currentRoute == "draft_review" -> Modifier
                else -> Modifier.navigationBarsPadding()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(rootBg)
                    .statusBarsPadding()
                    .then(bottomModifier),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ReceiptScanTab.Home.route,
                ) {
                    composable(ReceiptScanTab.Home.route) {
                        TransactionsScreen(
                            state = transactionsState,
                            onCurrencySelected = { currency ->
                                transactionsState = transactionsState.copy(
                                    selectedCurrency = currency,
                                    selectedCategory = null,
                                )
                            },
                            onMonthSelected = { month ->
                                transactionsState = transactionsState.copy(selectedMonth = month)
                            },
                            onCategorySelected = { category ->
                                transactionsState = transactionsState.copy(selectedCategory = category)
                            },
                            onToggleSearch = {
                                val nextOpen = !transactionsState.searchOpen
                                transactionsState = transactionsState.copy(
                                    searchOpen = nextOpen,
                                    searchQuery = if (nextOpen) transactionsState.searchQuery else "",
                                )
                            },
                            onSearchQueryChange = { query ->
                                transactionsState = transactionsState.copy(searchQuery = query)
                            },
                            onReceiptClick = { receipt ->
                                activeReceiptId = receipt.id
                                detailShowOcr = false
                                detailOcrFilter = OcrFilter.ALL
                                navController.navigate("receipt_detail")
                            },
                        )
                    }

                    composable(ReceiptScanTab.Drafts.route) {
                        DraftsScreen(
                            state = draftsState,
                            onDraftClick = { draft ->
                                activeDraftId = draft.id
                                draftShowOcr = false
                                draftOcrFilter = OcrFilter.ALL
                                navController.navigate("draft_review")
                            },
                            onScanClick = { navController.navigate("scanner") },
                        )
                    }

                    composable(ReceiptScanTab.Exports.route) {
                        ExportsScreen(
                            state = exportsState,
                            onOpenNewExportSheet = {
                                exportsState = exportsState.copy(showNewExportSheet = true)
                            },
                            onDismissNewExportSheet = {
                                exportsState = exportsState.copy(showNewExportSheet = false)
                            },
                            onStartExport = { request ->
                                val contents = buildList {
                                    if (request.includeReceipts) add("Receipts")
                                    if (request.includeItems) add("Line items")
                                    if (request.includeImages) add("Images")
                                }.ifEmpty { listOf("Receipts") }
                                val newId = "e-${System.currentTimeMillis()}"
                                val newJob = ExportItemUi(
                                    id = newId,
                                    rangeLabel = request.rangeLabel,
                                    format = request.format,
                                    contents = contents,
                                    status = ExportStatusUi.UPLOADING,
                                    sizeLabel = "Preparing…",
                                )
                                exportsState = exportsState.copy(
                                    exports = listOf(newJob) + exportsState.exports,
                                    showNewExportSheet = false,
                                )
                                scope.launch {
                                    delay(1500)
                                    exportsState = exportsState.copy(
                                        exports = exportsState.exports.map { item ->
                                            if (item.id == newId) {
                                                item.copy(
                                                    status = ExportStatusUi.COMPLETE,
                                                    sizeLabel = if (request.format == "ZIP") "11.2 MB" else "196 KB",
                                                )
                                            } else {
                                                item
                                            }
                                        },
                                    )
                                }
                            },
                            onDownloadClick = {},
                            onCopyLinkClick = {},
                        )
                    }

                    composable(ReceiptScanTab.Settings.route) {
                        SettingsScreen(
                            state = settingsState,
                            onDefaultCurrencySelected = { currency ->
                                settingsState = settingsState.copy(defaultCurrency = currency)
                            },
                            onDefaultCategorySelected = { category ->
                                settingsState = settingsState.copy(defaultCategory = category)
                            },
                            onSendReceiptAnonymouslyChange = { enabled ->
                                settingsState = settingsState.copy(sendReceiptAnonymously = enabled)
                            },
                        )
                    }

                    composable("receipt_detail") {
                        val receipt = transactionsState.receipts.firstOrNull { it.id == activeReceiptId }
                            ?: transactionsState.receipts.firstOrNull()
                        if (receipt != null) {
                            ReceiptDetailScreen(
                                state = ReceiptDetailUiState(
                                    receipt = receipt,
                                    showOcrOverlay = detailShowOcr,
                                    ocrFilter = detailOcrFilter,
                                ),
                                onBackClick = { navController.popBackStack() },
                                onShareClick = {},
                                onDeleteClick = {
                                    transactionsState = transactionsState.copy(
                                        receipts = transactionsState.receipts.filterNot { it.id == receipt.id },
                                    )
                                    navController.popBackStack()
                                },
                                onShowOcrChange = { detailShowOcr = it },
                                onOcrFilterSelected = { detailOcrFilter = it },
                            )
                        }
                    }

                    composable("scanner") {
                        ScannerScreen(
                            flashOn = scannerFlashOn,
                            isScanning = isScanning,
                            onCloseClick = {
                                isScanning = false
                                navController.popBackStack()
                            },
                            onToggleFlash = { scannerFlashOn = !scannerFlashOn },
                            onCaptureClick = { triggerMockScan("camera") },
                            onGalleryClick = { triggerMockScan("gallery") },
                            onAutoCropClick = {},
                        )
                    }

                    composable("draft_review") {
                        val draft = draftsState.drafts.firstOrNull { it.id == activeDraftId }
                            ?: draftsState.drafts.firstOrNull()
                        if (draft != null) {
                            fun updateDraft(transform: (DraftUi) -> DraftUi) {
                                draftsState = draftsState.copy(
                                    drafts = draftsState.drafts.map { item ->
                                        if (item.id == draft.id) transform(item) else item
                                    },
                                )
                            }
                            DraftReviewScreen(
                                state = DraftReviewUiState(
                                    draft = draft,
                                    showOcrOverlay = draftShowOcr,
                                    ocrFilter = draftOcrFilter,
                                    availableCurrencies = MockReceiptData.currencies,
                                ),
                                onBackClick = { navController.popBackStack() },
                                onToggleOcrOverlay = { draftShowOcr = !draftShowOcr },
                                onOcrFilterSelected = { draftOcrFilter = it },
                                onMerchantChange = { merchant ->
                                    updateDraft { it.copy(merchant = merchant) }
                                },
                                onDateChange = { dateIso ->
                                    updateDraft { it.copy(dateIso = dateIso) }
                                },
                                onCurrencySelected = { currency ->
                                    updateDraft { it.copy(currency = currency) }
                                },
                                onCategorySelected = { category ->
                                    updateDraft { it.copy(category = category) }
                                },
                                onItemNameChange = { itemId, newName ->
                                    updateDraft { d ->
                                        d.copy(
                                            items = d.items.map { item ->
                                                if (item.id == itemId) item.copy(name = newName) else item
                                            },
                                        )
                                    }
                                },
                                onItemPriceChange = { itemId, priceStr ->
                                    val parsed = priceStr.toDoubleOrNull() ?: 0.0
                                    updateDraft { d ->
                                        d.copy(
                                            items = d.items.map { item ->
                                                if (item.id == itemId) item.copy(price = parsed) else item
                                            },
                                        )
                                    }
                                },
                                onRemoveItem = { itemId ->
                                    updateDraft { d ->
                                        d.copy(items = d.items.filterNot { it.id == itemId })
                                    }
                                },
                                onAddItem = {
                                    updateDraft { d ->
                                        val newItem = ReceiptLineItemUi(
                                            id = "item-${System.currentTimeMillis()}",
                                            name = "New item",
                                            price = 0.0,
                                        )
                                        d.copy(items = d.items + newItem)
                                    }
                                },
                                onDiscard = {
                                    draftsState = draftsState.copy(
                                        drafts = draftsState.drafts.filterNot { it.id == draft.id },
                                    )
                                    navController.navigate(ReceiptScanTab.Drafts.route) {
                                        popUpTo(ReceiptScanTab.Home.route)
                                    }
                                },
                                onApproveSave = {
                                    val monthLabel = monthLabelFromIso(draft.dateIso, "Dec 2026")
                                    val savedReceipt = ReceiptUi(
                                        id = "r-${System.currentTimeMillis()}",
                                        merchant = draft.merchant.trim().ifEmpty { "Untitled Receipt" },
                                        category = draft.category,
                                        dateIso = draft.dateIso,
                                        monthLabel = if (monthLabel in MockReceiptData.months) {
                                            monthLabel
                                        } else {
                                            "Dec 2026"
                                        },
                                        currency = draft.currency,
                                        items = draft.items.ifEmpty {
                                            listOf(ReceiptLineItemUi("fallback", "Receipt Total", 0.0))
                                        },
                                    )
                                    transactionsState = transactionsState.copy(
                                        receipts = listOf(savedReceipt) + transactionsState.receipts,
                                        selectedCurrency = savedReceipt.currency,
                                        selectedMonth = savedReceipt.monthLabel,
                                        selectedCategory = null,
                                    )
                                    draftsState = draftsState.copy(
                                        drafts = draftsState.drafts.filterNot { it.id == draft.id },
                                    )
                                    navController.navigate(ReceiptScanTab.Home.route) {
                                        popUpTo(ReceiptScanTab.Home.route) { inclusive = true }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
