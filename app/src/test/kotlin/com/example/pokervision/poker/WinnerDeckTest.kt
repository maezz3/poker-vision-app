package com.example.pokervision.poker

import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** JUnit4-тесты генератора раздач «Кто выиграл?»: 5 карт стола + две руки по 2 карты. */
class WinnerDeckTest {

    private fun card(rank: Rank, suit: Suit) = Card(rank, suit)

    @Test
    fun deal_givesNineDistinctCardsAndConsistentResults() {
        repeat(50) { seed ->
            val deal = WinnerDeck.deal(Random(seed))
            val all = deal.board + deal.firstHand + deal.secondHand

            assertEquals(9, all.size)
            assertEquals(9, all.distinct().size)
            assertEquals(5, deal.board.size)
            assertEquals(2, deal.firstHand.size)
            assertEquals(2, deal.secondHand.size)
            assertEquals(HandEvaluator.evaluate(deal.board + deal.firstHand), deal.firstResult)
            assertEquals(HandEvaluator.evaluate(deal.board + deal.secondHand), deal.secondResult)

            val comparison = HandEvaluator.compare(
                deal.board + deal.firstHand,
                deal.board + deal.secondHand,
            )
            val expectedWinner = when {
                comparison > 0 -> Winner.FIRST
                comparison < 0 -> Winner.SECOND
                else -> Winner.TIE
            }
            assertEquals(expectedWinner, deal.winner)
        }
    }

    @Test
    fun randomDeals_includeBothWinners() {
        val winners = (0 until 100).map { seed -> WinnerDeck.deal(Random(seed)).winner }.toSet()

        assertTrue(Winner.FIRST in winners)
        assertTrue(Winner.SECOND in winners)
    }

    @Test
    fun resolve_boardRoyalFlush_isTie() {
        val deal = WinnerDeck.resolve(
            board = listOf(
                card(Rank.TEN, Suit.SPADES),
                card(Rank.JACK, Suit.SPADES),
                card(Rank.QUEEN, Suit.SPADES),
                card(Rank.KING, Suit.SPADES),
                card(Rank.ACE, Suit.SPADES),
            ),
            firstHand = listOf(card(Rank.TWO, Suit.CLUBS), card(Rank.THREE, Suit.DIAMONDS)),
            secondHand = listOf(card(Rank.FOUR, Suit.HEARTS), card(Rank.FIVE, Suit.CLUBS)),
        )

        assertEquals(Winner.TIE, deal.winner)
        assertEquals(HandRank.ROYAL_FLUSH, deal.firstResult.rank)
        assertEquals(HandRank.ROYAL_FLUSH, deal.secondResult.rank)
    }

    @Test
    fun resolve_pairOfAcesBeatsPairOfKings() {
        val deal = WinnerDeck.resolve(
            board = listOf(
                card(Rank.TWO, Suit.CLUBS),
                card(Rank.SEVEN, Suit.DIAMONDS),
                card(Rank.NINE, Suit.HEARTS),
                card(Rank.JACK, Suit.SPADES),
                card(Rank.FOUR, Suit.CLUBS),
            ),
            firstHand = listOf(card(Rank.ACE, Suit.HEARTS), card(Rank.ACE, Suit.DIAMONDS)),
            secondHand = listOf(card(Rank.KING, Suit.HEARTS), card(Rank.KING, Suit.DIAMONDS)),
        )

        assertEquals(Winner.FIRST, deal.winner)
        assertEquals(HandRank.ONE_PAIR, deal.firstResult.rank)
        assertEquals(HandRank.ONE_PAIR, deal.secondResult.rank)
    }

    @Test
    fun resolve_kickerDecidesHighCard() {
        val deal = WinnerDeck.resolve(
            board = listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.DIAMONDS),
                card(Rank.QUEEN, Suit.CLUBS),
                card(Rank.JACK, Suit.HEARTS),
                card(Rank.TWO, Suit.SPADES),
            ),
            firstHand = listOf(card(Rank.THREE, Suit.CLUBS), card(Rank.FOUR, Suit.DIAMONDS)),
            secondHand = listOf(card(Rank.THREE, Suit.HEARTS), card(Rank.FIVE, Suit.CLUBS)),
        )

        assertEquals(Winner.SECOND, deal.winner)
        assertEquals(HandRank.HIGH_CARD, deal.firstResult.rank)
        assertEquals(HandRank.HIGH_CARD, deal.secondResult.rank)
    }
}
