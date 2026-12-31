package com.lucianbc.receiptscan.infrastructure.workers

import com.google.firebase.storage.StorageException
import com.lucianbc.receiptscan.domain.collect.OcrElement
import com.lucianbc.receiptscan.domain.collect.Product
import com.lucianbc.receiptscan.domain.collect.Receipt
import com.lucianbc.receiptscan.domain.model.Category
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException
import java.io.IOException
import java.util.*
import java.util.concurrent.ExecutionException

class ReceiptSenderWorkerTest {

    @Test
    fun `serializes ISO-4217 currency and classifies retries accurately`() {
        val receipt = Receipt(
            merchantName = "Cafe",
            date = Date(1000),
            total = 12.5f,
            currency = Currency.getInstance("RON"),
            category = Category.Coffee,
            imagePath = "scan_123.JPEG",
            product = listOf(Product("Latte", 12.5f)),
            ocrElements = listOf(OcrElement("Cafe", 0, 10, 0, 20))
        )
        val payload = ReceiptSenderWorker.buildFirestorePayload(receipt, "app-1")
        assertEquals("app-1", payload["appId"])
        @Suppress("UNCHECKED_CAST")
        val receiptMap = payload["receipt"] as Map<String, Any>
        assertEquals("RON", receiptMap["currency"])
        assertEquals("Coffee", receiptMap["category"])
        assertEquals("app-1_scan_123.JPEG", ReceiptSenderWorker.documentId("app-1", receipt))

        assertTrue(ReceiptSenderWorker.shouldRetry(ExecutionException(IOException("net")), 0))
        assertFalse(
            ReceiptSenderWorker.shouldRetry(
                ExecutionException(IOException("net")),
                ReceiptSenderWorker.MAX_RETRY_ATTEMPTS
            )
        )
        assertFalse(ReceiptSenderWorker.shouldRetry(FileNotFoundException("missing"), 0))
        assertFalse(ReceiptSenderWorker.shouldRetry(NullPointerException("null"), 0))

        assertTrue(ReceiptSenderWorker.isRetryableFirestoreCode("UNAVAILABLE"))
        assertTrue(ReceiptSenderWorker.isRetryableFirestoreCode("DEADLINE_EXCEEDED"))
        assertFalse(ReceiptSenderWorker.isRetryableFirestoreCode("PERMISSION_DENIED"))

        val recoverableStorage = mock<StorageException>()
        whenever(recoverableStorage.isRecoverableException).thenReturn(true)
        assertTrue(ReceiptSenderWorker.shouldRetry(recoverableStorage, 0))

        val fatalStorage = mock<StorageException>()
        whenever(fatalStorage.isRecoverableException).thenReturn(false)
        assertFalse(ReceiptSenderWorker.shouldRetry(fatalStorage, 0))
    }
}
