package com.example.pokervision.ml

import android.content.Context

/** Точка выбора реализации детектора. */
object DetectorProvider {
    /**
     * true — демо-режим без модели (FakeCardDetector).
     * false — реальный TFLite: модель должна лежать в app/src/main/assets/poker_yolo.tflite.
     */
    const val USE_FAKE_DETECTOR: Boolean = false

    fun create(context: Context): CardDetector =
        if (USE_FAKE_DETECTOR) {
            FakeCardDetector()
        } else {
            TfliteCardDetector(context.applicationContext)
        }

    /** Подпись режима для шапки экрана. */
    fun modeLabel(): String =
        if (USE_FAKE_DETECTOR) {
            "Демо-режим · FakeCardDetector"
        } else {
            "TFLite · assets/poker_yolo.tflite"
        }
}
