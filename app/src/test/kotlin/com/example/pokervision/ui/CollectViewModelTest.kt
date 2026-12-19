package com.example.pokervision.ui

import com.example.pokervision.data.ProgressRecorder
import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.poker.TrainerDeck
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

/** JUnit4-тесты логики режима «Собери комбинацию». */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectViewModelTest {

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
    fun initialState_hasValidUnsolvedTask() {
        val vm = CollectViewModel(FakeRecorder(), Random(5))
        val state = vm.uiState.value

        assertFalse(state.solved)
        assertEquals(1, state.taskId)
        assertTrue(state.stableCards.isEmpty())
        assertNull(state.currentHand)
        assertTrue(state.target in HandRank.entries)
    }

    @Test
    fun onStableCards_matchingHand_solvesAndRecordsOnce() {
        val recorder = FakeRecorder()
        val vm = CollectViewModel(recorder, Random(5))
        val target = vm.uiState.value.target
        // Генерируем гарантированно подходящую руку 5–7 карт для выбранного задания.
        val cards = TrainerDeck.generateCards(target, Random(11))
        assertTrue(cards.size in 5..7)

        vm.onStableCards(cards.toSet())
        val state = vm.uiState.value
        assertTrue(state.solved)
        assertEquals(target, state.currentHand?.rank)
        assertEquals(cards.toSet(), state.stableCards)
        advance()
        assertEquals(listOf(Recorded(TrainerMode.COLLECT, true, null)), recorder.answers)

        // Повторные кадры после успеха не должны записывать прогресс ещё раз.
        vm.onStableCards(cards.toSet())
        advance()
        assertEquals(1, recorder.answers.size)
    }

    @Test
    fun onStableCards_wrongHand_doesNotSolveOrRecord() {
        val recorder = FakeRecorder()
        val vm = CollectViewModel(recorder, Random(5))
        val target = vm.uiState.value.target
        val otherRank = HandRank.entries.first {
            it != target && !CollectViewModel.matches(target, it)
        }
        val cards = TrainerDeck.generateCards(otherRank, Random(3))

        vm.onStableCards(cards.toSet())
        val state = vm.uiState.value
        assertFalse(state.solved)
        assertEquals(otherRank, state.currentHand?.rank)
        advance()
        assertTrue(recorder.answers.isEmpty())
    }

    @Test
    fun onStableCards_fewerThanFiveCards_hasNoHand() {
        val vm = CollectViewModel(FakeRecorder(), Random(5))
        val cards = setOf(
            Card(Rank.ACE, Suit.SPADES),
            Card(Rank.KING, Suit.SPADES),
            Card(Rank.QUEEN, Suit.SPADES),
            Card(Rank.JACK, Suit.SPADES),
        )

        vm.onStableCards(cards)

        val state = vm.uiState.value
        assertFalse(state.solved)
        assertNull(state.currentHand)
        assertEquals(cards, state.stableCards)
    }

    @Test
    fun nextTask_resetsStateAndPicksDifferentTarget() {
        val vm = CollectViewModel(FakeRecorder(), Random(5))
        val firstTarget = vm.uiState.value.target
        val firstId = vm.uiState.value.taskId
        val matching = TrainerDeck.generateCards(firstTarget, Random(11)).toSet()
        vm.onStableCards(matching)
        assertTrue(vm.uiState.value.solved)

        vm.nextTask()
        val state = vm.uiState.value
        assertFalse(state.solved)
        assertNotEquals(firstTarget, state.target)
        assertTrue(state.taskId > firstId)
        assertTrue(state.stableCards.isEmpty())
        assertNull(state.currentHand)
    }

    @Test
    fun matches_straightFlushAcceptsRoyalFlush() {
        assertTrue(CollectViewModel.matches(HandRank.STRAIGHT_FLUSH, HandRank.STRAIGHT_FLUSH))
        assertTrue(CollectViewModel.matches(HandRank.STRAIGHT_FLUSH, HandRank.ROYAL_FLUSH))
        assertFalse(CollectViewModel.matches(HandRank.ROYAL_FLUSH, HandRank.STRAIGHT_FLUSH))
        assertFalse(CollectViewModel.matches(HandRank.FLUSH, HandRank.ROYAL_FLUSH))
        assertTrue(CollectViewModel.matches(HandRank.FULL_HOUSE, HandRank.FULL_HOUSE))
    }
}
