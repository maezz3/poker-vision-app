package com.example.pokervision.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokervision.data.ProgressRecorder
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.poker.TrainerDeal
import com.example.pokervision.poker.TrainerDeck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Состояние одной раздачи тренажёра «Угадай комбинацию». */
data class TrainerUiState(
    val deal: TrainerDeal,
    val selected: HandRank? = null,
) {
    val answered: Boolean get() = selected != null
    val isCorrect: Boolean? get() = selected?.let { it == deal.correctRank }
    val correctRank: HandRank get() = deal.correctRank
}

/** Логика тренажёра: раздача, ответ, переход к следующей руке, запись прогресса. */
class TrainerViewModel(
    private val recorder: ProgressRecorder,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainerUiState(deal = TrainerDeck.deal(random)))
    val uiState: StateFlow<TrainerUiState> = _uiState.asStateFlow()

    fun answer(rank: HandRank) {
        val current = _uiState.value
        if (current.answered) return

        _uiState.value = current.copy(selected = rank)
        val correct = rank == current.deal.correctRank
        viewModelScope.launch {
            recorder.recordAnswer(TrainerMode.GUESS, correct, current.deal.correctRank)
        }
    }

    fun nextDeal() {
        _uiState.value = TrainerUiState(deal = TrainerDeck.deal(random))
    }
}
