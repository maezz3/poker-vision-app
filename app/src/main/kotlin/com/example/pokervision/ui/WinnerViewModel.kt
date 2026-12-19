package com.example.pokervision.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokervision.data.ProgressRecorder
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.poker.Winner
import com.example.pokervision.poker.WinnerDeal
import com.example.pokervision.poker.WinnerDeck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Состояние одной раздачи тренажёра «Кто выиграл?». */
data class WinnerUiState(
    val deal: WinnerDeal,
    val selected: Winner? = null,
) {
    val answered: Boolean get() = selected != null
    val isCorrect: Boolean? get() = selected?.let { it == deal.winner }
    val correctWinner: Winner get() = deal.winner
}

/** Логика тренажёра «Кто выиграл?»: раздача стола и двух рук, ответ, запись в статистику режима. */
class WinnerViewModel(
    private val recorder: ProgressRecorder,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WinnerUiState(deal = WinnerDeck.deal(random)))
    val uiState: StateFlow<WinnerUiState> = _uiState.asStateFlow()

    fun answer(winner: Winner) {
        val current = _uiState.value
        if (current.answered) return

        _uiState.value = current.copy(selected = winner)
        val correct = winner == current.deal.winner
        viewModelScope.launch {
            recorder.recordAnswer(TrainerMode.WINNER, correct)
        }
    }

    fun nextDeal() {
        _uiState.value = WinnerUiState(deal = WinnerDeck.deal(random))
    }
}
