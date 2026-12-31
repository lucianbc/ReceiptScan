package com.lucianbc.receiptscan.infrastructure.dao

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.lucianbc.receiptscan.BuildConfig
import com.lucianbc.receiptscan.domain.model.ImagePath
import com.lucianbc.receiptscan.domain.model.file
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

class ImagesDao internal constructor(
    private val context: Context,
    private val decodeStream: (InputStream) -> Bitmap?
) {
    @Inject constructor(context: Context) : this(context, BitmapFactory::decodeStream)

    fun saveImage(image: Bitmap): String {
        val filename = ImagePath.random().value
        val compressed = context.openFileOutput(filename, Context.MODE_PRIVATE).use {
            image.compress(ImagePath.FORMAT, QUALITY, it)
        }
        if (!compressed) {
            context.deleteFile(filename)
            throw IOException("Failed to compress image to $filename")
        }
        return filename
    }

    fun saveWithPath(image: Bitmap): ImagePath {
        return saveImage(image).let(::ImagePath)
    }

    fun readImage(path: String): Bitmap {
        val directory = context.filesDir
        val file = File(directory, path)
        return FileInputStream(file).use { inputStream ->
            decodeStream(inputStream) ?: throw IOException("Failed to decode image at $path")
        }
    }

    fun accessFile(path: ImagePath): Uri {
        val directory = context.filesDir
        val file = path.file(directory)
        if (!file.exists()) {
            throw FileNotFoundException("File at path $path does not exists in the internal storage")
        }
        return FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
    }

    fun deleteImage(path: String) {
        context.deleteFile(path)
    }

    companion object {
        const val QUALITY = 100
    }
}