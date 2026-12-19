package com.example.pokervision.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.data.ProgressStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Общий прогресс тренажёра: статистика из DataStore + сброс. */
class ProgressViewModel(
    private val store: ProgressStore,
) : ViewModel() {

    val stats: StateFlow<ProgressStats> = store.stats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProgressStats(),
    )

    fun reset() {
        viewModelScope.launch { store.reset() }
    }
}
