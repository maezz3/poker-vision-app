package com.example.pokervision.ml

import com.example.pokervision.model.Card

/**
 * Стабилизатор real-time распознавания: карта считается стабильной, если встретилась
 * минимум [minAppearances] раз в последних [windowSize] кадрах.
 *
 * Убирает мигание комбинации из-за одиночных пропусков/ложных срабатываний детектора:
 * новая карта появляется не раньше чем через [minAppearances] кадров, а пропавшая
 * исчезает только после [windowSize] - [minAppearances] + 1 кадров подряд без неё.
 */
class LiveHandStabilizer(
    private val windowSize: Int = DEFAULT_WINDOW_SIZE,
    private val minAppearances: Int = DEFAULT_MIN_APPEARANCES,
) {
    init {
        require(windowSize > 0) { "windowSize должен быть > 0" }
        require(minAppearances in 1..windowSize) {
            "minAppearances должен быть в 1..windowSize: $minAppearances"
        }
    }

    private val history = ArrayDeque<Set<Card>>()

    /** Добавляет кадр с распознанными [cards] и возвращает стабильный набор карт. */
    fun update(cards: Collection<Card>): Set<Card> {
        history.addLast(cards.toSet())
        while (history.size > windowSize) {
            history.removeFirst()
        }

        val counts = HashMap<Card, Int>()
        for (frame in history) {
            for (card in frame) {
                counts[card] = (counts[card] ?: 0) + 1
            }
        }
        return counts.filterValues { it >= minAppearances }.keys.toSet()
    }

    /** Сбрасывает историю кадров (например, при смене ориентации/перезапуске камеры). */
    fun reset() {
        history.clear()
    }

    companion object {
        const val DEFAULT_WINDOW_SIZE: Int = 5
        const val DEFAULT_MIN_APPEARANCES: Int = 3
    }
}
