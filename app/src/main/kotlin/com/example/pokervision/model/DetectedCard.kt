package com.example.pokervision.model

import android.graphics.RectF

/**
 * Результат детекции одной карты.
 *
 * @param confidence уверенность модели в диапазоне 0..1.
 * @param bbox рамка карты в координатах исходного снимка; null для заглушки.
 * @param manuallyEdited карта исправлена вручную пользователем на экране результата.
 */
data class DetectedCard(
    val card: Card,
    val confidence: Float,
    val bbox: RectF?,
    val manuallyEdited: Boolean = false,
)
