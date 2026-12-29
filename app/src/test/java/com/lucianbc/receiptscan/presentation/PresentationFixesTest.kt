package com.lucianbc.receiptscan.presentation

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.exifinterface.media.ExifInterface
import androidx.room.RoomDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.FirebaseStorage
import com.lucianbc.receiptscan.domain.collect.OcrElement
import com.lucianbc.receiptscan.domain.collect.Product
import com.lucianbc.receiptscan.domain.collect.Receipt
import com.lucianbc.receiptscan.domain.drafts.Draft
import com.lucianbc.receiptscan.domain.drafts.DraftValidationException
import com.lucianbc.receiptscan.domain.drafts.DraftsUseCase
import com.lucianbc.receiptscan.domain.drafts.dummyDraft
import com.lucianbc.receiptscan.domain.export.*
import com.lucianbc.receiptscan.domain.extract.ExtractUseCase
import com.lucianbc.receiptscan.domain.model.Category
import com.lucianbc.receiptscan.domain.receipts.ReceiptsUseCase
import com.lucianbc.receiptscan.infrastructure.ScannableFactory
import com.lucianbc.receiptscan.infrastructure.dao.AppDatabase
import com.lucianbc.receiptscan.infrastructure.dao.ImagesDao
import com.lucianbc.receiptscan.infrastructure.dao.PreferencesDao
import com.lucianbc.receiptscan.infrastructure.entities.ProductEntity
import com.lucianbc.receiptscan.infrastructure.services.ExportService
import com.lucianbc.receiptscan.infrastructure.services.NotificationService
import com.lucianbc.receiptscan.infrastructure.workers.ReceiptSenderWorker
import com.lucianbc.receiptscan.presentation.draft.DraftViewModel
import com.lucianbc.receiptscan.presentation.home.exports.UploadUseCase
import com.lucianbc.receiptscan.presentation.home.exports.form.extractDateRange
import com.lucianbc.receiptscan.presentation.receipt.ReceiptViewModel
import com.lucianbc.receiptscan.presentation.scanner.OcrOverlayTransform
import com.lucianbc.receiptscan.presentation.scanner.ScannerActivity
import com.lucianbc.receiptscan.presentation.scanner.ScannerViewModel
import org.mockito.kotlin.*
import io.reactivex.Completable
import io.reactivex.Flowable
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.FileNotFoundException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutionException

class PresentationFixesTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Before
    fun setupRxAndroid() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        io.reactivex.plugins.RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
    }

    @After
    fun teardownRxAndroid() {
        RxAndroidPlugins.reset()
        io.reactivex.plugins.RxJavaPlugins.reset()
    }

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
    fun `DateRangeFragment extractDateRange handles empty and unsorted lists`() {
        assertNull(extractDateRange(emptyList()))
        val d1 = Date(1000)
        val d2 = Date(2000)
        val d3 = Date(3000)
        assertEquals(d1 to d1, extractDateRange(listOf(d1)))
        assertEquals(d1 to d3, extractDateRange(listOf(d3, d1, d2)))
    }

    @Test
    fun `OcrOverlayTransform scales center-crop boxes and handles 90-degree rotation`() {
        assertEquals(480 to 640, OcrOverlayTransform.orientedDimensions(640, 480, 90))
        assertEquals(640 to 480, OcrOverlayTransform.orientedDimensions(640, 480, 180))

        val mapped = OcrOverlayTransform.mapCenterCrop(
            left = 0, top = 0, right = 100, bottom = 100,
            imageWidth = 100, imageHeight = 100,
            viewWidth = 200, viewHeight = 400
        )
        // scale = max(2, 4) = 4; scaledWidth = 400 -> offsetX = (200 - 400)/2 = -100, offsetY = 0
        assertEquals(-100, mapped.left)
        assertEquals(0, mapped.top)
        assertEquals(300, mapped.right)
        assertEquals(400, mapped.bottom)
    }

    @Test
    fun `filterCategories matches displayName case-insensitively`() {
        val all = Category.values().toList()
        val matched = filterCategories("others", all)
        assertEquals(listOf(Category.NotAssigned), matched)
        assertEquals(all, filterCategories("   ", all))
    }

    @Test
    fun `ScannerActivity exifOrientationToDegrees maps standard EXIF orientations`() {
        assertEquals(90, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(180, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(270, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_270))
        assertEquals(0, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_NORMAL))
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

    @Test
    fun `ScannerViewModel emits State Error on failure and scannedDraftId on success`() {
        val extractUseCase = mock<ExtractUseCase>()
        val factory = mock<ScannableFactory>()
        val scannable = mock<com.lucianbc.receiptscan.domain.extract.Scannable>()
        whenever(factory.create(any<Observable<android.graphics.Bitmap>>())).thenReturn(scannable)
        whenever(extractUseCase.extract(scannable)).thenReturn(Single.error(RuntimeException("ocr fail")))

        val vm = ScannerViewModel(extractUseCase, factory)
        vm.process(Observable.empty())
        assertEquals(ScannerViewModel.State.Error, vm.state.value)

        whenever(extractUseCase.extract(scannable)).thenReturn(Single.just(77L))
        vm.process(Observable.empty())
        assertEquals(77L, vm.scannedDraftId.value)
        vm.onDraftNavigationHandled()
        assertNull(vm.scannedDraftId.value)
    }

    @Test
    fun `DraftViewModel init is idempotent and validateDraft emits ActionEvent without crashing`() {
        val draftsUseCase = mock<DraftsUseCase>()
        val manage = mock<DraftsUseCase.Manage>()
        whenever(manage.value).thenReturn(Flowable.just(dummyDraft))
        whenever(manage.image).thenReturn(Flowable.never())
        whenever(manage.update(any<Unit>(), any())).thenReturn(Completable.complete())
        whenever(manage.moveToValid()).thenReturn(
            Completable.error(DraftValidationException(setOf(DraftValidationException.Field.MERCHANT_NAME)))
        )
        whenever(draftsUseCase.fetch(10L)).thenReturn(manage)

        val vm = DraftViewModel(draftsUseCase)
        vm.init(10L)
        vm.init(10L)
        verify(draftsUseCase, times(1)).fetch(10L)

        vm.validateDraft()
        assertTrue(vm.actionEvent.value is DraftViewModel.ActionEvent.ValidationFailed)
    }

    @Test
    fun `ReceiptViewModel init is idempotent and exportText delivers errors safely`() {
        val receiptsUseCase = mock<ReceiptsUseCase>()
        val manage = mock<ReceiptsUseCase.Manage>()
        val imagesDao = mock<ImagesDao>()
        whenever(manage.receipt).thenReturn(Flowable.never())
        whenever(manage.exportReceipt()).thenReturn(Single.error(IOException("boom")))
        whenever(receiptsUseCase.fetch(5L)).thenReturn(manage)

        val vm = ReceiptViewModel(receiptsUseCase, imagesDao)
        vm.init(5L)
        vm.init(5L)
        verify(receiptsUseCase, times(1)).fetch(5L)

        var capturedError: Throwable? = null
        vm.exportText({}, { capturedError = it })
        assertTrue(capturedError is IOException)
    }
}
