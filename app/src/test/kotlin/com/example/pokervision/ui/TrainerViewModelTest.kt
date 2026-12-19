package com.example.pokervision.ui

import com.example.pokervision.data.ProgressRecorder
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.TrainerMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

/** JUnit4-тесты логики тренажёра «Угадай комбинацию». */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainerViewModelTest {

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
    fun initialState_hasUnansweredDealWithValidRank() {
        val vm = TrainerViewModel(FakeRecorder(), Random(7))
        val state = vm.uiState.value

        assertFalse(state.answered)
        assertNull(state.selected)
        assertNull(state.isCorrect)
        assertTrue(state.deal.cards.size in 5..7)
        assertEquals(state.deal.handResult.rank, state.correctRank)
    }

    @Test
    fun answer_correct_recordsSuccessAndIgnoresSecondAnswer() {
        val recorder = FakeRecorder()
        val vm = TrainerViewModel(recorder, Random(7))
        val rank = vm.uiState.value.correctRank

        vm.answer(rank)
        advance()

        val state = vm.uiState.value
        assertTrue(state.answered)
        assertEquals(rank, state.selected)
        assertEquals(true, state.isCorrect)
        assertEquals(listOf(Recorded(TrainerMode.GUESS, true, rank)), recorder.answers)

        vm.answer(HandRank.entries.first { it != rank })
        advance()
        assertEquals(listOf(Recorded(TrainerMode.GUESS, true, rank)), recorder.answers)
    }

    @Test
    fun answer_wrong_recordsFailure() {
        val recorder = FakeRecorder()
        val vm = TrainerViewModel(recorder, Random(7))
        val correctRank = vm.uiState.value.correctRank
        val wrong = HandRank.entries.first { it != correctRank }

        vm.answer(wrong)
        advance()

        val state = vm.uiState.value
        assertEquals(wrong, state.selected)
        assertEquals(false, state.isCorrect)
        assertEquals(listOf(Recorded(TrainerMode.GUESS, false, correctRank)), recorder.answers)
    }

    @Test
    fun nextDeal_resetsSelectionAndDealsNewHand() {
        val vm = TrainerViewModel(FakeRecorder(), Random(7))
        val firstCards = vm.uiState.value.deal.cards
        vm.answer(vm.uiState.value.correctRank)
        advance()

        vm.nextDeal()
        val state = vm.uiState.value
        assertFalse(state.answered)
        assertNull(state.selected)
        assertNull(state.isCorrect)
        assertTrue(state.deal.cards != firstCards)
    }
}
