package com.example.pokervision.poker

import com.example.pokervision.model.Card
import com.example.pokervision.model.HandResult
import com.example.pokervision.model.StandardDeck
import kotlin.random.Random

/** Исход раздачи «Кто выиграл?»: победил первый игрок, второй или ничья. */
enum class Winner { FIRST, SECOND, TIE }

/**
 * Раздача «Кто выиграл?»: 5 общих карт стола и по 2 закрытые карты у двух игроков.
 * Каждая рука — 7 карт (стол + пара игрока), сравниваются с учётом всех тайбрейкеров.
 */
data class WinnerDeal(
    val board: List<Card>,
    val firstHand: List<Card>,
    val secondHand: List<Card>,
    val firstResult: HandResult,
    val secondResult: HandResult,
    val winner: Winner,
)

/** Генератор случайных раздач «Кто выиграл?» из полной колоды 52 карт. */
object WinnerDeck {
    private const val BOARD_SIZE = 5
    private const val HOLE_SIZE = 2

    /** Случайная раздача: 5 карт стола + по 2 карты игрокам. */
    fun deal(random: Random = Random.Default): WinnerDeal {
        val deck = StandardDeck.shuffled(random)
        return resolve(
            board = deck.subList(0, BOARD_SIZE),
            firstHand = deck.subList(BOARD_SIZE, BOARD_SIZE + HOLE_SIZE),
            secondHand = deck.subList(BOARD_SIZE + HOLE_SIZE, BOARD_SIZE + HOLE_SIZE * 2),
        )
    }

    /** Собирает раздачу из заданных карт и определяет победителя (удобно для тестов). */
    internal fun resolve(
        board: List<Card>,
        firstHand: List<Card>,
        secondHand: List<Card>,
    ): WinnerDeal {
        require(board.size == BOARD_SIZE) { "На столе должно быть ровно $BOARD_SIZE карт" }
        require(firstHand.size == HOLE_SIZE && secondHand.size == HOLE_SIZE) {
            "У каждого игрока должно быть по $HOLE_SIZE карты"
        }
        val allCards = board + firstHand + secondHand
        require(allCards.distinct().size == allCards.size) {
            "В раздаче есть повторяющиеся карты"
        }

        val firstCards = board + firstHand
        val secondCards = board + secondHand
        val firstResult = HandEvaluator.evaluate(firstCards)
        val secondResult = HandEvaluator.evaluate(secondCards)
        val comparison = HandEvaluator.compare(firstCards, secondCards)
        val winner = when {
            comparison > 0 -> Winner.FIRST
            comparison < 0 -> Winner.SECOND
            else -> Winner.TIE
        }
        return WinnerDeal(
            board = board,
            firstHand = firstHand,
            secondHand = secondHand,
            firstResult = firstResult,
            secondResult = secondResult,
            winner = winner,
        )
    }
}
