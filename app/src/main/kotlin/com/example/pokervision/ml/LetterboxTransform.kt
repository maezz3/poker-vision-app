package com.example.pokervision.ml

import kotlin.math.min
import kotlin.math.roundToInt

/** Прямоугольник в координатах исходного снимка (пиксели). */
internal data class SourceBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/**
 * Геометрия letterbox-препроцессинга: исходный снимок вписывается в квадрат
 * [inputSize]×[inputSize] с сохранением пропорций и серыми полями (114, 114, 114),
 * как при обучении Ultralytics YOLO.
 */
internal data class LetterboxTransform(
    val sourceWidth: Int,
    val sourceHeight: Int,
    val inputSize: Int,
    val scaledWidth: Int,
    val scaledHeight: Int,
    val padLeft: Int,
    val padTop: Int,
) {
    val padRight: Int get() = inputSize - scaledWidth - padLeft
    val padBottom: Int get() = inputSize - scaledHeight - padTop

    private val scaleX: Float get() = scaledWidth.toFloat() / sourceWidth
    private val scaleY: Float get() = scaledHeight.toFloat() / sourceHeight

    /**
     * Пересчитывает бокс из координат letterbox-входа [0..inputSize] обратно
     * в координаты исходного снимка. Возвращает null, если после обрезки по
     * границам снимка бокс вырождается (например, детекция целиком в сером поле).
     */
    fun mapBoxToSource(detection: YoloDetection): SourceBox? {
        val left = ((detection.left - padLeft) / scaleX)
            .coerceIn(0f, sourceWidth.toFloat())
        val top = ((detection.top - padTop) / scaleY)
            .coerceIn(0f, sourceHeight.toFloat())
        val right = ((detection.right - padLeft) / scaleX)
            .coerceIn(0f, sourceWidth.toFloat())
        val bottom = ((detection.bottom - padTop) / scaleY)
            .coerceIn(0f, sourceHeight.toFloat())

        if (right <= left || bottom <= top) return null
        return SourceBox(left = left, top = top, right = right, bottom = bottom)
    }

    companion object {
        fun calculate(sourceWidth: Int, sourceHeight: Int, inputSize: Int): LetterboxTransform {
            require(sourceWidth > 0 && sourceHeight > 0) {
                "Размеры снимка должны быть положительными: ${sourceWidth}x$sourceHeight"
            }
            require(inputSize > 0) { "inputSize должен быть положительным: $inputSize" }

            val scale = min(
                inputSize.toFloat() / sourceWidth,
                inputSize.toFloat() / sourceHeight,
            )
            val scaledWidth = (sourceWidth * scale).roundToInt().coerceIn(1, inputSize)
            val scaledHeight = (sourceHeight * scale).roundToInt().coerceIn(1, inputSize)
            return LetterboxTransform(
                sourceWidth = sourceWidth,
                sourceHeight = sourceHeight,
                inputSize = inputSize,
                scaledWidth = scaledWidth,
                scaledHeight = scaledHeight,
                padLeft = (inputSize - scaledWidth) / 2,
                padTop = (inputSize - scaledHeight) / 2,
            )
        }
    }
}
