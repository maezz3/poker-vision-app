package com.example.pokervision.ml

import android.graphics.Bitmap
import com.example.pokervision.model.DetectedCard

/** Контракт детектора покерных карт: снимок → список распознанных карт. */
interface CardDetector {
    /**
     * Выполняет детекцию карт на [bitmap].
     *
     * Метод блокирующий, его нужно вызывать вне главного потока.
     * @throws CardDetectionException при ошибке загрузки модели или инференса.
     */
    fun detect(bitmap: Bitmap): List<DetectedCard>
}

/** Понятная ошибка слоя детекции для показа пользователю. */
class CardDetectionException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
