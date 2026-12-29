package com.lucianbc.receiptscan.infrastructure.repository

import android.content.Context
import android.graphics.Bitmap
import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.infrastructure.dao.AppDao
import com.lucianbc.receiptscan.infrastructure.dao.ImagesDao
import com.lucianbc.receiptscan.infrastructure.entities.OcrElementEntity
import com.lucianbc.receiptscan.infrastructure.entities.ProductEntity
import com.lucianbc.receiptscan.infrastructure.entities.ReceiptEntity
import com.nhaarman.mockitokotlin2.*
import io.reactivex.Completable
import io.reactivex.Flowable
import io.reactivex.Single
import io.reactivex.processors.PublishProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.*

class RepositoriesFixTest {

    @Test
    fun `DraftsRepositoryImpl getDraft emits live updates when only receipt or products change`() {
        val dao = mock<AppDao>()
        val imagesDao = mock<ImagesDao>()
        val receiptProc = PublishProcessor.create<ReceiptEntity>()
        val productsProc = PublishProcessor.create<List<ProductEntity>>()
        val ocrProc = PublishProcessor.create<List<OcrElementEntity>>()

        whenever(dao.selectDraft(1L)).thenReturn(receiptProc)
        whenever(dao.selectProducts(1L)).thenReturn(productsProc)
        whenever(dao.selectOcrElements(1L)).thenReturn(ocrProc)

        val repo = DraftsRepositoryImpl(dao, imagesDao)
        val observer = repo.getDraft(1L).test()

        val r1 = ReceiptEntity("img.jpg", "Shop A", Date(1000), 10f, Currency.getInstance("RON"), Category.Grocery, Date(1000), true, 1L)
        receiptProc.onNext(r1)
        productsProc.onNext(emptyList())
        ocrProc.onNext(emptyList())

        observer.assertValueCount(1)
        assertEquals("Shop A", observer.values()[0].merchantName)

        // Update only receipt (ocrElement never emits again)
        receiptProc.onNext(r1.copy(merchantName = "Shop B"))
        observer.assertValueCount(2)
        assertEquals("Shop B", observer.values()[1].merchantName)

        // Update only products
        productsProc.onNext(listOf(ProductEntity("Milk", 5f, 10L, 1L)))
        observer.assertValueCount(3)
        assertEquals(1, observer.values()[2].products.size)
    }

    @Test
    fun `DraftsRepositoryImpl delete removes associated image file`() {
        val dao = mock<AppDao>()
        val imagesDao = mock<ImagesDao>()
        whenever(dao.getImagePath(5L)).thenReturn(Flowable.just("scan_abc.JPEG"))
        whenever(dao.delete(5L)).thenReturn(Completable.complete())

        val repo = DraftsRepositoryImpl(dao, imagesDao)
        repo.delete(5L).test().assertComplete()

        verify(dao).delete(5L)
        verify(imagesDao).deleteImage("scan_abc.JPEG")
    }

    @Test
    fun `ReceiptsRepositoryImpl getReceipt handles live updates and null legacy fields safely`() {
        val dao = mock<AppDao>()
        val receiptProc = PublishProcessor.create<ReceiptEntity>()
        val productsProc = PublishProcessor.create<List<ProductEntity>>()
        whenever(dao.selectReceipt(2L)).thenReturn(receiptProc)
        whenever(dao.selectProducts(2L)).thenReturn(productsProc)

        val repo = ReceiptsRepositoryImpl(dao)
        val observer = repo.getReceipt(2L).test()

        val legacyNullRow = ReceiptEntity("img.jpg", null, null, null, null, Category.Coffee, Date(5000), false, 2L)
        receiptProc.onNext(legacyNullRow)
        productsProc.onNext(emptyList())

        observer.assertValueCount(1)
        assertEquals("", observer.values()[0].merchantName)
        assertEquals(0f, observer.values()[0].total)

        productsProc.onNext(listOf(ProductEntity("Espresso", 8f, 1L, 2L)))
        observer.assertValueCount(2)
        assertEquals(1, observer.values()[1].productEntities.size)
    }

    @Test
    fun `ExportRepositoryImpl normalizes date range to startOfDay and startOfNextDay`() {
        val dao = mock<AppDao>()
        whenever(dao.getTextReceiptsBetween(any(), any())).thenReturn(Single.just(emptyList()))
        val utc = TimeZone.getTimeZone("UTC")
        val repo = ExportRepositoryImpl(dao, utc)

        val midDay = Calendar.getInstance(utc).apply {
            set(2025, Calendar.MARCH, 10, 15, 30, 45)
            set(Calendar.MILLISECOND, 0)
        }.time

        repo.getTextReceiptsBeteewn(midDay, midDay).test().assertComplete()

        val startCaptor = argumentCaptor<Long>()
        val endCaptor = argumentCaptor<Long>()
        verify(dao).getTextReceiptsBetween(startCaptor.capture(), endCaptor.capture())
        assertEquals(86400L, endCaptor.firstValue - startCaptor.firstValue)
    }

    @Test
    fun `ImagesDao readImage closes stream and throws IOException on null decode`() {
        val tempDir = createTempDir(prefix = "images_dao_test")
        try {
            val file = File(tempDir, "test.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val context = mock<Context>()
            whenever(context.filesDir).thenReturn(tempDir)

            var streamWasRead = false
            val dao = ImagesDao(context) { input ->
                streamWasRead = input.read() == 1
                null
            }

            try {
                dao.readImage(file.name)
                fail("Expected IOException on null bitmap decode")
            } catch (e: IOException) {
                assertTrue(streamWasRead)
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
