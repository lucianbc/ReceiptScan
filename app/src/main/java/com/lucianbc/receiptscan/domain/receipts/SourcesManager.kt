package com.lucianbc.receiptscan.domain.receipts

import io.reactivex.Flowable
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.processors.BehaviorProcessor
import io.reactivex.rxkotlin.combineLatest
import java.util.*
import javax.inject.Inject

class SourcesManager @Inject constructor(
    repository: ReceiptsRepository
) : ISourcesManager {
    private val disposables = CompositeDisposable()

    private val currencySource = BehaviorProcessor.create<Currency>()

    private val monthSource = BehaviorProcessor.create<Date>()

    private val spendingGroupSource = BehaviorProcessor.create<SpendingGroup>()

    override val availableCurrencies = repository
        .getAvailableCurrencies()
        .replay(1)
        .autoConnect(1, disposables::add)

    val currentCurrency = currencySource
        .mergeWith(availableCurrencies.firstOrEmpty())

    override val availableMonths = currentCurrency
        .switchMap {
            repository
                .getAvailableMonths(it)
        }
        .map { it.sortedDescending() }
        .replay(1)
        .autoConnect(1, disposables::add)

    private val queryMonth = monthSource
        .mergeWith(availableMonths.firstOrEmpty())
        .replay(1)
        .autoConnect(1, disposables::add)

    override val categories = currentCurrency
        .combineLatest(queryMonth)
        .switchMap {
            repository.getAllSpendings(it.first, it.second)
        }
        .replay(1)
        .autoConnect(1, disposables::add)

    override val currentSpending = spendingGroupSource
        .mergeWith(categories.firstOrEmpty())

    override val transactions = currentCurrency
        .combineLatest(queryMonth, currentSpending)
        .switchMap {
            when (val type = it.third.group) {
                is Group.Categorized -> repository.getTransactions(it.first, it.second, type.value)
                Group.Total -> repository.getAllTransactions(it.first, it.second)
            }
        }
        .replay(1)
        .autoConnect(1, disposables::add)

    override fun fetchForCurrency(currency: Currency) =
        currencySource.onNext(currency)

    override fun fetchForMonth(month: Date) =
        monthSource.onNext(month)

    override fun fetchForCategory(spendingGroup: SpendingGroup) =
        spendingGroupSource.onNext(spendingGroup)

    override fun clear() {
        disposables.clear()
    }

    private fun <T> Flowable<List<T>>.firstOrEmpty(): Flowable<T> {
        return this.flatMap {
            when {
                it.isEmpty() -> Flowable.empty()
                it[0] == null -> Flowable.empty()
                else -> Flowable.just(it[0])
            }
        }
    }
}