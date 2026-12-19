package com.example.pokervision.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokervision.data.ProgressRecorder
import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.HandResult
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.poker.HandEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Состояние задания «Собери комбинацию» с камерой. */
data class CollectUiState(
    val target: HandRank,
    val taskId: Int = 0,
    val stableCards: Set<Card> = emptySet(),
    val currentHand: HandResult? = null,
    val solved: Boolean = false,
)

/**
 * Логика режима «Собери комбинацию»: случайное задание, проверка стабильного набора карт
 * из real-time детектора и запись успеха в прогресс.
 */
class CollectViewModel(
    private val recorder: ProgressRecorder,
    private val random: Random = Random.Default,
) : ViewModel() {

    private var taskCounter = 0
    private val _uiState = MutableStateFlow(newTask(exclude = null))
    val uiState: StateFlow<CollectUiState> = _uiState.asStateFlow()

    /** Принимает стабильный набор карт из [com.example.pokervision.camera.CameraPreview]. */
    fun onStableCards(cards: Set<Card>) {
        val current = _uiState.value
        if (current.solved) return

        val hand = if (cards.size in HandEvaluator.MIN_CARDS..HandEvaluator.MAX_CARDS) {
            runCatching { HandEvaluator.evaluate(cards.toList()) }.getOrNull()
        } else {
            null
        }
        val solved = hand != null && matches(current.target, hand.rank)
        if (!solved && cards == current.stableCards && hand == current.currentHand) return

        _uiState.value = current.copy(
            stableCards = cards,
            currentHand = hand,
            solved = solved,
        )
        if (solved) {
            viewModelScope.launch { recorder.recordAnswer(TrainerMode.COLLECT, true) }
        }
    }

    fun nextTask() {
        _uiState.value = newTask(exclude = _uiState.value.target)
    }

    private fun newTask(exclude: HandRank?): CollectUiState {
        val candidates = HandRank.entries.filter { it != exclude }.ifEmpty { HandRank.entries }
        val target = candidates.random(random)
        taskCounter++
        return CollectUiState(target = target, taskId = taskCounter)
    }

    companion object {
        /** Флеш-рояль засчитывается и как стрит-флеш (рояль — его частный случай). */
        internal fun matches(target: HandRank, actual: HandRank): Boolean = when (target) {
            HandRank.ROYAL_FLUSH -> actual == HandRank.ROYAL_FLUSH
            HandRank.STRAIGHT_FLUSH -> actual == HandRank.STRAIGHT_FLUSH || actual == HandRank.ROYAL_FLUSH
            else -> actual == target
        }
    }
}
