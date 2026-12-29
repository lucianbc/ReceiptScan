package com.lucianbc.receiptscan.presentation.home.receipts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.toLiveData
import com.lucianbc.receiptscan.domain.receipts.ReceiptsUseCase
import com.lucianbc.receiptscan.domain.receipts.SpendingGroup
import java.util.*
import javax.inject.Inject

class ReceiptsViewModel @Inject constructor(
    private val receiptsUseCase: ReceiptsUseCase
) : ViewModel() {
    val receipts = receiptsUseCase.transactions.toLiveData()

    val availableCurrencies = receiptsUseCase.availableCurrencies.toLiveData()

    val availableMonths = receiptsUseCase.availableMonths.toLiveData()

    val categories = receiptsUseCase.categories.toLiveData()

    val selectedCategory = receiptsUseCase.currentSpending.toLiveData()

    fun fetchForCurrency(newCurrency: Currency) {
        receiptsUseCase.fetchForCurrency(newCurrency)
    }

    fun fetchForMonth(newMonth: Date) {
        receiptsUseCase.fetchForMonth(newMonth)
    }

    fun fetchForSpendingGroup(spendingGroup: SpendingGroup) {
        receiptsUseCase.fetchForCategory(spendingGroup)
    }

    override fun onCleared() {
        super.onCleared()
        receiptsUseCase.clear()
    }
}