package com.lucianbc.receiptscan.presentation

import com.lucianbc.receiptscan.domain.extract.DraftId
import com.otaliastudios.cameraview.PictureResult

sealed class Event {
    data class PictureTaken(val pictureResult: PictureResult) : Event()
    data class ImageScanned(val draftId: DraftId) : Event()
    object CurrencyTapped : Event()
    object CategoryTapped : Event()
    object ExportForm : Event()
}