package com.lucianbc.receiptscan.domain.receipts

import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import io.reactivex.processors.PublishProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.*

class SourcesManagerFixTest {

    @Test
    fun `switchMap cancels prior streams, transactions uses replay(1), and clear disposes upstream`() {
        val repo = mock<ReceiptsRepository>()
        val ron = Currency.getInstance("RON")
        val usd = Currency.getInstance("USD")
        val jan = Date(1_700_000_000_000L)

        val currenciesProc = PublishProcessor.create<List<Currency>>()
        val ronMonthsProc = PublishProcessor.create<List<Date>>()
        val usdMonthsProc = PublishProcessor.create<List<Date>>()
        val ronSpendingsProc = PublishProcessor.create<List<SpendingGroup>>()
        val usdSpendingsProc = PublishProcessor.create<List<SpendingGroup>>()
        val ronTxProc = PublishProcessor.create<List<ReceiptListItem>>()
        val usdTxProc = PublishProcessor.create<List<ReceiptListItem>>()

        whenever(repo.getAvailableCurrencies()).thenReturn(currenciesProc)
        whenever(repo.getAvailableMonths(ron)).thenReturn(ronMonthsProc)
        whenever(repo.getAvailableMonths(usd)).thenReturn(usdMonthsProc)
        whenever(repo.getAllSpendings(ron, jan)).thenReturn(ronSpendingsProc)
        whenever(repo.getAllSpendings(usd, jan)).thenReturn(usdSpendingsProc)
        whenever(repo.getAllTransactions(ron, jan)).thenReturn(ronTxProc)
        whenever(repo.getAllTransactions(usd, jan)).thenReturn(usdTxProc)

        val manager = SourcesManager(repo)
        val monthsObs = manager.availableMonths.test()
        val txObs = manager.transactions.test()

        currenciesProc.onNext(listOf(ron, usd))
        assertTrue(ronMonthsProc.hasSubscribers())

        ronMonthsProc.onNext(listOf(jan))
        ronSpendingsProc.onNext(listOf(SpendingGroup(Group.Total, 100f, ron)))
        ronTxProc.onNext(listOf(ReceiptListItem(1, "A", 10f)))
        ronTxProc.onNext(listOf(ReceiptListItem(2, "B", 20f)))
        ronTxProc.onNext(listOf(ReceiptListItem(3, "C", 30f)))

        // Late subscriber should only get latest 1 emission (replay(1)), not all 3
        val lateTxObs = manager.transactions.test()
        lateTxObs.assertValueCount(1)
        assertEquals(3L, lateTxObs.values().first().first().id)

        // Switching currency cancels RON months & transactions streams
        manager.fetchForCurrency(usd)
        assertFalse(ronMonthsProc.hasSubscribers())
        assertTrue(usdMonthsProc.hasSubscribers())

        // clear() disposes all active upstream subscriptions
        monthsObs.dispose()
        txObs.dispose()
        lateTxObs.dispose()
        manager.clear()
        assertFalse(currenciesProc.hasSubscribers())
        assertFalse(usdMonthsProc.hasSubscribers())
    }
}
