package com.lucianbc.receiptscan.infrastructure.repository

import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.domain.receipts.*
import com.lucianbc.receiptscan.infrastructure.dao.AppDao
import com.lucianbc.receiptscan.infrastructure.dao.Converters
import com.lucianbc.receiptscan.infrastructure.entities.ProductEntity
import com.lucianbc.receiptscan.infrastructure.entities.ReceiptEntity
import io.reactivex.Flowable
import io.reactivex.functions.BiFunction
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class ReceiptsRepositoryImpl @Inject constructor(
    private val appDao: AppDao
) : ReceiptsRepository {
    override fun getAvailableCurrencies() =
        appDao.selectCurrencies()

    override fun getAvailableMonths(currency: Currency): Flowable<List<Date>> {
        return appDao.selectMonths(currency).map { dates ->
            val sft = SimpleDateFormat("MM-yyyy", Locale.US)
            dates.mapNotNull { date -> sft.parse(sft.format(date)) }.toSet().toList()
        }
    }

    override fun getAllSpendings(currency: Currency, month: Date): Flowable<List<SpendingGroup>> {
        val categorized = appDao.selectSpendingsByCategory(currency, month)
        val total = appDao.selectAllSpendingTotal(currency, Converters.toTimestamp(month)!!).map { it.sum() }
        return Flowable.combineLatest(
            categorized,
            total,
            BiFunction<List<SpendingsCategory>, Float, List<SpendingGroup>> { cats, sum ->
                val totalsc = SpendingGroup(Group.Total, sum, currency)
                val categorizedsc = cats.map { sc ->
                    SpendingGroup(Group.Categorized(sc.category), sc.total, sc.currency)
                }
                listOf(totalsc) + categorizedsc
            }
        ).distinctUntilChanged()
    }

    override fun getTransactions(
        currency: Currency,
        month: Date,
        category: Category
    ): Flowable<List<ReceiptListItem>> {
        return appDao.getTransactionsForCategory(currency, month, category)
    }

    override fun getAllTransactions(
        currency: Currency,
        month: Date
    ): Flowable<List<ReceiptListItem>> {
        return appDao.getAllTransactions(currency, month)
    }

    override fun listReceipts() =
        appDao.getReceiptItems()

    override fun getReceipt(receiptId: ReceiptId): Flowable<Receipt> {
        return appDao.run {
            Flowable.combineLatest(
                selectReceipt(receiptId),
                selectProducts(receiptId),
                BiFunction(::create)
            ).distinctUntilChanged()
        }
    }
}

data class SpendingsCategory(
    val category: Category,
    val total: Float,
    val currency: Currency
)

private fun create(
    receiptEntity: ReceiptEntity,
    products: List<ProductEntity>
): Receipt {
    return receiptEntity.run {
        Receipt(
            id!!,
            merchantName ?: "",
            date ?: creationTimestamp,
            total ?: 0f,
            currency ?: Currency.getInstance("RON"),
            category,
            imagePath,
            products.map { Product(it.name, it.price) }
        )
    }
}