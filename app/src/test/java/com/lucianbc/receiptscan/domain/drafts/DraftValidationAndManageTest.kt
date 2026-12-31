package com.lucianbc.receiptscan.domain.drafts

import com.lucianbc.receiptscan.domain.collect.CollectingOption
import com.lucianbc.receiptscan.domain.collect.ReceiptCollector
import org.mockito.kotlin.*
import io.reactivex.Completable
import io.reactivex.Flowable
import io.reactivex.processors.PublishProcessor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DraftValidationAndManageTest {

    private val mockRepo = mock<DraftsRepository>()
    private val mockSender = mock<ReceiptCollector>()
    private val collectingOption = object : CollectingOption {
        override val enabled: Boolean = true
        override val appId: String = "test-app"
    }

    @Before
    fun setup() {
        whenever(mockRepo.update(any())).thenReturn(Completable.complete())
        whenever(mockRepo.moveDraftToValid(any())).thenReturn(Completable.complete())
    }

    @Test
    fun `moveToValid rejects blank merchantName with DraftValidationException`() {
        val invalid = dummyDraft.copy(merchantName = "   ")
        val useCase = ManageUseCase(dummyId, Flowable.just(invalid), mockRepo, collectingOption, mockSender)

        useCase.moveToValid().test().await().assertError { err ->
            err is DraftValidationException &&
                DraftValidationException.Field.MERCHANT_NAME in err.missingFields
        }

        verify(mockRepo, never()).moveDraftToValid(any())
        verifyNoInteractions(mockSender)
    }

    @Test
    fun `moveToValid rejects null total with DraftValidationException`() {
        val invalid = dummyDraft.copy(total = null)
        val useCase = ManageUseCase(dummyId, Flowable.just(invalid), mockRepo, collectingOption, mockSender)

        useCase.moveToValid().test().await().assertError { err ->
            err is DraftValidationException &&
                DraftValidationException.Field.TOTAL in err.missingFields
        }

        verify(mockRepo, never()).moveDraftToValid(any())
        verifyNoInteractions(mockSender)
    }

    @Test
    fun `ManageUseCase releases upstream Room subscription when downstream cancels`() {
        val processor = PublishProcessor.create<Draft>()
        val useCase = ManageUseCase(dummyId, processor, mockRepo, collectingOption, mockSender)

        val sub = useCase.value.test()
        assertTrue(processor.hasSubscribers())
        sub.dispose()
        assertFalse(processor.hasSubscribers())
    }
}
