package com.lucianbc.receiptscan.presentation.receipt

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.toLiveData
import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.domain.receipts.Product
import com.lucianbc.receiptscan.domain.receipts.Receipt
import com.lucianbc.receiptscan.domain.receipts.ReceiptsUseCase
import com.lucianbc.receiptscan.infrastructure.dao.ImagesDao
import com.lucianbc.receiptscan.util.loge
import com.lucianbc.receiptscan.util.mld
import com.lucianbc.receiptscan.util.show
import com.lucianbc.receiptscan.util.sourceFirst
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.addTo
import io.reactivex.schedulers.Schedulers
import java.util.*
import javax.inject.Inject

class ReceiptViewModel @Inject constructor(
    private val manageReceiptUseCase: ReceiptsUseCase,
    private val imagesDao: ImagesDao
) : ViewModel() {
    private lateinit var useCase: ReceiptsUseCase.Manage
    private var initializedReceiptId: Long? = null

    private val disposables = CompositeDisposable()

    val merchant = mld<String>()
    val date = mld<Date>()
    val total = mld<String>()
    val currency = mld<String>()
    val category = mld<Category>()
    val products = mld<List<Product>>()

    fun init(receiptId: Long) {
        if (initializedReceiptId == receiptId) return
        initializedReceiptId = receiptId
        useCase = manageReceiptUseCase.fetch(receiptId).apply {
            extract { it.merchantName }.also(merchant::sourceFirst)
            extract { it.date }.also(date::sourceFirst)
            extract { it.total.show() }.also(total::sourceFirst)
            extract { it.currency.show() }.also(currency::sourceFirst)
            extract { it.category }.also(category::sourceFirst)
            extract { it.productEntities }.also(products::sourceFirst)
        }
    }

    fun exportText(
        exporter: (String) -> Unit,
        onError: (Throwable) -> Unit = { loge("Error exporting receipt text", it) }
    ) {
        useCase
            .exportReceipt()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(exporter, onError)
            .addTo(disposables)
    }

    fun exportImage(exporter: (Uri) -> Unit, onError: (Throwable) -> Unit) {
        useCase
            .exportPath()
            .subscribeOn(Schedulers.io())
            .map(imagesDao::accessFile)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(exporter, onError)
            .addTo(disposables)
    }

    fun exportBoth(exporter: (String, Uri) -> Unit, onError: (Throwable) -> Unit) {
        useCase
            .exportBoth()
            .subscribeOn(Schedulers.io())
            .map { it.first to imagesDao.accessFile(it.second) }
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe({ exporter(it.first, it.second) }, onError)
            .addTo(disposables)
    }

    override fun onCleared() {
        disposables.clear()
    }

    private fun <T> ReceiptsUseCase.Manage.extract(
        extractor: (Receipt) -> T
    ) = this.receipt.map(extractor).toLiveData()
}