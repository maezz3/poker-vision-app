package com.example.pokervision.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pokervision.data.ModeProgress
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.model.Card
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.poker.HandEvaluator
import com.example.pokervision.poker.TrainerDeal
import com.example.pokervision.ui.theme.PokerVisionTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Compose UI-тесты экрана тренажёра. */
@RunWith(AndroidJUnit4::class)
class TrainerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val royalFlushCards = listOf(
        Card(Rank.TEN, Suit.SPADES),
        Card(Rank.JACK, Suit.SPADES),
        Card(Rank.QUEEN, Suit.SPADES),
        Card(Rank.KING, Suit.SPADES),
        Card(Rank.ACE, Suit.SPADES),
    )
    private val royalFlushDeal = TrainerDeal(
        cards = royalFlushCards,
        handResult = HandEvaluator.evaluate(royalFlushCards),
    )

    private fun setTrainer(
        state: TrainerUiState,
        onAnswer: (HandRank) -> Unit = {},
        onNextDeal: () -> Unit = {},
        onBack: () -> Unit = {},
        onOpenCollect: () -> Unit = {},
        onOpenWinner: () -> Unit = {},
    ) {
        composeRule.setContent {
            PokerVisionTheme {
                TrainerScreen(
                    state = state,
                    stats = ProgressStats(
                        modes = mapOf(
                            TrainerMode.GUESS to ModeProgress(
                                answered = 3,
                                correct = 2,
                                currentStreak = 1,
                                bestStreak = 4,
                            ),
                        ),
                    ),
                    onAnswer = onAnswer,
                    onNextDeal = onNextDeal,
                    onBack = onBack,
                    onOpenCollect = onOpenCollect,
                    onOpenWinner = onOpenWinner,
                )
            }
        }
    }

    @Test
    fun trainerScreen_unanswered_showsCardsOptionsAndCallsAnswer() {
        var answered: HandRank? = null
        setTrainer(
            state = TrainerUiState(deal = royalFlushDeal),
            onAnswer = { answered = it },
        )

        composeRule.onNodeWithText("Какая комбинация собрана?").assertIsDisplayed()
        composeRule.onNodeWithText("Флеш-рояль").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Старшая карта").assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(HandRank.ROYAL_FLUSH, answered)
        }
    }

    @Test
    fun trainerScreen_collectTab_callsOpenCollect() {
        var opened = 0
        setTrainer(
            state = TrainerUiState(deal = royalFlushDeal),
            onOpenCollect = { opened++ },
        )

        composeRule.onNodeWithText("Собери").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, opened)
        }
    }

    @Test
    fun trainerScreen_winnerTab_callsOpenWinner() {
        var opened = 0
        setTrainer(
            state = TrainerUiState(deal = royalFlushDeal),
            onOpenWinner = { opened++ },
        )

        composeRule.onNodeWithText("Кто выиграл").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, opened)
        }
    }

    @Test
    fun trainerScreen_answeredWrong_showsFeedbackAndNextDealCallback() {
        var nextClicks = 0
        setTrainer(
            state = TrainerUiState(deal = royalFlushDeal, selected = HandRank.ONE_PAIR),
            onNextDeal = { nextClicks++ },
        )

        composeRule.onNodeWithText("Не угадал").assertIsDisplayed()
        composeRule.onNodeWithText("Твой ответ: Пара").assertIsDisplayed()
        composeRule.onNodeWithText("Следующая раздача").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, nextClicks)
        }
    }
}
