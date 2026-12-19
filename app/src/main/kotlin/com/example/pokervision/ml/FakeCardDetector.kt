package com.example.pokervision.ml

import android.graphics.Bitmap
import com.example.pokervision.model.Card
import com.example.pokervision.model.DetectedCard
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit

/**
 * Заглушка детектора для работы UI и демонстрации без модели.
 * Всегда возвращает фиксированную руку: A♠ A♥ A♦ K♣ K♠ (фулл-хаус).
 */
class FakeCardDetector : CardDetector {
    override fun detect(bitmap: Bitmap): List<DetectedCard> = demoDetections()

    companion object {
        val DEMO_HAND: List<Card> = listOf(
            Card(Rank.ACE, Suit.SPADES),
            Card(Rank.ACE, Suit.HEARTS),
            Card(Rank.ACE, Suit.DIAMONDS),
            Card(Rank.KING, Suit.CLUBS),
            Card(Rank.KING, Suit.SPADES),
        )

        private val DEMO_CONFIDENCES = floatArrayOf(0.98f, 0.97f, 0.96f, 0.95f, 0.94f)

        /** Фиксированные детекции для UI и Preview без создания Bitmap. */
        fun demoDetections(): List<DetectedCard> = DEMO_HAND.mapIndexed { index, card ->
            DetectedCard(
                card = card,
                confidence = DEMO_CONFIDENCES[index],
                bbox = null,
            )
        }
    }
}
