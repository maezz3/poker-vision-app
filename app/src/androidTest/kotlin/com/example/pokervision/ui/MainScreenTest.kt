package com.example.pokervision.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pokervision.ml.FakeCardDetector
import com.example.pokervision.model.Card
import com.example.pokervision.model.DetectedCard
import com.example.pokervision.model.HandRank
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import com.example.pokervision.poker.HandEvaluator
import com.example.pokervision.ui.theme.PokerVisionTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Compose UI-тесты экрана результата и ошибки на устройстве/эмуляторе. */
@RunWith(AndroidJUnit4::class)
class MainScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setScreen(
        uiState: MainUiState,
        onReset: () -> Unit = {},
        onReplaceCard: (DetectedCard, Card) -> Unit = { _, _ -> },
        onRemoveCard: (DetectedCard) -> Unit = {},
    ) {
        composeRule.setContent {
            PokerVisionTheme {
                MainScreen(
                    uiState = uiState,
                    detectorModeLabel = "Демо-режим · FakeCardDetector",
                    onPhotoCaptured = {},
                    onCaptureError = {},
                    onReset = onReset,
                    onReplaceCard = onReplaceCard,
                    onRemoveCard = onRemoveCard,
                )
            }
        }
    }

    @Test
    fun resultState_showsCombinationCardsAndResetCallback() {
        val detections = FakeCardDetector.demoDetections()
        val hand = HandEvaluator.evaluate(detections.map { it.card })
        var resets = 0

        setScreen(
            uiState = MainUiState.Result(handResult = hand, detectedCards = detections),
            onReset = { resets++ },
        )

        composeRule.onNodeWithText("Результат распознавания").assertIsDisplayed()
        composeRule.onNodeWithText("Фулл-хаус").assertIsDisplayed()
        composeRule.onNodeWithText("Распознанные карты (5)").assertIsDisplayed()
        composeRule.onNodeWithText("A♠").assertIsDisplayed()
        composeRule.onNodeWithText("K♣").assertIsDisplayed()
        composeRule.onNodeWithText("Сбросить").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, resets)
        }
    }

    @Test
    fun resultState_withSevenCards_showsHintAboutBestFive() {
        val cards = listOf(
            Card(Rank.ACE, Suit.SPADES),
            Card(Rank.KING, Suit.SPADES),
            Card(Rank.QUEEN, Suit.SPADES),
            Card(Rank.JACK, Suit.SPADES),
            Card(Rank.TEN, Suit.SPADES),
            Card(Rank.TWO, Suit.HEARTS),
            Card(Rank.THREE, Suit.DIAMONDS),
        )
        val detections = cards.mapIndexed { index, card ->
            DetectedCard(card = card, confidence = 0.99f - index * 0.01f, bbox = null)
        }
        val hand = HandEvaluator.evaluate(cards)

        setScreen(uiState = MainUiState.Result(handResult = hand, detectedCards = detections))

        assertEquals(HandRank.ROYAL_FLUSH, hand.rank)
        composeRule.onNodeWithText("Флеш-рояль").assertIsDisplayed()
        composeRule.onNodeWithText("Распознанные карты (7)").assertIsDisplayed()
        composeRule.onNodeWithText("Выделены 5 карт, вошедших в лучшую комбинацию.")
            .assertIsDisplayed()
    }

    @Test
    fun resultState_clickingCard_showsPickerAndCallsReplace() {
        val detections = FakeCardDetector.demoDetections()
        val hand = HandEvaluator.evaluate(detections.map { it.card })
        var replaced: Pair<DetectedCard, Card>? = null

        setScreen(
            uiState = MainUiState.Result(handResult = hand, detectedCards = detections),
            onReplaceCard = { old, new -> replaced = old to new },
        )

        composeRule.onNodeWithText("A♠").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Заменить карту").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Выбрать K♦").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(detections.first { it.card == Card(Rank.ACE, Suit.SPADES) }, replaced?.first)
            assertEquals(Card(Rank.KING, Suit.DIAMONDS), replaced?.second)
        }
    }

    @Test
    fun errorState_showsMessageAndRetryCallback() {
        var retries = 0

        setScreen(
            uiState = MainUiState.Error("Распознано карт: 3. Нужно от 5 до 7."),
            onReset = { retries++ },
        )

        composeRule.onNodeWithText("Не получилось").assertIsDisplayed()
        composeRule.onNodeWithText("Распознано карт: 3. Нужно от 5 до 7.").assertIsDisplayed()
        composeRule.onNodeWithText("Попробовать снова").assertIsDisplayed().performClick()

        composeRule.runOnIdle {
            assertEquals(1, retries)
        }
    }
}

