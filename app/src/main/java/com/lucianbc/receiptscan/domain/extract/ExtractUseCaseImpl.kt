package com.lucianbc.receiptscan.domain.extract

import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import io.reactivex.BackpressureStrategy
import io.reactivex.Flowable
import io.reactivex.Single
import io.reactivex.rxkotlin.zipWith
import io.reactivex.schedulers.Schedulers
import io.reactivex.subjects.BehaviorSubject
import java.util.concurrent.TimeUnit

class ExtractUseCaseImpl @AssistedInject constructor(
    @Assisted fps: Float,
    private val repository: ExtractRepository,
    private val extractor: Extractor
) : ExtractUseCase {

    override val state: Flowable<State>

    override val preview: Flowable<OcrElements>

    override fun feedPreview(frame: Scannable) = _frameSource.onNext(frame)

    override fun extract(frame: Scannable): Single<DraftId> {
        return Single.defer {
            val canStart = synchronized(stateLock) {
                if (_state.value == State.Processing) {
                    false
                } else {
                    _state.onNext(State.Processing)
                    true
                }
            }
            if (!canStart) {
                Single.error(IllegalStateException("Use case is not in Idle mode"))
            } else {
                io.reactivex.Observable.defer {
                    frame.ocrElements().zipWith(frame.image())
                }
                    .singleOrError()
                    .observeOn(Schedulers.computation())
                    .map { (els, img) -> extractor(els) to img }
                    .flatMap { (draft, img) -> repository.persist(draft, img) }
                    .doOnSuccess {
                        synchronized(stateLock) {
                            _state.onNext(State.Idle)
                        }
                    }
                    .doOnError {
                        synchronized(stateLock) {
                            _state.onNext(State.Error(it))
                        }
                    }
            }
        }
            .subscribeOn(Schedulers.computation())
            .cache()
    }

    private fun stateProcessing(): Flowable<State> {
        return _state.toFlowable(BackpressureStrategy.LATEST)
    }

    private fun frameSourceProcessing(): Flowable<OcrElements> {
        return _frameSource
            .toFlowable(BackpressureStrategy.LATEST)
            .observeOn(Schedulers.computation(), false, 1)
            .flatMap {
                it
                    .ocrElements()
                    .toFlowable(BackpressureStrategy.LATEST)
                    .onErrorResumeNext(Flowable.empty())
            }
            .onBackpressureLatest()
            .throttleLast(frameRate, FRAME_UNIT)
    }

    private val stateLock = Any()

    private val _state = BehaviorSubject.createDefault<State>(State.Idle)

    private val _frameSource = BehaviorSubject.create<Scannable>()

    private val frameRate: Long = (1000 / fps).toLong()

    init {
        state = stateProcessing()
        preview = frameSourceProcessing()
    }

    @AssistedFactory
    interface Factory {
        fun create(fps: Float): ExtractUseCaseImpl
    }

    companion object {
        private val FRAME_UNIT = TimeUnit.MILLISECONDS
    }
}