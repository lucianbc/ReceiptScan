package com.lucianbc.receiptscan.presentation.receipt

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.lucianbc.receiptscan.domain.receipts.ReceiptsUseCase
import com.lucianbc.receiptscan.infrastructure.dao.ImagesDao
import io.reactivex.Flowable
import io.reactivex.Single
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.io.IOException

class ReceiptViewModelTest {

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
