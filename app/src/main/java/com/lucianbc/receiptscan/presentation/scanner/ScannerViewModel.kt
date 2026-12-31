package com.lucianbc.receiptscan.presentation.scanner

import android.graphics.Bitmap
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.lucianbc.receiptscan.domain.extract.ExtractUseCase
import com.lucianbc.receiptscan.domain.extract.Scannable
import com.lucianbc.receiptscan.infrastructure.ScannableFactory
import com.lucianbc.receiptscan.util.loge
import com.lucianbc.receiptscan.util.map
import com.otaliastudios.cameraview.PictureResult
import io.reactivex.Observable
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.addTo
import javax.inject.Inject

class ScannerViewModel @Inject constructor(
    private val extractUseCase: ExtractUseCase,
    private val factory: ScannableFactory
) : ViewModel() {
    sealed class State {
        object NoPermission : State()
        object Allowed : State()
        object Error : State()
        object Processing : State()
    }

    private val disposables = CompositeDisposable()

    private val _state = MutableLiveData<State>()
    val state: LiveData<State>
        get() = _state

    private val _scannedDraftId = MutableLiveData<Long?>()
    val scannedDraftId: LiveData<Long?>
        get() = _scannedDraftId

    val isImportAllowed: LiveData<Boolean>
        get() = _state.map { it != State.Processing }

    fun noPermission() {
        _state.value = State.NoPermission
    }

    fun allowed() {
        _state.value = State.Allowed
    }

    fun onDraftNavigationHandled() {
        _scannedDraftId.value = null
    }

    private fun processing() {
        _state.value = State.Processing
    }

    fun process(pictureResult: PictureResult) {
        processing()
        factory.create(pictureResult).scan()
    }

    fun process(image: Observable<Bitmap>) {
        processing()
        factory.create(image).scan()
    }

    private fun Scannable.scan() {
        extractUseCase
            .extract(this)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { draftId -> _scannedDraftId.value = draftId },
                { err ->
                    loge("Error when processing camera picture", err)
                    _state.value = State.Error
                }
            )
            .addTo(disposables)
    }

    override fun onCleared() {
        super.onCleared()
        disposables.dispose()
    }
}