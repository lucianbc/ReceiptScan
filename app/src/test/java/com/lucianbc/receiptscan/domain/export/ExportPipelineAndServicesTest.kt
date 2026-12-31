package com.lucianbc.receiptscan.domain.export

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.infrastructure.dao.ImagesDao
import com.lucianbc.receiptscan.infrastructure.dao.PreferencesDao
import com.lucianbc.receiptscan.infrastructure.entities.ProductEntity
import com.lucianbc.receiptscan.infrastructure.services.ExportService
import com.lucianbc.receiptscan.infrastructure.services.NotificationService
import com.lucianbc.receiptscan.presentation.home.exports.UploadUseCase
import io.reactivex.Single
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.util.*

class ExportPipelineAndServicesTest {

    @Test
    fun `ExportUrlValidator allows only valid https URLs`() {
        assertTrue(ExportUrlValidator.isValidDownloadUrl("https://storage.googleapis.com/bucket/file.zip?sig=abc"))
        assertFalse(ExportUrlValidator.isValidDownloadUrl("http://storage.googleapis.com/file.zip"))
        assertFalse(ExportUrlValidator.isValidDownloadUrl("file:///etc/passwd"))
        assertFalse(ExportUrlValidator.isValidDownloadUrl("javascript:alert(1)"))
        assertFalse(ExportUrlValidator.isValidDownloadUrl("intent://scan/#Intent;end"))
        assertFalse(ExportUrlValidator.isValidDownloadUrl(""))
        assertFalse(ExportUrlValidator.isValidDownloadUrl(null))
    }

    @Test
    fun `NotificationService parser validates URL and avoids notification ID collision`() {
        val valid = NotificationService.parseNotificationData(
            mapOf("requestId" to "abc", "url" to "https://storage.googleapis.com/a.zip")
        ).test()
        valid.assertComplete()
        assertEquals("abc", valid.values().first().exportId)

        NotificationService.parseNotificationData(
            mapOf("requestId" to "abc", "url" to "javascript:evil")
        ).test().assertError(IllegalArgumentException::class.java)

        assertNotEquals(
            ExportService.FOREGROUND_NOTIFICATION_ID,
            NotificationService.notificationIdFor("export-1")
        )
        assertNotEquals(
            ExportService.FOREGROUND_NOTIFICATION_ID,
            NotificationService.notificationIdFor("")
        )
    }

    @Test
    fun `UploadUseCase rejects empty date range before persisting and strips Room IDs from JSON`() {
        val repo = mock<ExportRepository>()
        val imagesDao = mock<ImagesDao>()
        val prefs = mock<PreferencesDao>()
        val storage = mock<FirebaseStorage>()
        val firestore = mock<FirebaseFirestore>()
        val session = Session.validate(Date(1000), Date(2000), Session.Content.TextOnly, Session.Format.JSON)

        whenever(repo.getTextReceiptsBeteewn(any(), any())).thenReturn(Single.just(emptyList()))

        val useCase = UploadUseCase(repo, imagesDao, prefs, storage, firestore, session)
        useCase().test().assertError { err ->
            err is ExportException && err.error == ExportException.Cause.EMPTY_RANGE
        }
        verify(repo, never()).persist(any(), any())
        verifyNoInteractions(firestore)

        val json = UploadUseCase.serializeTextReceipt(
            TextReceipt(
                id = 42L,
                merchantName = "Shop",
                date = Date(1000),
                total = 10f,
                currency = Currency.getInstance("RON"),
                category = Category.Grocery,
                productEntities = listOf(ProductEntity("Bread", 10f, 99L, 42L))
            )
        )
        assertFalse(json.contains("\"id\""))
        assertFalse(json.contains("\"receiptId\""))
        assertFalse(json.contains("\"productEntities\""))
        assertTrue(json.contains("\"products\""))
        assertTrue(json.contains("\"RON\""))
    }
}
