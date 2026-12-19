package com.example.pokervision.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pokervision.data.ModeProgress
import com.example.pokervision.data.ProgressStats
import com.example.pokervision.model.TrainerMode
import com.example.pokervision.ui.theme.PokerVisionTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Compose UI-тест главного экрана: режимы и переходы. */
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_showsModesAndHandlesClicks() {
        var trainerClicks = 0
        var cameraClicks = 0
        var referenceClicks = 0
        var progressClicks = 0

        composeRule.setContent {
            PokerVisionTheme {
                HomeScreen(
                    stats = ProgressStats(
                        modes = mapOf(
                            TrainerMode.GUESS to ModeProgress(
                                answered = 5,
                                correct = 4,
                                currentStreak = 2,
                                bestStreak = 3,
                            ),
                        ),
                    ),
                    onOpenTrainer = { trainerClicks++ },
                    onOpenCamera = { cameraClicks++ },
                    onOpenReference = { referenceClicks++ },
                    onOpenProgress = { progressClicks++ },
                )
            }
        }

        composeRule.onNodeWithText("Poker Vision").assertIsDisplayed()
        composeRule.onNodeWithText("Угадай комбинацию").assertIsDisplayed()
        composeRule.onNodeWithText("80%").assertExists()

        composeRule.onNodeWithText("Камера").performClick()
        composeRule.onNodeWithText("Справочник").performClick()
        composeRule.onNodeWithText("Прогресс").performClick()
        composeRule.onNodeWithText("Играть").performClick()

        composeRule.runOnIdle {
            assertEquals(1, cameraClicks)
            assertEquals(1, referenceClicks)
            assertEquals(1, progressClicks)
            assertEquals(1, trainerClicks)
        }

        composeRule.onNodeWithContentDescription("О приложении").performClick()
        composeRule.onNodeWithText("Что это").assertIsDisplayed()
        composeRule.onNodeWithText("Закрыть").performClick()

        composeRule.onNodeWithText("А ВЫ ЗНАЛИ?").assertExists()
        composeRule.onNodeWithText("Следующий факт").assertExists()
    }
}
