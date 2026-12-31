package com.lucianbc.receiptscan.presentation.scanner

import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import com.lucianbc.receiptscan.domain.extract.OcrElement
import com.lucianbc.receiptscan.presentation.service.paint
import kotlin.math.max
import kotlin.math.roundToInt

internal data class MappedBox(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

internal object OcrOverlayTransform {
    fun orientedDimensions(rawWidth: Int, rawHeight: Int, rotationDegrees: Int): Pair<Int, Int> {
        val normalized = ((rotationDegrees % 180) + 180) % 180
        return if (normalized == 90) rawHeight to rawWidth else rawWidth to rawHeight
    }

    fun mapCenterCrop(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        imageWidth: Int,
        imageHeight: Int,
        viewWidth: Int,
        viewHeight: Int
    ): MappedBox {
        if (imageWidth <= 0 || imageHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) {
            return MappedBox(left, top, right, bottom)
        }
        val scale = max(viewWidth.toFloat() / imageWidth, viewHeight.toFloat() / imageHeight)
        val scaledWidth = imageWidth * scale
        val scaledHeight = imageHeight * scale
        val offsetX = (viewWidth - scaledWidth) / 2f
        val offsetY = (viewHeight - scaledHeight) / 2f
        return MappedBox(
            left = (left * scale + offsetX).roundToInt(),
            top = (top * scale + offsetY).roundToInt(),
            right = (right * scale + offsetX).roundToInt(),
            bottom = (bottom * scale + offsetY).roundToInt()
        )
    }
}

class OcrOverlay(
    context: Context,
    attrs: AttributeSet
) : View(context, attrs) {
    private val graphics = mutableSetOf<OcrElement>()
    private val lock = Any()
    private var sourceWidth: Int = 0
    private var sourceHeight: Int = 0

    fun setImageSourceInfo(rawWidth: Int, rawHeight: Int, rotationDegrees: Int) {
        val (w, h) = OcrOverlayTransform.orientedDimensions(rawWidth, rawHeight, rotationDegrees)
        synchronized(lock) {
            if (sourceWidth != w || sourceHeight != h) {
                sourceWidth = w
                sourceHeight = h
                postInvalidate()
            }
        }
    }

    fun submitOcrElements(elements: Sequence<OcrElement>) {
        synchronized(lock) {
            graphics.clear()
            graphics.addAll(elements)
            postInvalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        synchronized(lock) {
            paint(canvas, graphics.asSequence().map { it.toViewRect() })
        }
    }

    private fun OcrElement.toViewRect(): Rect {
        val mapped = OcrOverlayTransform.mapCenterCrop(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            imageWidth = sourceWidth,
            imageHeight = sourceHeight,
            viewWidth = width,
            viewHeight = height
        )
        return Rect(mapped.left, mapped.top, mapped.right, mapped.bottom)
    }
}