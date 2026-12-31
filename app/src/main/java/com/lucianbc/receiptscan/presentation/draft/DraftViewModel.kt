package com.lucianbc.receiptscan.presentation.draft

import android.graphics.Bitmap
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.toLiveData
import com.lucianbc.receiptscan.domain.drafts.Draft
import com.lucianbc.receiptscan.domain.drafts.DraftValidationException
import com.lucianbc.receiptscan.domain.drafts.DraftsUseCase
import com.lucianbc.receiptscan.domain.drafts.Product
import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.util.*
import io.reactivex.Completable
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.addTo
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class DraftViewModel @Inject constructor(
    private val draftsUseCase: DraftsUseCase
) : ViewModel() {

    sealed class ActionEvent {
        object Finished : ActionEvent()
        data class ValidationFailed(val missingFields: Set<DraftValidationException.Field>) : ActionEvent()
        data class Error(val throwable: Throwable) : ActionEvent()
    }

    val merchant = mld<String>()
    val date = mld<Date>()
    val total = mld<String>()
    val currency = mld<String>()
    val category = mld<Category>()
    val products = mld<List<Product>>()

    val receiptImage = mld<Bitmap>()

    private val _actionEvent = MutableLiveData<ActionEvent?>()
    val actionEvent: LiveData<ActionEvent?>
        get() = _actionEvent

    private lateinit var useCase: DraftsUseCase.Manage
    private var initializedDraftId: Long? = null
    private var imageSource: LiveData<Bitmap>? = null
    private val disposables = CompositeDisposable()

    fun init(draftId: Long) {
        if (initializedDraftId == draftId) return
        initializedDraftId = draftId
        imageSource?.let(receiptImage::removeSource)
        useCase = draftsUseCase.fetch(draftId).apply {
            extract { it.merchantName ?: "" }.also(merchant::sourceFirst)
            extract { it.date }.also(date::sourceFirst)
            extract { it.total?.show() ?: "" }.also(total::sourceFirst)
            extract { it.currency.show() }.also(currency::sourceFirst)
            extract { it.products }.also(products::sourceFirst)
            extract { it.category }.also(category::sourceFirst)
            image.toLiveData().also {
                imageSource = it
                receiptImage.source(it)
            }
        }
    }

    fun onActionEventHandled() {
        _actionEvent.value = null
    }

    val updateMerchant =
        throttled<String>(disposables, TIMEOUT, TIME_UNIT) {
            useCase.update(it) { v, dwp -> dwp.copy(merchantName = v) }
                .subscribe({}, { err -> loge("Error updating merchant", err) })
                .addTo(disposables)
        }

    val updateTotal =
        throttled<Float>(disposables, TIMEOUT, TIME_UNIT) {
            useCase.update(it) { v, dwp -> dwp.copy(total = v) }
                .subscribe({}, { err -> loge("Error updating total", err) })
                .addTo(disposables)
        }

    val updateDate =
        throttled<Date>(disposables, TIMEOUT, TIME_UNIT) {
            useCase.update(it) { v, dwp -> dwp.copy(date = v) }
                .subscribe({}, { err -> loge("Error updating date", err) })
                .addTo(disposables)
        }

    val updateProduct =
        throttled<Product>(disposables, TIMEOUT, TIME_UNIT) {
            useCase.updateProduct(it)
                .subscribe({}, { err -> loge("Error updating product", err) })
                .addTo(disposables)
        }

    val updateCurrency =
        throttled<Currency>(disposables, TIMEOUT, TIME_UNIT) { c ->
            useCase
                .update(c) { v, dwp -> dwp.copy(currency = v) }
                .doOnComplete { currency.postValue(c.show()) }
                .subscribe({}, { err -> loge("Error updating currency", err) })
                .addTo(disposables)
        }

    val updateCategory =
        throttled<Category>(disposables, TIMEOUT, TIME_UNIT) { c ->
            useCase
                .update(c) { v, dwp -> dwp.copy(category = v) }
                .doOnComplete { category.postValue(c) }
                .subscribe({}, { err -> loge("Error updating category", err) })
                .addTo(disposables)
        }

    fun discardDraft() {
        useCase
            .delete()
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { _actionEvent.value = ActionEvent.Finished },
                { err ->
                    loge("Error discarding draft", err)
                    _actionEvent.value = ActionEvent.Error(err)
                }
            )
            .addTo(disposables)
    }

    fun validateDraft() {
        flushPendingEdits()
            .andThen(useCase.moveToValid())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { _actionEvent.value = ActionEvent.Finished },
                { err ->
                    when (err) {
                        is DraftValidationException ->
                            _actionEvent.value = ActionEvent.ValidationFailed(err.missingFields)
                        else -> {
                            loge("Error validating draft", err)
                            _actionEvent.value = ActionEvent.Error(err)
                        }
                    }
                }
            )
            .addTo(disposables)
    }

    private fun flushPendingEdits(): Completable {
        val currentMerchant = merchant.value
        val currentTotal = total.value?.toFloatOrNull()
        val currentDate = date.value
        return useCase.update(Unit) { _, dwp ->
            dwp.copy(
                merchantName = currentMerchant ?: dwp.merchantName,
                total = currentTotal ?: dwp.total,
                date = currentDate ?: dwp.date
            )
        }
    }

    fun createProduct() {
        useCase
            .createProduct()
            .subscribe({ newProd ->
                products.value?.let {
                    products.postValue(it + newProd)
                }
            }, {
                loge("Product failed to be inserted", it)
            })
            .addTo(disposables)
    }

    fun deleteProduct(prod: Product) {
        useCase
            .deleteProduct(prod)
            .subscribe(
                {
                    products.value?.let {
                        products.postValue(it.filter { x -> x != prod })
                    }
                },
                { err -> loge("Error deleting product", err) }
            )
            .addTo(disposables)
    }

    private fun <T> DraftsUseCase.Manage.extract(
        extractor: (Draft) -> T
    ) = this.value.map(extractor).toLiveData()

    private fun <T> MediatorLiveData<T>.source(source: LiveData<T>) {
        this.addSource(source) { value = it }
    }

    override fun onCleared() {
        super.onCleared()
        disposables.clear()
    }

    companion object {
        private val TIME_UNIT = TimeUnit.MILLISECONDS
        private const val TIMEOUT = 500L
    }
}
