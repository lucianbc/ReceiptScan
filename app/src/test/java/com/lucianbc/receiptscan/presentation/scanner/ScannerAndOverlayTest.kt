package com.lucianbc.receiptscan.presentation.scanner

import android.graphics.Bitmap
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.exifinterface.media.ExifInterface
import com.lucianbc.receiptscan.domain.extract.ExtractUseCase
import com.lucianbc.receiptscan.domain.extract.Scannable
import com.lucianbc.receiptscan.infrastructure.ScannableFactory
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ScannerAndOverlayTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Before
    fun setupRx() {
        RxAndroidPlugins.setInitMainThreadSchedulerHandler { Schedulers.trampoline() }
        RxJavaPlugins.setIoSchedulerHandler { Schedulers.trampoline() }
    }

    @After
    fun teardownRx() {
        RxAndroidPlugins.reset()
        RxJavaPlugins.reset()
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
        assertEquals(-100, mapped.left)
        assertEquals(0, mapped.top)
        assertEquals(300, mapped.right)
        assertEquals(400, mapped.bottom)
    }

    @Test
    fun `ScannerActivity exifOrientationToDegrees maps standard EXIF orientations`() {
        assertEquals(90, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(180, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(270, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_ROTATE_270))
        assertEquals(0, ScannerActivity.exifOrientationToDegrees(ExifInterface.ORIENTATION_NORMAL))
    }

    @Test
    fun `ScannerViewModel emits State Error on failure and scannedDraftId on success`() {
        val extractUseCase = mock<ExtractUseCase>()
        val factory = mock<ScannableFactory>()
        val scannable = mock<Scannable>()
        whenever(factory.create(any<Observable<Bitmap>>())).thenReturn(scannable)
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
}
