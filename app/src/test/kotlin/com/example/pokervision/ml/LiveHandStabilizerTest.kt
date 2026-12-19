package com.example.pokervision.ml

import com.example.pokervision.model.Card
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** JUnit4-тесты стабилизатора real-time распознавания карт. */
class LiveHandStabilizerTest {

    private val hand = listOf(
        Card(Rank.ACE, Suit.SPADES),
        Card(Rank.KING, Suit.HEARTS),
        Card(Rank.QUEEN, Suit.CLUBS),
        Card(Rank.JACK, Suit.DIAMONDS),
        Card(Rank.TEN, Suit.SPADES),
    )

    @Test
    fun update_cardAppearsOnlyAfterMinAppearancesFrames() {
        val stabilizer = LiveHandStabilizer(windowSize = 5, minAppearances = 3)

        assertTrue(stabilizer.update(hand).isEmpty())
        assertTrue(stabilizer.update(hand).isEmpty())
        assertEquals(hand.toSet(), stabilizer.update(hand))
    }

    @Test
    fun update_singleFrameFalsePositiveNeverBecomesStable() {
        val stabilizer = LiveHandStabilizer(windowSize = 5, minAppearances = 3)
        val falseCard = Card(Rank.TWO, Suit.CLUBS)

        stabilizer.update(hand)
        stabilizer.update(hand)
        stabilizer.update(hand + falseCard)
        stabilizer.update(hand)
        val stable = stabilizer.update(hand)

        assertEquals(hand.toSet(), stable)
    }

    @Test
    fun update_shortDropoutKeepsCardStable_butLongAbsenceRemovesIt() {
        val stabilizer = LiveHandStabilizer(windowSize = 5, minAppearances = 3)
        val withoutOne = hand.drop(1)

        repeat(3) { stabilizer.update(hand) }
        // Один пропуск (4-й кадр) и ещё один (5-й) — карта ещё в большинстве последних кадров.
        assertEquals(hand.toSet(), stabilizer.update(withoutOne))
        assertEquals(hand.toSet(), stabilizer.update(withoutOne))
        // Третий пропуск подряд — в окне осталось только 2 появления, карта уходит.
        assertEquals(withoutOne.toSet(), stabilizer.update(withoutOne))
    }

    @Test
    fun update_sceneChangeSwitchesStableHandAfterWindow() {
        val stabilizer = LiveHandStabilizer(windowSize = 5, minAppearances = 3)
        val newHand = listOf(
            Card(Rank.TWO, Suit.HEARTS),
            Card(Rank.THREE, Suit.HEARTS),
            Card(Rank.FOUR, Suit.HEARTS),
            Card(Rank.FIVE, Suit.HEARTS),
            Card(Rank.SEVEN, Suit.CLUBS),
        )

        repeat(3) { stabilizer.update(hand) }
        assertEquals(hand.toSet(), stabilizer.update(hand))
        repeat(3) { stabilizer.update(newHand) }

        assertEquals(newHand.toSet(), stabilizer.update(newHand))
    }

    @Test
    fun reset_clearsHistory() {
        val stabilizer = LiveHandStabilizer(windowSize = 5, minAppearances = 3)
        repeat(3) { stabilizer.update(hand) }
        stabilizer.reset()

        assertTrue(stabilizer.update(hand).isEmpty())
    }
}
