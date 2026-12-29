package com.lucianbc.receiptscan.presentation

import com.otaliastudios.cameraview.PictureResult

sealed class Event {
    data class PictureTaken(val pictureResult: PictureResult) : Event()
    object CurrencyTapped : Event()
    object CategoryTapped : Event()
    object ExportForm : Event()
}