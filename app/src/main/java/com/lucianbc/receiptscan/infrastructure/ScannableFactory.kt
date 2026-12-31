package com.lucianbc.receiptscan.infrastructure

import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.firebase.ml.vision.common.FirebaseVisionImage
import com.google.firebase.ml.vision.common.FirebaseVisionImageMetadata
import com.google.firebase.ml.vision.text.FirebaseVisionText
import com.google.firebase.ml.vision.text.FirebaseVisionTextRecognizer
import com.lucianbc.receiptscan.domain.extract.OcrElement
import com.lucianbc.receiptscan.domain.extract.OcrElements
import com.lucianbc.receiptscan.domain.extract.Scannable
import com.otaliastudios.cameraview.PictureResult
import com.otaliastudios.cameraview.RxPictureResult
import com.otaliastudios.cameraview.frame.Frame
import io.reactivex.Observable
import io.reactivex.schedulers.Schedulers
import javax.inject.Inject

class ScannableFactory @Inject constructor(
    private val recognizer: FirebaseVisionTextRecognizer
) {
    fun create(frame: Frame): Scannable {
        return object : Scannable {
            val firebaseImage = frame.firebaseImage()
            override fun ocrElements() =
                firebaseImage.ocrElements()

            override fun image() =
                Observable.just(firebaseImage.bitmap)
        }
    }

    fun create(image: Bitmap): Scannable {
        return object : Scannable {
            val fib = image.firebaseImage()
            override fun ocrElements() = fib.ocrElements()

            override fun image() =
                Observable.just(fib.bitmap)
        }
    }

    fun create(pictureResult: PictureResult): Scannable {
        val firebaseImage = RxPictureResult(pictureResult)
            .toBitmap()
            .subscribeOn(Schedulers.computation())
            .map { it.firebaseImage() }
            .cache()
        return object : Scannable {
            override fun ocrElements() = firebaseImage
                .flatMap { it.ocrElements() }

            override fun image() = firebaseImage
                .map { it.bitmap }
        }
    }

    fun create(imageSource: Observable<Bitmap>): Scannable {
        val cachedSource = imageSource.cache()
        return object : Scannable {
            override fun ocrElements() = cachedSource.flatMap {
                it.firebaseImage().ocrElements()
            }

            override fun image(): Observable<Bitmap> =
                cachedSource
        }
    }

    private fun FirebaseVisionImage.ocrElements(): Observable<OcrElements> =
        Observable.fromCallable {
            try {
                val result = Tasks.await(recognizer.processImage(this))
                result
                    .textBlocks
                    .flatMap { it.lines }
                    .asSequence()
                    .mapNotNull { it.toOcrElement() }
            } catch (e: InterruptedException) {
                emptySequence<OcrElement>()
            }
        }

    private fun Bitmap.firebaseImage() = FirebaseVisionImage.fromBitmap(this)

    private fun Int.rotation(): Int {
        return when (this) {
            0 -> FirebaseVisionImageMetadata.ROTATION_0
            90 -> FirebaseVisionImageMetadata.ROTATION_90
            180 -> FirebaseVisionImageMetadata.ROTATION_180
            270 -> FirebaseVisionImageMetadata.ROTATION_270
            else -> FirebaseVisionImageMetadata.ROTATION_0
        }
    }

    private fun Frame.firebaseImage(): FirebaseVisionImage {
        val metadata = FirebaseVisionImageMetadata.Builder()
            .setFormat(this.format)
            .setRotation(this.rotationToUser.rotation())
            .setHeight(this.size.height)
            .setWidth(this.size.width)
            .build()
        return FirebaseVisionImage.fromByteArray(this.getData<ByteArray>(), metadata)
    }
}

private fun FirebaseVisionText.Line.toOcrElement(): OcrElement? {
    return this.boundingBox ?.let {
        OcrElement(
            this.text,
            top = it.top,
            bottom = it.bottom,
            left = it.left,
            right = it.right
        )
    }
}

