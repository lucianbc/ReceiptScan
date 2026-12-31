package com.lucianbc.receiptscan.domain.drafts

import com.lucianbc.receiptscan.domain.collect.CollectingOption
import com.lucianbc.receiptscan.domain.collect.ReceiptCollector
import com.lucianbc.receiptscan.domain.extract.DraftId
import com.lucianbc.receiptscan.util.takeSingle
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import io.reactivex.BackpressureStrategy
import io.reactivex.Completable
import io.reactivex.Flowable
import io.reactivex.schedulers.Schedulers
import io.reactivex.subjects.BehaviorSubject

class ManageUseCase @AssistedInject constructor(
    @Assisted private val draftId: DraftId,
    @Assisted private val source: Flowable<Draft>,
    private val repository: DraftsRepository,
    private val collectingOption: CollectingOption,
    private val collector: ReceiptCollector
) : DraftsUseCase.Manage {

    override val image by lazy {
        repository.getImage(draftId).subscribeOn(Schedulers.computation())
    }

    private val updateLock = Any()

    private val _value = BehaviorSubject.create<Draft>()

    override val value: Flowable<Draft> = _value
        .mergeWith(source.toObservable())
        .toFlowable(BackpressureStrategy.LATEST)
        .distinctUntilChanged()
        .replay(1)
        .refCount()

    override fun <T : Any> update(newVal: T, mapper: (T, Draft) -> Draft): Completable {
        return Completable.defer {
            val currentSingle = synchronized(updateLock) {
                val cached = _value.value
                if (cached != null) io.reactivex.Single.just(cached) else value.takeSingle()
            }
            currentSingle.flatMapCompletable { current ->
                val updated = synchronized(updateLock) {
                    val latest = _value.value ?: current
                    val next = mapper(newVal, latest)
                    if (next == latest) {
                        null
                    } else {
                        _value.onNext(next)
                        next
                    }
                }
                if (updated == null) {
                    Completable.complete()
                } else {
                    repository.update(updated)
                }
            }
        }.subscribeOn(Schedulers.io())
    }

    override fun delete() =
        repository.delete(draftId)
            .subscribeOn(Schedulers.io())

    override fun moveToValid(): Completable =
        Completable.defer {
            val currentSingle = synchronized(updateLock) {
                val cached = _value.value
                if (cached != null) io.reactivex.Single.just(cached) else value.takeSingle()
            }
            currentSingle.flatMapCompletable { draft ->
                try {
                    DraftValidator.validate(draft)
                } catch (e: DraftValidationException) {
                    return@flatMapCompletable Completable.error(e)
                }
                repository.update(draft)
                    .andThen(repository.moveDraftToValid(draftId))
                    .andThen(sendReceiptComputation)
            }
        }.subscribeOn(Schedulers.io())

    override fun createProduct() =
        repository.addEmptyProductTo(draftId).subscribeOn(Schedulers.io())

    override fun updateProduct(product: Product) =
        repository.updateProductIn(product, draftId).subscribeOn(Schedulers.io())

    override fun deleteProduct(product: Product) =
        repository.deleteProduct(product)
            .subscribeOn(Schedulers.io())

    private val sendReceiptComputation = Completable.defer {
        when {
            collectingOption.enabled -> Completable.fromCallable { collector.send(draftId) }
            else -> Completable.complete()
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(draftId: DraftId, source: Flowable<Draft>): ManageUseCase
    }
}
