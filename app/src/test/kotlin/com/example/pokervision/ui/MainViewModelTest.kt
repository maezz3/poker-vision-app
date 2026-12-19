package com.example.pokervision.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pokervision.ml.CardDetectionException
import com.example.pokervision.ml.CardDetector
import com.example.pokervision.ml.FakeCardDetector
import com.example.pokervision.model.Card
import com.example.pokervision.model.DetectedCard
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.Closeable

/** JUnit4-тесты состояний и цепочки обработки MainViewModel без Android Bitmap. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(detector: CardDetector = FakeCardDetector()) =
        MainViewModel(detector, testDispatcher)

    private fun card(rank: Rank, suit: Suit) = Card(rank, suit)

    private fun detected(card: Card, confidence: Float = 0.9f) =
        DetectedCard(card = card, confidence = confidence, bbox = null)

    private fun advance() {
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun initialState_isIdle() {
        assertEquals(MainUiState.Idle, viewModel().uiState.value)
    }

    @Test
    fun processCapture_withFiveCards_setsProcessingThenResultAndReleases() {
        val vm = viewModel()
        var releaseCalls = 0

        vm.processCapture(
            detect = { FakeCardDetector.demoDetections() },
            release = { releaseCalls++ },
        )

        assertEquals(MainUiState.Processing, vm.uiState.value)
        assertEquals(0, releaseCalls)

        advance()

        val state = vm.uiState.value
        assertTrue("Ожидался Result, получено $state", state is MainUiState.Result)
        state as MainUiState.Result
        assertEquals(HandRank.FULL_HOUSE, state.handResult.rank)
        assertEquals(5, state.detectedCards.size)
        assertEquals(1, releaseCalls)
    }

    @Test
    fun processCapture_withSixCards_returnsResult() {
        val vm = viewModel()
        val detections = listOf(
            detected(card(Rank.ACE, Suit.HEARTS)),
            detected(card(Rank.KING, Suit.HEARTS)),
            detected(card(Rank.QUEEN, Suit.HEARTS)),
            detected(card(Rank.JACK, Suit.HEARTS)),
            detected(card(Rank.TEN, Suit.HEARTS)),
            detected(card(Rank.TWO, Suit.CLUBS)),
        )

        vm.processCapture(detect = { detections }, release = {})
        advance()

        val state = vm.uiState.value as MainUiState.Result
        assertEquals(HandRank.ROYAL_FLUSH, state.handResult.rank)
        assertEquals(6, state.detectedCards.size)
    }

    @Test
    fun processCapture_withSevenCards_returnsResult() {
        val vm = viewModel()
        val detections = listOf(
            detected(card(Rank.ACE, Suit.SPADES)),
            detected(card(Rank.KING, Suit.SPADES)),
            detected(card(Rank.QUEEN, Suit.SPADES)),
            detected(card(Rank.JACK, Suit.SPADES)),
            detected(card(Rank.TEN, Suit.SPADES)),
            detected(card(Rank.TWO, Suit.HEARTS)),
            detected(card(Rank.THREE, Suit.DIAMONDS)),
        )

        vm.processCapture(detect = { detections }, release = {})
        advance()

        val state = vm.uiState.value as MainUiState.Result
        assertEquals(HandRank.ROYAL_FLUSH, state.handResult.rank)
        assertEquals(7, state.detectedCards.size)
    }

    @Test
    fun processCapture_sortsDetectionsByConfidenceDescending() {
        val vm = viewModel()
        val detections = listOf(
            detected(card(Rank.TWO, Suit.CLUBS), 0.95f),
            detected(card(Rank.ACE, Suit.SPADES), 0.70f),
            detected(card(Rank.KING, Suit.SPADES), 0.90f),
            detected(card(Rank.QUEEN, Suit.SPADES), 0.80f),
            detected(card(Rank.JACK, Suit.SPADES), 0.60f),
            detected(card(Rank.TEN, Suit.SPADES), 0.50f),
        )

        vm.processCapture(detect = { detections }, release = {})
        advance()

        val state = vm.uiState.value as MainUiState.Result
        assertEquals(
            listOf(0.95f, 0.90f, 0.80f, 0.70f, 0.60f, 0.50f),
            state.detectedCards.map { it.confidence },
        )
        // Двойка не входит в лучшую пятёрку, но общий результат всё равно флеш-рояль.
        assertEquals(HandRank.ROYAL_FLUSH, state.handResult.rank)
    }

    @Test
    fun processCapture_withFourCards_setsErrorAndReleases() {
        val vm = viewModel()
        var releaseCalls = 0
        val detections = FakeCardDetector.demoDetections().take(4)

        vm.processCapture(detect = { detections }, release = { releaseCalls++ })
        advance()

        val state = vm.uiState.value as MainUiState.Error
        assertTrue(state.message.contains("4"))
        assertTrue(state.message.contains("от 5 до 7"))
        assertEquals(1, releaseCalls)
    }

    @Test
    fun processCapture_withEightCards_setsError() {
        val vm = viewModel()
        val detections = listOf(
            detected(card(Rank.ACE, Suit.SPADES)),
            detected(card(Rank.KING, Suit.SPADES)),
            detected(card(Rank.QUEEN, Suit.SPADES)),
            detected(card(Rank.JACK, Suit.SPADES)),
            detected(card(Rank.TEN, Suit.SPADES)),
            detected(card(Rank.NINE, Suit.SPADES)),
            detected(card(Rank.EIGHT, Suit.SPADES)),
            detected(card(Rank.SEVEN, Suit.SPADES)),
        )

        vm.processCapture(detect = { detections }, release = {})
        advance()

        val state = vm.uiState.value as MainUiState.Error
        assertTrue(state.message.contains("8"))
        assertTrue(state.message.contains("от 5 до 7"))
    }

    @Test
    fun processCapture_whenDetectorThrows_setsErrorWithMessageAndReleases() {
        val vm = viewModel()
        var releaseCalls = 0

        vm.processCapture(
            detect = { throw CardDetectionException("Не удалось загрузить модель") },
            release = { releaseCalls++ },
        )
        advance()

        val state = vm.uiState.value as MainUiState.Error
        assertTrue(state.message.contains("Не удалось распознать карты"))
        assertTrue(state.message.contains("Не удалось загрузить модель"))
        assertEquals(1, releaseCalls)
    }

    @Test
    fun processCapture_whenDetectorReturnsDuplicateCards_setsError() {
        val vm = viewModel()
        var releaseCalls = 0
        val aceOfSpades = card(Rank.ACE, Suit.SPADES)
        val detections = listOf(
            detected(aceOfSpades),
            detected(aceOfSpades),
            detected(card(Rank.KING, Suit.CLUBS)),
            detected(card(Rank.KING, Suit.HEARTS)),
            detected(card(Rank.QUEEN, Suit.DIAMONDS)),
        )

        vm.processCapture(detect = { detections }, release = { releaseCalls++ })
        advance()

        val state = vm.uiState.value as MainUiState.Error
        assertTrue(state.message.contains("повторяющиеся"))
        assertEquals(1, releaseCalls)
    }

    @Test
    fun secondCaptureDuringProcessing_isIgnoredAndReleasedImmediately() {
        val vm = viewModel()
        var firstReleases = 0
        var secondReleases = 0
        var secondDetectCalls = 0

        vm.processCapture(
            detect = { FakeCardDetector.demoDetections() },
            release = { firstReleases++ },
        )
        vm.processCapture(
            detect = {
                secondDetectCalls++
                FakeCardDetector.demoDetections()
            },
            release = { secondReleases++ },
        )

        assertEquals(MainUiState.Processing, vm.uiState.value)
        assertEquals(0, firstReleases)
        assertEquals(1, secondReleases)
        assertEquals(0, secondDetectCalls)

        advance()

        assertTrue(vm.uiState.value is MainUiState.Result)
        assertEquals(1, firstReleases)
        assertEquals(0, secondDetectCalls)
    }

    @Test
    fun onCaptureError_setsErrorAndResetReturnsIdle() {
        val vm = viewModel()

        vm.onCaptureError("Не удалось сделать снимок: ошибка камеры")
        assertEquals(
            MainUiState.Error("Не удалось сделать снимок: ошибка камеры"),
            vm.uiState.value,
        )

        vm.reset()
        assertEquals(MainUiState.Idle, vm.uiState.value)
    }

    @Test
    fun onCaptureError_duringProcessing_isIgnored() {
        val vm = viewModel()

        vm.processCapture(detect = { FakeCardDetector.demoDetections() }, release = {})
        vm.onCaptureError("поздняя ошибка камеры")
        assertEquals(MainUiState.Processing, vm.uiState.value)

        advance()
        assertTrue(vm.uiState.value is MainUiState.Result)
    }

    @Test
    fun reset_afterResult_returnsIdleAndAllowsNextCapture() {
        val vm = viewModel()
        vm.processCapture(detect = { FakeCardDetector.demoDetections() }, release = {})
        advance()
        assertTrue(vm.uiState.value is MainUiState.Result)

        vm.reset()
        assertEquals(MainUiState.Idle, vm.uiState.value)

        vm.processCapture(detect = { emptyList() }, release = {})
        advance()
        assertTrue(vm.uiState.value is MainUiState.Error)
    }

    @Test
    fun replaceCard_updatesCardRecomputesHandAndMarksManual() {
        val vm = viewModel()
        val detections = listOf(
            detected(card(Rank.ACE, Suit.SPADES)),
            detected(card(Rank.ACE, Suit.HEARTS)),
            detected(card(Rank.ACE, Suit.DIAMONDS)),
            detected(card(Rank.KING, Suit.CLUBS)),
            detected(card(Rank.KING, Suit.SPADES)),
        )
        vm.processCapture(detect = { detections }, release = {})
        advance()

        val before = vm.uiState.value as MainUiState.Result
        assertEquals(HandRank.FULL_HOUSE, before.handResult.rank)
        val king = before.detectedCards.first { it.card == card(Rank.KING, Suit.CLUBS) }

        vm.replaceCard(king, card(Rank.ACE, Suit.CLUBS))

        val after = vm.uiState.value as MainUiState.Result
        assertEquals(HandRank.FOUR_OF_A_KIND, after.handResult.rank)
        assertEquals(5, after.detectedCards.size)
        val replaced = after.detectedCards.first { it.card == card(Rank.ACE, Suit.CLUBS) }
        assertTrue(replaced.manuallyEdited)
        assertEquals(1f, replaced.confidence, 0.0001f)
        assertTrue(after.detectedCards.filterNot { it.manuallyEdited }.size == 4)
    }

    @Test
    fun replaceCard_sameOrDuplicateCard_isIgnored() {
        val vm = viewModel()
        vm.processCapture(detect = { FakeCardDetector.demoDetections() }, release = {})
        advance()
        val before = vm.uiState.value as MainUiState.Result
        val king = before.detectedCards.first { it.card == card(Rank.KING, Suit.CLUBS) }

        vm.replaceCard(king, king.card)
        assertEquals(before, vm.uiState.value)

        vm.replaceCard(king, card(Rank.ACE, Suit.SPADES))
        assertEquals(before, vm.uiState.value)
    }

    @Test
    fun removeCard_whenFiveCards_isIgnored() {
        val vm = viewModel()
        vm.processCapture(detect = { FakeCardDetector.demoDetections() }, release = {})
        advance()
        val before = vm.uiState.value as MainUiState.Result

        vm.removeCard(before.detectedCards.first())

        assertEquals(before, vm.uiState.value)
    }

    @Test
    fun removeCard_whenSixCards_removesCardAndRecomputesHand() {
        val vm = viewModel()
        val detections = listOf(
            detected(card(Rank.ACE, Suit.SPADES)),
            detected(card(Rank.ACE, Suit.HEARTS)),
            detected(card(Rank.ACE, Suit.DIAMONDS)),
            detected(card(Rank.KING, Suit.CLUBS)),
            detected(card(Rank.KING, Suit.SPADES)),
            detected(card(Rank.QUEEN, Suit.DIAMONDS)),
        )
        vm.processCapture(detect = { detections }, release = {})
        advance()
        val before = vm.uiState.value as MainUiState.Result
        assertEquals(HandRank.FULL_HOUSE, before.handResult.rank)
        val extraKing = before.detectedCards.first { it.card == card(Rank.KING, Suit.CLUBS) }

        vm.removeCard(extraKing)

        val after = vm.uiState.value as MainUiState.Result
        assertEquals(5, after.detectedCards.size)
        assertEquals(HandRank.THREE_OF_A_KIND, after.handResult.rank)
        assertTrue(after.detectedCards.none { it.card == card(Rank.KING, Suit.CLUBS) })
    }

    @Test
    fun replaceCard_whenNotResult_isIgnored() {
        val vm = viewModel()
        val detectedCard = detected(card(Rank.TWO, Suit.CLUBS))

        vm.replaceCard(detectedCard, card(Rank.ACE, Suit.SPADES))
        vm.removeCard(detectedCard)

        assertEquals(MainUiState.Idle, vm.uiState.value)
    }

    @Test
    fun onCleared_closesCloseableDetector() {
        val detector = CloseableDetector()
        val store = ViewModelStore()
        val factory = viewModelFactory {
            initializer { MainViewModel(detector, testDispatcher) }
        }
        ViewModelProvider(store, factory)[MainViewModel::class.java]

        store.clear()

        assertTrue(detector.closed)
    }

    private class CloseableDetector : CardDetector, Closeable {
        var closed = false
            private set

        override fun detect(bitmap: Bitmap): List<DetectedCard> = emptyList()

        override fun close() {
            closed = true
        }
    }
}
