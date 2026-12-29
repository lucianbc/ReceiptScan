package com.lucianbc.receiptscan.domain.extract

import android.graphics.Bitmap
import com.nhaarman.mockitokotlin2.any
import com.nhaarman.mockitokotlin2.mock
import io.reactivex.Observable
import io.reactivex.Single
import io.reactivex.plugins.RxJavaPlugins
import io.reactivex.schedulers.TestScheduler
import io.reactivex.subjects.PublishSubject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.`when`
import java.util.concurrent.TimeUnit

class ExtractUseCaseImplTest {

    private lateinit var testScheduler: TestScheduler

    @Before
    fun setup() {
        testScheduler = TestScheduler()
        RxJavaPlugins.setComputationSchedulerHandler { testScheduler }
        `when`(mockRepo.persist(any(), any())).thenReturn(Single.just(dummyDraftId))
        `when`(mockExtractor.invoke(dummyElements)).thenReturn(mock())
    }

    @After
    fun teardown() {
        RxJavaPlugins.reset()
    }

    @Test
    fun `use case state is idle and not completed when instantiated`() {
        subject = ExtractUseCaseImpl(mockFps, mockRepo, mockExtractor)
        subject.state.test()
            .assertNoErrors()
            .assertValue(State.Idle)
            .assertNotComplete()
    }

    @Test
    fun `when processing use case goes through all states and does not complete`() {
        subject = ExtractUseCaseImpl(mockFps, mockRepo, mockExtractor)

        val observer = subject.state.test()

        val extractObs = subject.extract(dummyScannable).test()
        testScheduler.triggerActions()
        extractObs.assertComplete()

        observer.assertNoErrors()
            .assertValues(State.Idle, State.Processing, State.Idle)
            .assertNotComplete()
    }

    @Test
    fun `when exception use case goes to error and allows subsequent recovery`() {
        `when`(mockRepo.persist(any(), any())).thenReturn(Single.error(dummyException))

        subject = ExtractUseCaseImpl(mockFps, mockRepo, mockExtractor)

        val observer = subject.state.test()

        val firstObs = subject.extract(dummyScannable).test()
        testScheduler.triggerActions()
        firstObs.assertError(Exception::class.java)

        observer.assertNoErrors()
            .assertValues(State.Idle, State.Processing, State.Error(dummyException))
            .assertNotComplete()

        // Re-entry from State.Error must succeed (no permanent lockout)
        `when`(mockRepo.persist(any(), any())).thenReturn(Single.just(dummyDraftId))
        val secondObs = subject.extract(dummyScannable).test()
        testScheduler.triggerActions()
        secondObs.assertComplete().assertValue(dummyDraftId)
        observer.assertValues(State.Idle, State.Processing, State.Error(dummyException), State.Processing, State.Idle)
    }

    @Test
    fun `when extract, the draft id is returned`() {
        subject = ExtractUseCaseImpl(mockFps, mockRepo, mockExtractor)

        val extractObs = subject.extract(dummyScannable).test()
        testScheduler.triggerActions()
        extractObs
            .assertComplete()
            .assertValue(dummyDraftId)
    }

    @Test
    fun `when successful, use case goes back to idle when computation disposed`() {
        subject = ExtractUseCaseImpl(mockFps, mockRepo, mockExtractor)

        val ocrSubject = PublishSubject.create<OcrElements>()
        val controlled = controlledScannable(ocrSubject)
        val states = subject.state.test()

        val disp = subject.extract(controlled).subscribe({}, {})
        testScheduler.triggerActions()
        disp.dispose()

        ocrSubject.onNext(dummyElements)
        ocrSubject.onComplete()
        testScheduler.triggerActions()

        states.assertValues(State.Idle, State.Processing, State.Idle)
    }

    @Test
    fun `when error, use case goes to error when computation disposed`() {
        subject = ExtractUseCaseImpl(mockFps, mockRepo, mockExtractor)

        val ocrSubject = PublishSubject.create<OcrElements>()
        val controlled = controlledScannable(ocrSubject)
        val states = subject.state.test()

        val disp = subject.extract(controlled).subscribe({}, {})
        testScheduler.triggerActions()
        disp.dispose()

        ocrSubject.onError(dummyException)
        testScheduler.triggerActions()

        states.assertValues(State.Idle, State.Processing, State.Error(dummyException))
    }

    @Test
    fun `when processing, second computation returns error and does not affect the state`() {
        subject = ExtractUseCaseImpl(mockFps, mockRepo, mockExtractor)

        val ocrSubject = PublishSubject.create<OcrElements>()
        val controlled = controlledScannable(ocrSubject)
        val states = subject.state.test()

        // Put the use case in processing mode
        subject.extract(controlled).subscribe({}, {})
        testScheduler.triggerActions()

        // Concurrent second extract is rejected
        val secondObs = subject.extract(dummyScannable).test()
        testScheduler.triggerActions()
        secondObs.assertError(IllegalStateException::class.java)

        // Complete first extraction cleanly
        ocrSubject.onNext(dummyElements)
        ocrSubject.onComplete()
        testScheduler.triggerActions()

        states.assertValues(State.Idle, State.Processing, State.Idle)
    }

    @Test
    fun `when fast scans the ocr elements are produced at given fps`() {
        val fps = 15f
        subject = ExtractUseCaseImpl(fps, mockRepo, mockExtractor)
        val previewObs = subject.preview.test()

        val source = Observable
            .interval(0, 2, TimeUnit.MILLISECONDS, testScheduler)
            .subscribe {
                subject.feedPreview(dummyScannable)
            }

        testScheduler.advanceTimeBy(1, TimeUnit.SECONDS)
        source.dispose()

        // 1000ms / floor(1000 / 15) = 1000 / 66 = 15 emissions
        assertEquals(fps.toInt(), previewObs.valueCount())
    }

    private fun controlledScannable(ocrSubject: PublishSubject<OcrElements>) = object : Scannable {
        override fun ocrElements(): Observable<OcrElements> = ocrSubject
        override fun image(): Observable<Bitmap> = Observable.just(mock())
    }

    private lateinit var subject: ExtractUseCase

    private val mockFps = 15f
    private val mockRepo: ExtractRepository = mock()
    private val mockExtractor: Extractor = mock()

    private val dummyDraftId = 1L
    private val dummyElements = sequenceOf(OcrElement("text", 0, 0, 1, 1))

    private val dummyScannable = object : Scannable {
        override fun ocrElements(): Observable<OcrElements> = Observable.just(dummyElements)
        override fun image(): Observable<Bitmap> = Observable.just(mock())
    }

    private val dummyException = Exception()
}