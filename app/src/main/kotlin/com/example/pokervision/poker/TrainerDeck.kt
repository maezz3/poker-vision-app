package com.example.pokervision.poker

import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.HandReference
import com.example.pokervision.model.HandResult
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import kotlin.random.Random

/** Одна раздача тренажёра: карты и заранее оценённая лучшая комбинация. */
data class TrainerDeal(
    val cards: List<Card>,
    val handResult: HandResult,
) {
    val correctRank: HandRank get() = handResult.rank
}

/**
 * Генератор раздач для тренажёра «Угадай комбинацию».
 *
 * Случайная рука из колоды почти никогда не даёт редкие комбинации (стрит, флеш, каре),
 * поэтому сначала строится базовая рука нужного типа (равновероятно из 10), затем она
 * случайно расширяется до 5–7 карт с проверкой, что лучшая комбинация не изменилась.
 */
object TrainerDeck {
    private val fullDeck: List<Card> = Suit.entries.flatMap { suit ->
        Rank.entries.map { rank -> Card(rank, suit) }
    }

    // Базовые окна стритов: колесо A-2-3-4-5 и все окна до 10-J-Q-K-A (последнее — флеш-рояль).
    private val straightWindows: List<List<Rank>> = buildList {
        add(listOf(Rank.ACE, Rank.TWO, Rank.THREE, Rank.FOUR, Rank.FIVE))
        for (low in 2..10) {
            add((low..low + 4).map { value -> Rank.entries.first { it.value == value } })
        }
    }
    private val nonRoyalStraightWindows: List<List<Rank>> = straightWindows.dropLast(1)

    /** Случайная раздача 5–7 карт; тип комбинации выбирается равновероятно. */
    fun deal(random: Random = Random.Default): TrainerDeal {
        val target = HandRank.entries[random.nextInt(HandRank.entries.size)]
        val cards = generateCards(target, random)
        return TrainerDeal(cards = cards, handResult = HandEvaluator.evaluate(cards))
    }

    /** Собирает руку из 5–7 карт, у которой лучшая комбинация ровно [target]. */
    internal fun generateCards(target: HandRank, random: Random): List<Card> {
        val base = generateBase(target, random)
        check(HandEvaluator.evaluate(base).rank == target) {
            "Базовая рука для $target неожиданно оценена как ${HandEvaluator.evaluate(base).rank}"
        }

        val extraCount = when (random.nextInt(100)) {
            in 0..54 -> 0
            in 55..84 -> 1
            else -> 2
        }
        val cards = base.toMutableList()
        repeat(extraCount) {
            val remaining = fullDeck.filterNot { it in cards }.shuffled(random)
            val extra = remaining.firstOrNull { candidate ->
                HandEvaluator.evaluate(cards + candidate).rank == target
            }
            if (extra != null) cards.add(extra)
        }
        return cards.shuffled(random)
    }

    private fun generateBase(target: HandRank, random: Random): List<Card> = when (target) {
        HandRank.ROYAL_FLUSH -> {
            val suit = Suit.entries.random(random)
            listOf(Rank.TEN, Rank.JACK, Rank.QUEEN, Rank.KING, Rank.ACE).map { Card(it, suit) }
        }

        HandRank.STRAIGHT_FLUSH -> buildUntilValid(target, random) { r ->
            val suit = Suit.entries.random(r)
            nonRoyalStraightWindows.random(r).map { Card(it, suit) }
        }

        HandRank.FOUR_OF_A_KIND -> buildUntilValid(target, random) { r ->
            val quadRank = Rank.entries.random(r)
            val kickerRank = Rank.entries.filterNot { it == quadRank }.random(r)
            Suit.entries.map { Card(quadRank, it) } + Card(kickerRank, Suit.entries.random(r))
        }

        HandRank.FULL_HOUSE -> buildUntilValid(target, random) { r ->
            val ranks = Rank.entries.shuffled(r)
            randomCardsOfRank(ranks[0], 3, r) + randomCardsOfRank(ranks[1], 2, r)
        }

        HandRank.FLUSH -> buildUntilValid(target, random) { r ->
            val suit = Suit.entries.random(r)
            Rank.entries.shuffled(r).take(5).map { Card(it, suit) }
        }

        HandRank.STRAIGHT -> buildUntilValid(target, random) { r ->
            straightWindows.random(r).map { Card(it, Suit.entries.random(r)) }
        }

        HandRank.THREE_OF_A_KIND -> buildUntilValid(target, random) { r ->
            val ranks = Rank.entries.shuffled(r)
            randomCardsOfRank(ranks[0], 3, r) +
                ranks.drop(1).take(2).map { Card(it, Suit.entries.random(r)) }
        }

        HandRank.TWO_PAIR -> buildUntilValid(target, random) { r ->
            val ranks = Rank.entries.shuffled(r)
            randomCardsOfRank(ranks[0], 2, r) +
                randomCardsOfRank(ranks[1], 2, r) +
                Card(ranks[2], Suit.entries.random(r))
        }

        HandRank.ONE_PAIR -> buildUntilValid(target, random) { r ->
            val ranks = Rank.entries.shuffled(r)
            randomCardsOfRank(ranks[0], 2, r) +
                ranks.drop(1).take(3).map { Card(it, Suit.entries.random(r)) }
        }

        HandRank.HIGH_CARD -> buildUntilValid(target, random) { r ->
            val ranks = Rank.entries.shuffled(r).take(5)
            ranks.map { Card(it, Suit.entries.random(r)) }
        }
    }

    private inline fun buildUntilValid(
        target: HandRank,
        random: Random,
        build: (Random) -> List<Card>,
    ): List<Card> {
        repeat(MAX_BASE_ATTEMPTS) {
            val cards = build(random)
            if (cards.distinct().size == cards.size &&
                HandEvaluator.evaluate(cards).rank == target
            ) {
                return cards
            }
        }
        // Практически недостижимо, но оставляем детерминированный пример из справочника.
        return HandReference.first { it.rank == target }.example
    }

    private fun randomCardsOfRank(rank: Rank, count: Int, random: Random): List<Card> =
        Suit.entries.shuffled(random).take(count).map { Card(rank, it) }

    private const val MAX_BASE_ATTEMPTS = 200
}
