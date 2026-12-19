package com.example.pokervision.poker

import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.HandResult
import com.example.pokervision.model.Rank
import com.example.pokervision.model.russianName
import com.example.pokervision.model.shortLabel
import com.example.pokervision.model.symbol

/**
 * Оценка покерной руки из 5–7 карт (например, техасский холдем).
 *
 * Перебирает все сочетания по 5 карт (не более C(7,5) = 21), оценивает каждое
 * и возвращает лучшую комбинацию, лучшие 5 карт и описание на русском.
 */
object HandEvaluator {
    const val MIN_CARDS = 5
    const val MAX_CARDS = 7
    private const val HAND_SIZE = 5

    /**
     * @throws IllegalArgumentException если карт меньше 5, больше 7
     * или среди них есть одинаковые карты (тот же ранг и та же масть).
     */
    fun evaluate(cards: List<Card>): HandResult {
        validate(cards)
        val best = findBest(cards)
        val ordered = orderForDisplay(best.cards, best.score)
        return HandResult(
            rank = best.score.rank,
            bestFive = ordered,
            description = buildDescription(best.score, ordered),
        )
    }

    /**
     * Сравнивает две руки по 5–7 карт с учётом комбинации и всех тайбрейкеров.
     * @return положительное число, если [first] сильнее; отрицательное, если сильнее [second]; 0 — ничья.
     */
    fun compare(first: List<Card>, second: List<Card>): Int {
        validate(first)
        validate(second)
        return findBest(first).score.compareTo(findBest(second).score)
    }

    private fun validate(cards: List<Card>) {
        require(cards.size in MIN_CARDS..MAX_CARDS) {
            "Нужно от $MIN_CARDS до $MAX_CARDS карт, передано: ${cards.size}"
        }
        require(cards.distinct().size == cards.size) {
            "В руке есть повторяющиеся карты (одинаковые ранг и масть)"
        }
    }

    private fun findBest(cards: List<Card>): BestFive {
        var best: BestFive? = null
        for (indices in combinationIndices(cards.size, HAND_SIZE)) {
            val combo = indices.map { cards[it] }
            val score = evaluateFive(combo)
            val currentBest = best
            if (currentBest == null || score > currentBest.score) {
                best = BestFive(score, combo)
            }
        }
        return requireNotNull(best)
    }

    private data class BestFive(
        val score: HandScore,
        val cards: List<Card>,
    )

    private fun evaluateFive(cards: List<Card>): HandScore {
        val ranksDesc = cards.map { it.rank.value }.sortedDescending()
        val groups = cards
            .groupingBy { it.rank }
            .eachCount()
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<Rank, Int>> { it.value }
                    .thenByDescending { it.key.value },
            )

        val isFlush = cards.all { it.suit == cards.first().suit }
        val distinctRanks = ranksDesc.distinct()
        val isWheel = distinctRanks == listOf(14, 5, 4, 3, 2)
        val isStraight = distinctRanks.size == 5 &&
            (isWheel || distinctRanks.first() - distinctRanks.last() == 4)
        val straightHigh = if (isWheel) 5 else distinctRanks.first()

        return when {
            isFlush && isStraight && straightHigh == 14 ->
                HandScore(HandRank.ROYAL_FLUSH, listOf(14))

            isFlush && isStraight ->
                HandScore(HandRank.STRAIGHT_FLUSH, listOf(straightHigh))

            groups.first().value == 4 ->
                HandScore(
                    HandRank.FOUR_OF_A_KIND,
                    listOf(groups[0].key.value, groups[1].key.value),
                )

            groups.first().value == 3 && groups.getOrNull(1)?.value == 2 ->
                HandScore(
                    HandRank.FULL_HOUSE,
                    listOf(groups[0].key.value, groups[1].key.value),
                )

            isFlush ->
                HandScore(HandRank.FLUSH, ranksDesc)

            isStraight ->
                HandScore(HandRank.STRAIGHT, listOf(straightHigh))

            groups.first().value == 3 ->
                HandScore(
                    HandRank.THREE_OF_A_KIND,
                    listOf(groups[0].key.value) + groups.drop(1).map { it.key.value },
                )

            groups.first().value == 2 && groups.getOrNull(1)?.value == 2 ->
                HandScore(
                    HandRank.TWO_PAIR,
                    listOf(groups[0].key.value, groups[1].key.value, groups[2].key.value),
                )

            groups.first().value == 2 ->
                HandScore(
                    HandRank.ONE_PAIR,
                    listOf(groups[0].key.value) + groups.drop(1).map { it.key.value },
                )

            else ->
                HandScore(HandRank.HIGH_CARD, ranksDesc)
        }
    }

    /** Для колеса A-2-3-4-5 показываем карты как 5-4-3-2-A, остальные — по убыванию ранга. */
    private fun orderForDisplay(cards: List<Card>, score: HandScore): List<Card> {
        val isWheel = (score.rank == HandRank.STRAIGHT || score.rank == HandRank.STRAIGHT_FLUSH) &&
            score.tiebreakers.firstOrNull() == 5
        return if (isWheel) {
            cards.sortedByDescending { if (it.rank == Rank.ACE) 1 else it.rank.value }
        } else {
            cards.sortedByDescending { it.rank.value }
        }
    }

    private fun buildDescription(score: HandScore, cards: List<Card>): String {
        val line = cards.joinToString(", ") { it.shortLabel }
        val tiebreakers = score.tiebreakers

        fun label(index: Int): String {
            val value = tiebreakers[index]
            return Rank.entries.first { it.value == value }.shortLabel
        }

        fun suitName(): String = cards.first().suit.russianName

        return when (score.rank) {
            HandRank.ROYAL_FLUSH ->
                "Флеш-рояль (${suitName()}): $line."

            HandRank.STRAIGHT_FLUSH ->
                "Стрит-флеш (${suitName()}, старшая карта — ${label(0)}): $line."

            HandRank.FOUR_OF_A_KIND ->
                "Каре (${label(0)}), кикер — ${label(1)}: $line."

            HandRank.FULL_HOUSE ->
                "Фулл-хаус (${label(0)} + ${label(1)}): $line."

            HandRank.FLUSH ->
                "Флеш (${suitName()}, старшая карта — ${label(0)}): $line."

            HandRank.STRAIGHT ->
                "Стрит (старшая карта — ${label(0)}): $line."

            HandRank.THREE_OF_A_KIND ->
                "Тройка (${label(0)}), кикеры — ${label(1)}, ${label(2)}: $line."

            HandRank.TWO_PAIR ->
                "Две пары (${label(0)} и ${label(1)}), кикер — ${label(2)}: $line."

            HandRank.ONE_PAIR ->
                "Пара (${label(0)}), кикеры — ${label(1)}, ${label(2)}, ${label(3)}: $line."

            HandRank.HIGH_CARD ->
                "Старшая карта — ${label(0)}: $line."
        }
    }

    /** Индексы всех сочетаний по [k] элементов из [n] в лексикографическом порядке. */
    private fun combinationIndices(n: Int, k: Int): Sequence<IntArray> = sequence {
        val indices = IntArray(k) { it }
        while (true) {
            yield(indices.copyOf())

            var i = k - 1
            while (i >= 0 && indices[i] == n - k + i) {
                i--
            }
            if (i < 0) break

            indices[i]++
            for (j in i + 1 until k) {
                indices[j] = indices[j - 1] + 1
            }
        }
    }

    /**
     * Сравнимая оценка руки: сначала сила комбинации, затем тайбрейкеры
     * (ранги в порядке значимости). Чем больше [compareTo], тем сильнее рука.
     */
    private data class HandScore(
        val rank: HandRank,
        val tiebreakers: List<Int>,
    ) : Comparable<HandScore> {
        override fun compareTo(other: HandScore): Int {
            // В HandRank сильные комбинации идут первыми (меньший ordinal).
            val byRank = other.rank.ordinal.compareTo(rank.ordinal)
            if (byRank != 0) return byRank

            val length = maxOf(tiebreakers.size, other.tiebreakers.size)
            for (i in 0 until length) {
                val left = tiebreakers.getOrElse(i) { 0 }
                val right = other.tiebreakers.getOrElse(i) { 0 }
                if (left != right) return left.compareTo(right)
            }
            return 0
        }
    }
}

/** Удобная функция верхнего уровня: `evaluate(cards)`. */
fun evaluate(cards: List<Card>): HandResult = HandEvaluator.evaluate(cards)
