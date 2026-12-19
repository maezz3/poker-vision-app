package com.example.pokervision.poker

import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.HandResult
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JUnit4-тесты логики покера: все 10 комбинаций, 5/6/7 карт, кикеры,
 * туз в стрите (A-2-3-4-5 и 10-J-Q-K-A), флеш-рояль, дубликаты и границы.
 */
class HandEvaluatorTest {

    private fun card(rank: Rank, suit: Suit) = Card(rank, suit)

    private fun assertBestFive(result: HandResult, vararg expected: Card) {
        assertEquals("В лучшей комбинации должно быть ровно 5 карт", 5, result.bestFive.size)
        assertEquals("Неверный набор лучших пяти карт", expected.toSet(), result.bestFive.toSet())
    }

    private fun assertDescriptionContains(result: HandResult, vararg parts: String) {
        assertTrue("Пустое описание", result.description.isNotBlank())
        for (part in parts) {
            assertTrue(
                "Ожидалось «$part» в описании: ${result.description}",
                result.description.contains(part),
            )
        }
    }

    // ---------- Флеш-рояль ----------

    @Test
    fun royalFlush_fiveCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.SPADES),
                card(Rank.QUEEN, Suit.SPADES),
                card(Rank.JACK, Suit.SPADES),
                card(Rank.TEN, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.ROYAL_FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.SPADES),
            card(Rank.KING, Suit.SPADES),
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.JACK, Suit.SPADES),
            card(Rank.TEN, Suit.SPADES),
        )
        assertDescriptionContains(result, "Флеш-рояль", "пики", "A♠")
    }

    @Test
    fun royalFlush_inSevenCards_beatsTripsOfAces() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.TEN, Suit.SPADES),
                card(Rank.JACK, Suit.SPADES),
                card(Rank.QUEEN, Suit.SPADES),
                card(Rank.KING, Suit.SPADES),
                card(Rank.ACE, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.ACE, Suit.DIAMONDS),
            ),
        )

        assertEquals(HandRank.ROYAL_FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.TEN, Suit.SPADES),
            card(Rank.JACK, Suit.SPADES),
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.KING, Suit.SPADES),
            card(Rank.ACE, Suit.SPADES),
        )
    }

    // ---------- Стрит-флеш ----------

    @Test
    fun straightFlush_nineHigh_fromSevenCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.FIVE, Suit.DIAMONDS),
                card(Rank.SIX, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.DIAMONDS),
                card(Rank.EIGHT, Suit.DIAMONDS),
                card(Rank.NINE, Suit.DIAMONDS),
                card(Rank.ACE, Suit.CLUBS),
                card(Rank.KING, Suit.HEARTS),
            ),
        )

        assertEquals(HandRank.STRAIGHT_FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.FIVE, Suit.DIAMONDS),
            card(Rank.SIX, Suit.DIAMONDS),
            card(Rank.SEVEN, Suit.DIAMONDS),
            card(Rank.EIGHT, Suit.DIAMONDS),
            card(Rank.NINE, Suit.DIAMONDS),
        )
        assertDescriptionContains(result, "Стрит-флеш", "бубны", "старшая карта — 9")
    }

    @Test
    fun straightFlush_sevenCards_picksHighestStraightFlush() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.FIVE, Suit.SPADES),
                card(Rank.SIX, Suit.SPADES),
                card(Rank.SEVEN, Suit.SPADES),
                card(Rank.EIGHT, Suit.SPADES),
                card(Rank.NINE, Suit.SPADES),
                card(Rank.TEN, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
            ),
        )

        // Доступны стрит-флеши 5-9 и 6-10; выбирается старший 6-10.
        assertEquals(HandRank.STRAIGHT_FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.SIX, Suit.SPADES),
            card(Rank.SEVEN, Suit.SPADES),
            card(Rank.EIGHT, Suit.SPADES),
            card(Rank.NINE, Suit.SPADES),
            card(Rank.TEN, Suit.SPADES),
        )
        assertDescriptionContains(result, "старшая карта — 10")
    }

    @Test
    fun wheelStraightFlush_isStraightFlushNotRoyal() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.CLUBS),
                card(Rank.TWO, Suit.CLUBS),
                card(Rank.THREE, Suit.CLUBS),
                card(Rank.FOUR, Suit.CLUBS),
                card(Rank.FIVE, Suit.CLUBS),
            ),
        )

        assertEquals(HandRank.STRAIGHT_FLUSH, result.rank)
        // Для колеса карты показываются в порядке 5-4-3-2-A.
        assertEquals(
            listOf(
                card(Rank.FIVE, Suit.CLUBS),
                card(Rank.FOUR, Suit.CLUBS),
                card(Rank.THREE, Suit.CLUBS),
                card(Rank.TWO, Suit.CLUBS),
                card(Rank.ACE, Suit.CLUBS),
            ),
            result.bestFive,
        )
        assertDescriptionContains(result, "Стрит-флеш", "трефы", "старшая карта — 5")
        assertFalse(result.description.contains("Флеш-рояль"))
    }

    @Test
    fun straightFlush_sevenHearts_picksSevenHighNotWheel() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.HEARTS),
                card(Rank.FOUR, Suit.HEARTS),
                card(Rank.FIVE, Suit.HEARTS),
                card(Rank.SIX, Suit.HEARTS),
                card(Rank.SEVEN, Suit.HEARTS),
            ),
        )

        assertEquals(HandRank.STRAIGHT_FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.THREE, Suit.HEARTS),
            card(Rank.FOUR, Suit.HEARTS),
            card(Rank.FIVE, Suit.HEARTS),
            card(Rank.SIX, Suit.HEARTS),
            card(Rank.SEVEN, Suit.HEARTS),
        )
        assertDescriptionContains(result, "старшая карта — 7")
    }

    // ---------- Каре ----------

    @Test
    fun fourOfAKind_fiveCards_withKicker() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.SEVEN, Suit.SPADES),
                card(Rank.SEVEN, Suit.HEARTS),
                card(Rank.SEVEN, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS),
                card(Rank.ACE, Suit.HEARTS),
            ),
        )

        assertEquals(HandRank.FOUR_OF_A_KIND, result.rank)
        assertBestFive(
            result,
            card(Rank.SEVEN, Suit.SPADES),
            card(Rank.SEVEN, Suit.HEARTS),
            card(Rank.SEVEN, Suit.DIAMONDS),
            card(Rank.SEVEN, Suit.CLUBS),
            card(Rank.ACE, Suit.HEARTS),
        )
        assertDescriptionContains(result, "Каре (7)", "кикер — A")
    }

    @Test
    fun fourOfAKind_sevenCards_picksHighestKicker() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.ACE, Suit.DIAMONDS),
                card(Rank.ACE, Suit.CLUBS),
                card(Rank.KING, Suit.SPADES),
                card(Rank.QUEEN, Suit.DIAMONDS),
                card(Rank.TWO, Suit.CLUBS),
            ),
        )

        assertEquals(HandRank.FOUR_OF_A_KIND, result.rank)
        // Из K, Q, 2 кикером становится король.
        assertBestFive(
            result,
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.ACE, Suit.DIAMONDS),
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.KING, Suit.SPADES),
        )
        assertDescriptionContains(result, "Каре (A)", "кикер — K")
    }

    @Test
    fun fourOfAKind_beatsFullHouse_inSevenCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.TWO, Suit.SPADES),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.TWO, Suit.DIAMONDS),
                card(Rank.TWO, Suit.CLUBS),
                card(Rank.KING, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.ACE, Suit.DIAMONDS),
            ),
        )

        // Есть и каре 2, и фулл-хаус 222-KK; каре старше, кикер — туз.
        assertEquals(HandRank.FOUR_OF_A_KIND, result.rank)
        assertBestFive(
            result,
            card(Rank.TWO, Suit.SPADES),
            card(Rank.TWO, Suit.HEARTS),
            card(Rank.TWO, Suit.DIAMONDS),
            card(Rank.TWO, Suit.CLUBS),
            card(Rank.ACE, Suit.DIAMONDS),
        )
    }

    // ---------- Фулл-хаус ----------

    @Test
    fun fullHouse_fiveCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.ACE, Suit.DIAMONDS),
                card(Rank.KING, Suit.CLUBS),
                card(Rank.KING, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.FULL_HOUSE, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.ACE, Suit.DIAMONDS),
            card(Rank.KING, Suit.CLUBS),
            card(Rank.KING, Suit.SPADES),
        )
        assertDescriptionContains(result, "Фулл-хаус (A + K)")
    }

    @Test
    fun fullHouse_sevenCards_twoTrips_picksHigherTrip() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.ACE, Suit.DIAMONDS),
                card(Rank.KING, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.KING, Suit.DIAMONDS),
                card(Rank.TWO, Suit.CLUBS),
            ),
        )

        // Возможны AAA+KK и KKK+AA; выбирается фулл-хаус с тройкой тузов.
        assertEquals(HandRank.FULL_HOUSE, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.ACE, Suit.DIAMONDS),
            card(Rank.KING, Suit.SPADES),
            card(Rank.KING, Suit.HEARTS),
        )
    }

    @Test
    fun fullHouse_sevenCards_picksHigherPair() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.KING, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.KING, Suit.DIAMONDS),
                card(Rank.ACE, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.TWO, Suit.CLUBS),
                card(Rank.TWO, Suit.DIAMONDS),
            ),
        )

        // Из пар A и 2 выбирается старшая пара — тузы.
        assertEquals(HandRank.FULL_HOUSE, result.rank)
        assertBestFive(
            result,
            card(Rank.KING, Suit.SPADES),
            card(Rank.KING, Suit.HEARTS),
            card(Rank.KING, Suit.DIAMONDS),
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
        )
    }

    // ---------- Флеш ----------

    @Test
    fun flush_fiveCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.JACK, Suit.HEARTS),
                card(Rank.EIGHT, Suit.HEARTS),
                card(Rank.FOUR, Suit.HEARTS),
                card(Rank.TWO, Suit.HEARTS),
            ),
        )

        assertEquals(HandRank.FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.JACK, Suit.HEARTS),
            card(Rank.EIGHT, Suit.HEARTS),
            card(Rank.FOUR, Suit.HEARTS),
            card(Rank.TWO, Suit.HEARTS),
        )
        assertDescriptionContains(result, "Флеш", "черви", "старшая карта — A")
    }

    @Test
    fun flush_sevenCards_picksTopFiveOfSixSuitedCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.JACK, Suit.HEARTS),
                card(Rank.NINE, Suit.HEARTS),
                card(Rank.SEVEN, Suit.HEARTS),
                card(Rank.FOUR, Suit.HEARTS),
                card(Rank.TWO, Suit.CLUBS),
            ),
        )

        assertEquals(HandRank.FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.KING, Suit.HEARTS),
            card(Rank.JACK, Suit.HEARTS),
            card(Rank.NINE, Suit.HEARTS),
            card(Rank.SEVEN, Suit.HEARTS),
        )
    }

    @Test
    fun flush_beatsStraight_inSevenCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.HEARTS),
                card(Rank.FOUR, Suit.HEARTS),
                card(Rank.EIGHT, Suit.HEARTS),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.FIVE, Suit.CLUBS),
                card(Rank.SIX, Suit.DIAMONDS),
            ),
        )

        // Есть стрит 2-6 и флеш до короля; флеш старше стрита.
        assertEquals(HandRank.FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.KING, Suit.HEARTS),
            card(Rank.EIGHT, Suit.HEARTS),
            card(Rank.FOUR, Suit.HEARTS),
            card(Rank.THREE, Suit.HEARTS),
            card(Rank.TWO, Suit.HEARTS),
        )
        assertDescriptionContains(result, "старшая карта — K")
    }

    // ---------- Стрит ----------

    @Test
    fun straight_nineHigh() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.NINE, Suit.SPADES),
                card(Rank.EIGHT, Suit.HEARTS),
                card(Rank.SEVEN, Suit.DIAMONDS),
                card(Rank.SIX, Suit.CLUBS),
                card(Rank.FIVE, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.STRAIGHT, result.rank)
        assertBestFive(
            result,
            card(Rank.NINE, Suit.SPADES),
            card(Rank.EIGHT, Suit.HEARTS),
            card(Rank.SEVEN, Suit.DIAMONDS),
            card(Rank.SIX, Suit.CLUBS),
            card(Rank.FIVE, Suit.SPADES),
        )
        assertDescriptionContains(result, "Стрит", "старшая карта — 9")
    }

    @Test
    fun straight_sevenCards_picksHighestStraight() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.FOUR, Suit.SPADES),
                card(Rank.FIVE, Suit.HEARTS),
                card(Rank.SIX, Suit.DIAMONDS),
                card(Rank.SEVEN, Suit.CLUBS),
                card(Rank.EIGHT, Suit.SPADES),
                card(Rank.NINE, Suit.HEARTS),
                card(Rank.KING, Suit.CLUBS),
            ),
        )

        // Возможны стриты 4-8 и 5-9; выбирается 9-хай.
        assertEquals(HandRank.STRAIGHT, result.rank)
        assertBestFive(
            result,
            card(Rank.FIVE, Suit.HEARTS),
            card(Rank.SIX, Suit.DIAMONDS),
            card(Rank.SEVEN, Suit.CLUBS),
            card(Rank.EIGHT, Suit.SPADES),
            card(Rank.NINE, Suit.HEARTS),
        )
        assertDescriptionContains(result, "старшая карта — 9")
    }

    @Test
    fun wheelStraight_acePlaysLow() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.FOUR, Suit.CLUBS),
                card(Rank.FIVE, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.STRAIGHT, result.rank)
        // Туз участвует как младшая карта, поэтому порядок 5-4-3-2-A.
        assertEquals(
            listOf(
                card(Rank.FIVE, Suit.SPADES),
                card(Rank.FOUR, Suit.CLUBS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.ACE, Suit.SPADES),
            ),
            result.bestFive,
        )
        assertDescriptionContains(result, "старшая карта — 5")
    }

    @Test
    fun wheelStraight_sevenCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.FOUR, Suit.CLUBS),
                card(Rank.FIVE, Suit.SPADES),
                card(Rank.NINE, Suit.HEARTS),
                card(Rank.KING, Suit.CLUBS),
            ),
        )

        assertEquals(HandRank.STRAIGHT, result.rank)
        assertBestFive(
            result,
            card(Rank.FIVE, Suit.SPADES),
            card(Rank.FOUR, Suit.CLUBS),
            card(Rank.THREE, Suit.DIAMONDS),
            card(Rank.TWO, Suit.HEARTS),
            card(Rank.ACE, Suit.SPADES),
        )
        assertDescriptionContains(result, "старшая карта — 5")
    }

    @Test
    fun sixHighStraight_beatsWheel_inSevenCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
                card(Rank.FOUR, Suit.CLUBS),
                card(Rank.FIVE, Suit.SPADES),
                card(Rank.SIX, Suit.CLUBS),
                card(Rank.KING, Suit.DIAMONDS),
            ),
        )

        // Есть колесо (5-хай) и стрит 2-6 (6-хай); выбирается 6-хай.
        assertEquals(HandRank.STRAIGHT, result.rank)
        assertBestFive(
            result,
            card(Rank.SIX, Suit.CLUBS),
            card(Rank.FIVE, Suit.SPADES),
            card(Rank.FOUR, Suit.CLUBS),
            card(Rank.THREE, Suit.DIAMONDS),
            card(Rank.TWO, Suit.HEARTS),
        )
        assertDescriptionContains(result, "старшая карта — 6")
    }

    @Test
    fun broadwayStraight_tenToAce() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.TEN, Suit.CLUBS),
                card(Rank.JACK, Suit.HEARTS),
                card(Rank.QUEEN, Suit.DIAMONDS),
                card(Rank.KING, Suit.SPADES),
                card(Rank.ACE, Suit.CLUBS),
            ),
        )

        assertEquals(HandRank.STRAIGHT, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.KING, Suit.SPADES),
            card(Rank.QUEEN, Suit.DIAMONDS),
            card(Rank.JACK, Suit.HEARTS),
            card(Rank.TEN, Suit.CLUBS),
        )
        assertDescriptionContains(result, "Стрит", "старшая карта — A")
    }

    // ---------- Тройка ----------

    @Test
    fun threeOfAKind_fiveCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.SEVEN, Suit.SPADES),
                card(Rank.SEVEN, Suit.HEARTS),
                card(Rank.SEVEN, Suit.DIAMONDS),
                card(Rank.ACE, Suit.CLUBS),
                card(Rank.KING, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.THREE_OF_A_KIND, result.rank)
        assertBestFive(
            result,
            card(Rank.SEVEN, Suit.SPADES),
            card(Rank.SEVEN, Suit.HEARTS),
            card(Rank.SEVEN, Suit.DIAMONDS),
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.KING, Suit.SPADES),
        )
        assertDescriptionContains(result, "Тройка (7)", "кикеры — A, K")
    }

    @Test
    fun threeOfAKind_sevenCards_picksTopKickers() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.SEVEN, Suit.SPADES),
                card(Rank.SEVEN, Suit.HEARTS),
                card(Rank.SEVEN, Suit.DIAMONDS),
                card(Rank.ACE, Suit.CLUBS),
                card(Rank.KING, Suit.SPADES),
                card(Rank.TWO, Suit.HEARTS),
                card(Rank.THREE, Suit.DIAMONDS),
            ),
        )

        assertEquals(HandRank.THREE_OF_A_KIND, result.rank)
        assertBestFive(
            result,
            card(Rank.SEVEN, Suit.SPADES),
            card(Rank.SEVEN, Suit.HEARTS),
            card(Rank.SEVEN, Suit.DIAMONDS),
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.KING, Suit.SPADES),
        )
    }

    // ---------- Две пары ----------

    @Test
    fun twoPair_fiveCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.KING, Suit.CLUBS),
                card(Rank.KING, Suit.SPADES),
                card(Rank.QUEEN, Suit.DIAMONDS),
            ),
        )

        assertEquals(HandRank.TWO_PAIR, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.KING, Suit.CLUBS),
            card(Rank.KING, Suit.SPADES),
            card(Rank.QUEEN, Suit.DIAMONDS),
        )
        assertDescriptionContains(result, "Две пары (A и K)", "кикер — Q")
    }

    @Test
    fun twoPair_sevenCards_threePairs_picksBestPairsAndKicker() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.ACE, Suit.HEARTS),
                card(Rank.KING, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.QUEEN, Suit.SPADES),
                card(Rank.QUEEN, Suit.HEARTS),
                card(Rank.TWO, Suit.CLUBS),
            ),
        )

        // Три пары: A, K, Q. Играют A и K, кикер — дама; двойка не входит.
        assertEquals(HandRank.TWO_PAIR, result.rank)
        assertEquals(
            listOf(Rank.ACE, Rank.ACE, Rank.KING, Rank.KING, Rank.QUEEN),
            result.bestFive.map { it.rank },
        )
        assertFalse(result.bestFive.contains(card(Rank.TWO, Suit.CLUBS)))
        assertDescriptionContains(result, "Две пары (A и K)", "кикер — Q")
    }

    // ---------- Пара ----------

    @Test
    fun onePair_fiveCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.EIGHT, Suit.SPADES),
                card(Rank.EIGHT, Suit.HEARTS),
                card(Rank.ACE, Suit.CLUBS),
                card(Rank.KING, Suit.DIAMONDS),
                card(Rank.QUEEN, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.ONE_PAIR, result.rank)
        assertBestFive(
            result,
            card(Rank.EIGHT, Suit.SPADES),
            card(Rank.EIGHT, Suit.HEARTS),
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.KING, Suit.DIAMONDS),
            card(Rank.QUEEN, Suit.SPADES),
        )
        assertDescriptionContains(result, "Пара (8)", "кикеры — A, K, Q")
    }

    @Test
    fun onePair_sevenCards_picksTopThreeKickers() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.EIGHT, Suit.SPADES),
                card(Rank.EIGHT, Suit.HEARTS),
                card(Rank.ACE, Suit.CLUBS),
                card(Rank.KING, Suit.DIAMONDS),
                card(Rank.QUEEN, Suit.SPADES),
                card(Rank.JACK, Suit.HEARTS),
                card(Rank.TWO, Suit.CLUBS),
            ),
        )

        assertEquals(HandRank.ONE_PAIR, result.rank)
        assertBestFive(
            result,
            card(Rank.EIGHT, Suit.SPADES),
            card(Rank.EIGHT, Suit.HEARTS),
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.KING, Suit.DIAMONDS),
            card(Rank.QUEEN, Suit.SPADES),
        )
    }

    // ---------- Старшая карта ----------

    @Test
    fun highCard_fiveCards() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.JACK, Suit.DIAMONDS),
                card(Rank.NINE, Suit.CLUBS),
                card(Rank.SEVEN, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.HIGH_CARD, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.SPADES),
            card(Rank.KING, Suit.HEARTS),
            card(Rank.JACK, Suit.DIAMONDS),
            card(Rank.NINE, Suit.CLUBS),
            card(Rank.SEVEN, Suit.SPADES),
        )
        assertDescriptionContains(result, "Старшая карта — A")
    }

    @Test
    fun highCard_sevenCards_picksTopFive() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.ACE, Suit.SPADES),
                card(Rank.KING, Suit.HEARTS),
                card(Rank.JACK, Suit.DIAMONDS),
                card(Rank.NINE, Suit.CLUBS),
                card(Rank.SEVEN, Suit.SPADES),
                card(Rank.FIVE, Suit.HEARTS),
                card(Rank.TWO, Suit.CLUBS),
            ),
        )

        assertEquals(HandRank.HIGH_CARD, result.rank)
        assertBestFive(
            result,
            card(Rank.ACE, Suit.SPADES),
            card(Rank.KING, Suit.HEARTS),
            card(Rank.JACK, Suit.DIAMONDS),
            card(Rank.NINE, Suit.CLUBS),
            card(Rank.SEVEN, Suit.SPADES),
        )
    }

    // ---------- Шесть карт, дубликаты и границы ----------

    @Test
    fun sixCards_straightFlush() {
        val result = HandEvaluator.evaluate(
            listOf(
                card(Rank.THREE, Suit.HEARTS),
                card(Rank.FOUR, Suit.HEARTS),
                card(Rank.FIVE, Suit.HEARTS),
                card(Rank.SIX, Suit.HEARTS),
                card(Rank.SEVEN, Suit.HEARTS),
                card(Rank.ACE, Suit.SPADES),
            ),
        )

        assertEquals(HandRank.STRAIGHT_FLUSH, result.rank)
        assertBestFive(
            result,
            card(Rank.THREE, Suit.HEARTS),
            card(Rank.FOUR, Suit.HEARTS),
            card(Rank.FIVE, Suit.HEARTS),
            card(Rank.SIX, Suit.HEARTS),
            card(Rank.SEVEN, Suit.HEARTS),
        )
    }

    @Test
    fun duplicateExactCard_throwsIllegalArgumentException() {
        val cards = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.SPADES),
            card(Rank.KING, Suit.CLUBS),
            card(Rank.KING, Suit.HEARTS),
            card(Rank.QUEEN, Suit.DIAMONDS),
        )

        assertThrows(IllegalArgumentException::class.java) {
            HandEvaluator.evaluate(cards)
        }
    }

    @Test
    fun sameRankDifferentSuits_isNotDuplicate() {
        val cards = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.KING, Suit.CLUBS),
            card(Rank.KING, Suit.DIAMONDS),
            card(Rank.QUEEN, Suit.SPADES),
        )

        val result = HandEvaluator.evaluate(cards)

        assertEquals(HandRank.TWO_PAIR, result.rank)
        assertBestFive(result, *cards.toTypedArray())
    }

    @Test
    fun fewerThanFiveCards_throwsIllegalArgumentException() {
        val cards = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.KING, Suit.SPADES),
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.JACK, Suit.SPADES),
        )

        assertThrows(IllegalArgumentException::class.java) {
            HandEvaluator.evaluate(cards)
        }
    }

    @Test
    fun moreThanSevenCards_throwsIllegalArgumentException() {
        val cards = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.KING, Suit.SPADES),
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.JACK, Suit.SPADES),
            card(Rank.TEN, Suit.SPADES),
            card(Rank.NINE, Suit.SPADES),
            card(Rank.EIGHT, Suit.SPADES),
            card(Rank.SEVEN, Suit.SPADES),
        )

        assertThrows(IllegalArgumentException::class.java) {
            HandEvaluator.evaluate(cards)
        }
    }

    @Test
    fun topLevelEvaluate_delegatesToObject() {
        val cards = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.KING, Suit.CLUBS),
            card(Rank.KING, Suit.DIAMONDS),
            card(Rank.QUEEN, Suit.SPADES),
        )

        val result = evaluate(cards)

        assertEquals(HandRank.TWO_PAIR, result.rank)
        assertEquals(5, result.bestFive.size)
    }

    // ---------- Сравнение рук («Кто выиграл?») ----------

    @Test
    fun compare_pairHigherKickerWins() {
        val first = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.KING, Suit.CLUBS),
            card(Rank.SEVEN, Suit.DIAMONDS),
            card(Rank.TWO, Suit.CLUBS),
        )
        val second = listOf(
            card(Rank.ACE, Suit.DIAMONDS),
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.SEVEN, Suit.HEARTS),
            card(Rank.TWO, Suit.DIAMONDS),
        )

        assertTrue(HandEvaluator.compare(first, second) > 0)
        assertTrue(HandEvaluator.compare(second, first) < 0)
        assertEquals(0, HandEvaluator.compare(first, first))
    }

    @Test
    fun compare_sameBoardTie() {
        val board = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.KING, Suit.SPADES),
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.JACK, Suit.SPADES),
            card(Rank.TEN, Suit.SPADES),
        )
        val first = board + listOf(
            card(Rank.TWO, Suit.CLUBS),
            card(Rank.THREE, Suit.DIAMONDS),
        )
        val second = board + listOf(
            card(Rank.FOUR, Suit.HEARTS),
            card(Rank.FIVE, Suit.CLUBS),
        )

        assertEquals(0, HandEvaluator.compare(first, second))
    }

    @Test
    fun compare_fullHouseHigherTripsWins() {
        val first = listOf(
            card(Rank.KING, Suit.SPADES),
            card(Rank.KING, Suit.HEARTS),
            card(Rank.KING, Suit.DIAMONDS),
            card(Rank.SEVEN, Suit.CLUBS),
            card(Rank.SEVEN, Suit.DIAMONDS),
        )
        val second = listOf(
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.QUEEN, Suit.HEARTS),
            card(Rank.QUEEN, Suit.DIAMONDS),
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.ACE, Suit.DIAMONDS),
        )

        assertTrue(HandEvaluator.compare(first, second) > 0)
    }

    @Test
    fun compare_wheelLosesToSixHighStraight() {
        val wheel = listOf(
            card(Rank.ACE, Suit.SPADES),
            card(Rank.TWO, Suit.HEARTS),
            card(Rank.THREE, Suit.DIAMONDS),
            card(Rank.FOUR, Suit.CLUBS),
            card(Rank.FIVE, Suit.SPADES),
        )
        val sixHigh = listOf(
            card(Rank.TWO, Suit.CLUBS),
            card(Rank.THREE, Suit.SPADES),
            card(Rank.FOUR, Suit.HEARTS),
            card(Rank.FIVE, Suit.DIAMONDS),
            card(Rank.SIX, Suit.CLUBS),
        )

        assertTrue(HandEvaluator.compare(wheel, sixHigh) < 0)
        assertTrue(HandEvaluator.compare(sixHigh, wheel) > 0)
    }

    @Test
    fun compare_sevenCardsUsesBestFive() {
        val board = listOf(
            card(Rank.KING, Suit.SPADES),
            card(Rank.NINE, Suit.SPADES),
            card(Rank.FOUR, Suit.SPADES),
            card(Rank.ACE, Suit.HEARTS),
            card(Rank.SEVEN, Suit.DIAMONDS),
        )
        val first = board + listOf(
            card(Rank.QUEEN, Suit.SPADES),
            card(Rank.TWO, Suit.SPADES),
        )
        val second = board + listOf(
            card(Rank.ACE, Suit.CLUBS),
            card(Rank.ACE, Suit.DIAMONDS),
        )

        assertEquals(HandRank.FLUSH, HandEvaluator.evaluate(first).rank)
        assertEquals(HandRank.THREE_OF_A_KIND, HandEvaluator.evaluate(second).rank)
        assertTrue(HandEvaluator.compare(first, second) > 0)
    }
}

