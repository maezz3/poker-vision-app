package com.example.pokervision.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pokervision.model.Card
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented-тесты [TfliteCardDetector]: отсутствие модели и реальный инференс на реальном фото. */
@RunWith(AndroidJUnit4::class)
class TfliteCardDetectorTest {

    private fun appHasModel(): Boolean {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return context.assets.list("")?.contains(TfliteCardDetector.MODEL_ASSET) == true
    }

    @Test
    fun detect_withoutModelAsset_throwsClearCardDetectionException() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assumeFalse(
            "Модель ${TfliteCardDetector.MODEL_ASSET} уже добавлена в assets — тест отсутствия модели не актуален",
            appHasModel(),
        )

        val detector = TfliteCardDetector(context)
        try {
            val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
            val error = assertThrows(CardDetectionException::class.java) {
                detector.detect(bitmap)
            }
            assertTrue(
                "Неожиданное сообщение: ${error.message}",
                error.message.orEmpty().contains("Не удалось загрузить модель"),
            )
        } finally {
            detector.close()
        }
    }

    @Test
    fun detect_onRealPhoto_recognizesAllCardsIncludingQueenOfClubs() {
        assumeTrue(
            "Модель ${TfliteCardDetector.MODEL_ASSET} не добавлена в assets — тест инференса пропущен",
            appHasModel(),
        )
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        // Реальное фото 958×1280: J♥, Q♠, 7♠, Q♣, K♦. Раньше синтетическая модель путала Q♣ с K♣;
        // здесь же проверяется низкая уверенность 7♠ и подавление дубля 7♠/6♠ на одной карте.
        val testAssets = InstrumentationRegistry.getInstrumentation().context.assets
        val bitmap = testAssets.open("real_photo_qc.jpg").use { stream ->
            requireNotNull(BitmapFactory.decodeStream(stream)) { "Не удалось декодировать тестовое изображение" }
        }

        val detector = TfliteCardDetector(appContext)
        try {
            val detections = detector.detect(bitmap)
            val cards = detections.map { it.card }.toSet()

            assertEquals(5, detections.size)
            assertEquals(
                setOf(
                    Card(Rank.JACK, Suit.HEARTS),
                    Card(Rank.QUEEN, Suit.SPADES),
                    Card(Rank.SEVEN, Suit.SPADES),
                    Card(Rank.QUEEN, Suit.CLUBS),
                    Card(Rank.KING, Suit.DIAMONDS),
                ),
                cards,
            )
        } finally {
            detector.close()
        }
    }
}
