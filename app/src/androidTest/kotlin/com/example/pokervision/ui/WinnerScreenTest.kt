package com.example.pokervision.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pokervision.data.ModeProgress
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.model.Card
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.poker.Winner
import com.example.pokervision.poker.WinnerDeck
import com.example.pokervision.ui.theme.PokerVisionTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Compose UI-тесты экрана «Кто выиграл?». */
@RunWith(AndroidJUnit4::class)
class WinnerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val deal = WinnerDeck.resolve(
        board = listOf(
            Card(Rank.TWO, Suit.CLUBS),
            Card(Rank.SEVEN, Suit.DIAMONDS),
            Card(Rank.NINE, Suit.HEARTS),
            Card(Rank.JACK, Suit.SPADES),
            Card(Rank.FOUR, Suit.CLUBS),
        ),
        firstHand = listOf(Card(Rank.ACE, Suit.HEARTS), Card(Rank.ACE, Suit.DIAMONDS)),
        secondHand = listOf(Card(Rank.KING, Suit.HEARTS), Card(Rank.KING, Suit.DIAMONDS)),
    )

    private val stats = ProgressStats(
        modes = mapOf(
            TrainerMode.WINNER to ModeProgress(
                answered = 3,
                correct = 2,
                currentStreak = 1,
                bestStreak = 2,
            ),
        ),
    )

    private fun setScreen(
        state: WinnerUiState,
        onAnswer: (Winner) -> Unit = {},
        onNextDeal: () -> Unit = {},
    ) {
        composeRule.setContent {
            PokerVisionTheme {
                WinnerScreen(
                    state = state,
                    stats = stats,
                    onAnswer = onAnswer,
                    onNextDeal = onNextDeal,
                    onBack = {},
                )
            }
        }
    }

    @Test
    fun winnerScreen_unanswered_showsBoardHandsAndCallsAnswer() {
        var answered: Winner? = null
        setScreen(
            state = WinnerUiState(deal = deal),
            onAnswer = { answered = it },
        )

        composeRule.onNodeWithText("Кто выиграет раздачу?").assertIsDisplayed()
        composeRule.onNodeWithText("СТОЛ · 5 ОБЩИХ КАРТ").assertIsDisplayed()
        // «Игрок 1/2» есть и на руке, и на кнопке ответа.
        composeRule.onAllNodesWithText("Игрок 1").assertCountEquals(2)
        composeRule.onAllNodesWithText("Игрок 2").assertCountEquals(2)
        composeRule.onNodeWithContentDescription("Ответ: Ничья").performClick()

        composeRule.runOnIdle {
            assertEquals(Winner.TIE, answered)
        }
    }

    @Test
    fun winnerScreen_answeredCorrect_showsBreakdownAndNextDeal() {
        var nextClicks = 0
        setScreen(
            state = WinnerUiState(deal = deal, selected = Winner.FIRST),
            onNextDeal = { nextClicks++ },
        )

        composeRule.onNodeWithText("Верно!").assertIsDisplayed()
        composeRule.onNodeWithText("Разбор рук").assertIsDisplayed()
        // «Пара» показана у обеих рук и в разборе каждой руки.
        composeRule.onAllNodesWithText("Пара").assertCountEquals(4)
        composeRule.onNodeWithText("Следующая раздача").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, nextClicks)
        }
    }

    @Test
    fun winnerScreen_answeredWrong_showsSelectedChoice() {
        setScreen(
            state = WinnerUiState(deal = deal, selected = Winner.SECOND),
        )

        composeRule.onNodeWithText("Не угадал").assertIsDisplayed()
        composeRule.onNodeWithText("Твой выбор: Игрок 2").assertIsDisplayed()
        composeRule.onNodeWithText("Победитель раздачи").assertIsDisplayed()
    }
}
