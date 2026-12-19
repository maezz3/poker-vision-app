package com.example.pokervision.poker

import com.example.pokervision.model.HandRank
import com.example.pokervision.model.HandReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** JUnit4-тесты генератора раздач и справочника комбинаций. */
class TrainerDeckTest {

    @Test
    fun generateCards_forEveryRank_returnsValidHandOfSameRank() {
        HandRank.entries.forEach { target ->
            repeat(25) { seed ->
                val cards = TrainerDeck.generateCards(target, Random(seed * 31 + target.ordinal))
                assertTrue("Размер руки ${cards.size}", cards.size in 5..7)
                assertEquals("В руке есть дубликаты: $cards", cards.size, cards.distinct().size)
                assertEquals(
                    "Цель $target, seed $seed: $cards",
                    target,
                    HandEvaluator.evaluate(cards).rank,
                )
            }
        }
    }

    @Test
    fun deal_evaluatesHandConsistently() {
        repeat(50) { seed ->
            val deal = TrainerDeck.deal(Random(seed))
            assertTrue(deal.cards.size in 5..7)
            assertEquals(HandEvaluator.evaluate(deal.cards), deal.handResult)
            assertEquals(deal.handResult.rank, deal.correctRank)
        }
    }

    @Test
    fun handReference_coversAllRanksFromStrongestToWeakestWithValidExamples() {
        assertEquals(HandRank.entries.toList(), HandReference.map { it.rank })
        HandReference.forEach { info ->
            assertEquals(5, info.example.size)
            assertEquals(5, info.example.distinct().size)
            assertEquals(
                "Пример для ${info.rank} должен давать именно эту комбинацию",
                info.rank,
                HandEvaluator.evaluate(info.example).rank,
            )
            assertTrue(info.description.isNotBlank())
            assertTrue(info.odds.isNotBlank())
        }
    }
}
