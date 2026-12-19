package com.example.pokervision.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pokervision.ml.CardDetector
import com.example.pokervision.model.Card
import com.example.pokervision.model.DetectedCard
import com.example.pokervision.poker.HandEvaluator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Closeable

/**
 * Держит состояние экрана и выполняет цепочку:
 * снимок → [CardDetector.detect] → [HandEvaluator.evaluate] → [MainUiState.Result].
 *
 * @param workerDispatcher диспетчер для детекции и оценки; подменяется в unit-тестах.
 */
class MainViewModel(
    private val detector: CardDetector,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _uiState = MutableStateFlow<MainUiState>(MainUiState.Idle)
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    /**
     * Принимает владение [bitmap]: после детекции (успешной или нет) bitmap
     * освобождается в фоновом потоке.
     */
    fun onImageCaptured(bitmap: Bitmap) {
        processCapture(
            detect = { detector.detect(bitmap) },
            release = { if (!bitmap.isRecycled) bitmap.recycle() },
        )
    }

    /**
     * Инференс одного кадра для real-time режима. Вызывается с фонового потока анализа
     * кадров камеры: [CardDetector.detect] синхронизирован, поэтому безопасен параллельно
     * с обработкой снимка.
     */
    fun detectLiveFrame(bitmap: Bitmap): List<DetectedCard> = detector.detect(bitmap)

    /**
     * Ядро обработки снимка, не зависящее от Android [Bitmap]:
     * [detect] возвращает детекции, [release] освобождает ресурсы снимка в любом исходе.
     * Используется в [onImageCaptured] и в JVM unit-тестах.
     */
    internal fun processCapture(
        detect: () -> List<DetectedCard>,
        release: () -> Unit,
    ) {
        if (_uiState.value is MainUiState.Processing) {
            release()
            return
        }
        _uiState.value = MainUiState.Processing

        viewModelScope.launch {
            try {
                val detections = withContext(workerDispatcher) {
                    try {
                        detect()
                    } finally {
                        release()
                    }
                }.sortedByDescending { it.confidence }

                if (detections.size !in MIN_CARDS..MAX_CARDS) {
                    _uiState.value = MainUiState.Error(
                        "Распознано карт: ${detections.size}. Нужно от $MIN_CARDS до $MAX_CARDS — " +
                            "наведите камеру на карты ровнее и попробуйте снова.",
                    )
                    return@launch
                }

                val handResult = withContext(workerDispatcher) {
                    HandEvaluator.evaluate(detections.map { it.card })
                }
                _uiState.value = MainUiState.Result(
                    handResult = handResult,
                    detectedCards = detections,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = MainUiState.Error(
                    "Не удалось распознать карты: ${e.message ?: "неизвестная ошибка"}",
                )
            }
        }
    }

    /** Ошибка на этапе камеры/снимка (например, ImageCapture.onError). */
    fun onCaptureError(message: String) {
        if (_uiState.value is MainUiState.Processing) return
        _uiState.value = MainUiState.Error(message)
    }

    /** «Сбросить» / «Попробовать снова»: возвращаемся к камере. */
    fun reset() {
        _uiState.value = MainUiState.Idle
    }

    /**
     * Ручная коррекция карты на экране результата: заменяет [current] на [replacement]
     * и сразу пересчитывает комбинацию. Дубликаты и выбор той же карты игнорируются.
     */
    fun replaceCard(current: DetectedCard, replacement: Card) {
        val state = _uiState.value as? MainUiState.Result ?: return
        if (current.card == replacement) return
        if (state.detectedCards.any { it.card == replacement && it.card != current.card }) return

        val updated = state.detectedCards.map { detected ->
            if (detected === current || detected.card == current.card) {
                detected.copy(
                    card = replacement,
                    confidence = 1f,
                    bbox = null,
                    manuallyEdited = true,
                )
            } else {
                detected
            }
        }
        if (updated.map { it.card }.distinct().size != updated.size) return
        updateResult(updated)
    }

    /**
     * Убирает лишнюю карту с экрана результата (только если карт больше 5)
     * и пересчитывает комбинацию.
     */
    fun removeCard(current: DetectedCard) {
        val state = _uiState.value as? MainUiState.Result ?: return
        if (state.detectedCards.size <= MIN_CARDS) return
        val updated = state.detectedCards.filterNot { it === current || it.card == current.card }
        if (updated.size !in MIN_CARDS..MAX_CARDS) return
        updateResult(updated)
    }

    private fun updateResult(detectedCards: List<DetectedCard>) {
        val handResult = runCatching {
            HandEvaluator.evaluate(detectedCards.map { it.card })
        }.getOrNull() ?: return
        _uiState.value = MainUiState.Result(
            handResult = handResult,
            detectedCards = detectedCards,
        )
    }

    override fun onCleared() {
        (detector as? Closeable)?.let { closeable ->
            runCatching { closeable.close() }
        }
        super.onCleared()
    }

    companion object {
        const val MIN_CARDS: Int = HandEvaluator.MIN_CARDS
        const val MAX_CARDS: Int = HandEvaluator.MAX_CARDS
    }
}
