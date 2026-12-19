package com.example.pokervision.ui

import androidx.lifecycle.ViewModel
import com.example.pokervision.model.PokerFacts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import kotlin.random.Random

/** Индекс текущего факта в плашке на Home; новый факт выбирается случайно. */
class HomeViewModel(
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _factIndex = MutableStateFlow(0)
    val factIndex: StateFlow<Int> = _factIndex.asStateFlow()

    private var wasShown = false

    /** Вызывается при каждом появлении Home: при первом показе оставляет первый факт. */
    fun onHomeVisible() {
        if (wasShown) {
            pickRandomDifferent()
        } else {
            wasShown = true
        }
    }

    /** Ручное переключение факта: кнопка «Следующий факт» листает по порядку. */
    fun nextFact() {
        _factIndex.value = (_factIndex.value + 1) % PokerFacts.size
    }

    /** Случайный индекс, отличный от текущего (для возврата на Home). */
    private fun pickRandomDifferent() {
        val current = _factIndex.value
        if (PokerFacts.size <= 1) return
        val offset = random.nextInt(PokerFacts.size - 1)
        _factIndex.value = if (offset >= current) offset + 1 else offset
    }
}
