package com.example.pokervision.data

import com.example.pokervision.model.HandRank
import com.example.pokervision.model.TrainerMode
import org.junit.Assert.assertEquals
import org.junit.Test

/** JUnit4-тесты расчёта точности и агрегации раздельной статистики режимов. */
class ProgressStatsTest {

    @Test
    fun emptyStats_haveZeroAccuracy() {
        val stats = ProgressStats()

        assertEquals(0, stats.accuracyPercent)
        assertEquals(0, stats.totalAnswered)
        assertEquals(0, stats.bestStreak)
        assertEquals(ModeProgress(), stats.progress(TrainerMode.GUESS))
        assertEquals(RankProgress(), stats.rankProgress(HandRank.FULL_HOUSE))
    }

    @Test
    fun accuracyPercent_roundsToNearestInteger() {
        val mode = ModeProgress(answered = 3, correct = 2)
        assertEquals(67, mode.accuracyPercent)

        val stats = ProgressStats(modes = mapOf(TrainerMode.GUESS to mode))
        assertEquals(67, stats.accuracyPercent)

        val rank = RankProgress(answered = 4, correct = 1)
        assertEquals(25, rank.accuracyPercent)
    }

    @Test
    fun aggregatesModesSeparately() {
        val stats = ProgressStats(
            modes = mapOf(
                TrainerMode.GUESS to ModeProgress(
                    answered = 4,
                    correct = 2,
                    currentStreak = 1,
                    bestStreak = 3,
                ),
                TrainerMode.WINNER to ModeProgress(
                    answered = 2,
                    correct = 1,
                    currentStreak = 0,
                    bestStreak = 2,
                ),
                TrainerMode.COLLECT to ModeProgress(answered = 3, correct = 3),
            ),
        )

        assertEquals(9, stats.totalAnswered)
        assertEquals(6, stats.totalCorrect)
        assertEquals(67, stats.accuracyPercent)
        assertEquals(3, stats.bestStreak)
        assertEquals(1, stats.progress(TrainerMode.GUESS).currentStreak)
        assertEquals(3, stats.progress(TrainerMode.COLLECT).answered)
    }

    @Test
    fun unansweredMode_returnsZeroProgress() {
        val stats = ProgressStats(
            modes = mapOf(
                TrainerMode.GUESS to ModeProgress(answered = 2, correct = 2, bestStreak = 2),
            ),
        )

        val winner = stats.progress(TrainerMode.WINNER)
        assertEquals(0, winner.answered)
        assertEquals(0, winner.accuracyPercent)
        assertEquals(0, winner.currentStreak)
        assertEquals(0, winner.bestStreak)
    }
}
