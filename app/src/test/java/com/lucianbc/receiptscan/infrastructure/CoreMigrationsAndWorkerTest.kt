package com.lucianbc.receiptscan.infrastructure

import androidx.room.RoomDatabase
import com.google.firebase.firestore.FirebaseFirestoreException
import com.lucianbc.receiptscan.domain.collect.OcrElement
import com.lucianbc.receiptscan.domain.collect.Product
import com.lucianbc.receiptscan.domain.collect.Receipt
import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.infrastructure.dao.AppDatabase
import com.lucianbc.receiptscan.infrastructure.workers.ReceiptSenderWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException
import java.io.IOException
import java.util.*
import java.util.concurrent.ExecutionException

class CoreMigrationsAndWorkerTest {

    @Test
    fun `ReceiptSenderWorker serializes ISO-4217 currency and classifies retries accurately`() {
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
        assertTrue(
            ReceiptSenderWorker.shouldRetry(
                FirebaseFirestoreException("unavail", FirebaseFirestoreException.Code.UNAVAILABLE),
                0
            )
        )
        assertFalse(
            ReceiptSenderWorker.shouldRetry(
                FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED),
                0
            )
        )
    }

    @Test
    fun `AppDatabase migrations form contiguous path from versions 1 through 5 to 6`() {
        val container = RoomDatabase.MigrationContainer().apply {
            addMigrations(*AppDatabase.ALL_MIGRATIONS)
        }
        for (startVersion in 1..5) {
            val path = container.findMigrationPath(startVersion, 6)
            assertNotNull("Expected migration path from $startVersion to 6", path)
            assertEquals(6 - startVersion, path!!.size)
        }
    }
}
