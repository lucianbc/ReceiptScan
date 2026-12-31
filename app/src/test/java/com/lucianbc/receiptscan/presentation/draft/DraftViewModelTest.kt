package com.lucianbc.receiptscan.presentation.draft

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.lucianbc.receiptscan.domain.drafts.Draft
import com.lucianbc.receiptscan.domain.drafts.DraftValidationException
import com.lucianbc.receiptscan.domain.drafts.DraftsUseCase
import com.lucianbc.receiptscan.domain.model.Category
import io.reactivex.Completable
import io.reactivex.Flowable
import io.reactivex.android.plugins.RxAndroidPlugins
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.Schedulers
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.*

class DraftViewModelTest {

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
    fun `DraftViewModel init is idempotent and validateDraft emits ActionEvent without crashing`() {
        val dummyDraft = Draft(
            10L,
            "Shop",
            Date(1000),
            12f,
            Currency.getInstance("RON"),
            Category.Grocery,
            emptyList(),
            emptyList()
        )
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
}
