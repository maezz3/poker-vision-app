package com.example.pokervision.ui

import com.example.pokervision.data.ProgressRecorder
import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.poker.Winner
import com.example.pokervision.poker.WinnerDeck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

/** JUnit4-тесты логики тренажёра «Кто выиграл?». */
@OptIn(ExperimentalCoroutinesApi::class)
class WinnerViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private data class Recorded(
        val mode: TrainerMode,
        val correct: Boolean,
        val rank: HandRank?,
    )

    private class FakeRecorder : ProgressRecorder {
        val answers = mutableListOf<Recorded>()
        override suspend fun recordAnswer(mode: TrainerMode, correct: Boolean, rank: HandRank?) {
            answers.add(Recorded(mode, correct, rank))
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun advance() {
        dispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun initialState_hasUnansweredValidDeal() {
        val vm = WinnerViewModel(FakeRecorder(), Random(7))
        val state = vm.uiState.value

        assertFalse(state.answered)
        assertNull(state.selected)
        assertNull(state.isCorrect)
        assertEquals(5, state.deal.board.size)
        assertEquals(2, state.deal.firstHand.size)
        assertEquals(2, state.deal.secondHand.size)
        assertEquals(state.deal.winner, state.correctWinner)
    }

    @Test
    fun answer_correct_recordsWinnerSuccessOnce() {
        val recorder = FakeRecorder()
        val vm = WinnerViewModel(recorder, Random(7))
        val winner = vm.uiState.value.correctWinner

        vm.answer(winner)
        advance()

        val state = vm.uiState.value
        assertTrue(state.answered)
        assertEquals(winner, state.selected)
        assertEquals(true, state.isCorrect)
        assertEquals(listOf(Recorded(TrainerMode.WINNER, true, null)), recorder.answers)

        // Повторный ответ после выбора игнорируется.
        vm.answer(Winner.entries.first { it != winner })
        advance()
        assertEquals(1, recorder.answers.size)
    }

    @Test
    fun answer_wrong_recordsFailure() {
        val recorder = FakeRecorder()
        val vm = WinnerViewModel(recorder, Random(7))
        val correct = vm.uiState.value.correctWinner
        val wrong = Winner.entries.first { it != correct }

        vm.answer(wrong)
        advance()

        val state = vm.uiState.value
        assertEquals(wrong, state.selected)
        assertEquals(false, state.isCorrect)
        assertEquals(listOf(Recorded(TrainerMode.WINNER, false, null)), recorder.answers)
    }

    @Test
    fun tieDeal_tieAnswerIsCorrect() {
        val deck = listOf(
            Card(Rank.TEN, Suit.SPADES),
            Card(Rank.JACK, Suit.SPADES),
            Card(Rank.QUEEN, Suit.SPADES),
            Card(Rank.KING, Suit.SPADES),
            Card(Rank.ACE, Suit.SPADES),
        )
        val deal = WinnerDeck.resolve(
            board = deck,
            firstHand = listOf(Card(Rank.TWO, Suit.CLUBS), Card(Rank.THREE, Suit.DIAMONDS)),
            secondHand = listOf(Card(Rank.FOUR, Suit.HEARTS), Card(Rank.FIVE, Suit.CLUBS)),
        )
        val state = WinnerUiState(deal = deal, selected = Winner.TIE)

        assertEquals(Winner.TIE, state.correctWinner)
        assertEquals(true, state.isCorrect)
    }

    @Test
    fun nextDeal_resetsSelectionAndDealsNewCards() {
        val vm = WinnerViewModel(FakeRecorder(), Random(7))
        val firstDeal = vm.uiState.value.deal
        vm.answer(vm.uiState.value.correctWinner)
        advance()

        vm.nextDeal()
        val state = vm.uiState.value
        assertFalse(state.answered)
        assertNull(state.selected)
        assertNull(state.isCorrect)
        assertNotEquals(firstDeal, state.deal)
    }
}
