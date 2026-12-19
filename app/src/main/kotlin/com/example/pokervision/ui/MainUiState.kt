package com.example.pokervision.ui

import com.example.pokervision.model.DetectedCard
import com.example.pokervision.model.HandResult

/** Состояния единственного экрана приложения. */
sealed interface MainUiState {
    /** Ожидание снимка: показываем камеру и кнопку «Снять». */
    data object Idle : MainUiState

    /** Снимок получен, идёт детекция и оценка комбинации. */
    data object Processing : MainUiState

    /** Успешный результат: комбинация и список распознанных карт. */
    data class Result(
        val handResult: HandResult,
        val detectedCards: List<DetectedCard>,
    ) : MainUiState

    /** Ошибка получения снимка, инференса или оценка невозможна. */
    data class Error(val message: String) : MainUiState
}
