package com.example.pokervision.camera

/** Прямоугольник в координатах контейнера (пиксели). */
data class FitRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
}

/** Нормализованный бокс детекции: доли ширины/высоты кадра (0..1). */
data class NormalizedBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/**
 * Геометрия наложения real-time боксов на превью.
 *
 * PreviewView растягивает картинку с сохранением пропорций и центрирует её (FIT_CENTER),
 * поэтому контент занимает не весь Box, а прямоугольник с пропорцией кадра. Эти функции
 * считают его и переводят нормализованные координаты кадра в пиксели экрана.
 */
fun fitCenterRect(containerWidth: Float, containerHeight: Float, contentAspect: Float): FitRect {
    require(containerWidth > 0f && containerHeight > 0f) {
        "Размеры контейнера должны быть положительными: ${containerWidth}x$containerHeight"
    }
    require(contentAspect > 0f) { "contentAspect должен быть положительным: $contentAspect" }

    val containerAspect = containerWidth / containerHeight
    return if (contentAspect > containerAspect) {
        val width = containerWidth
        val height = width / contentAspect
        FitRect(0f, (containerHeight - height) / 2f, width, height)
    } else {
        val height = containerHeight
        val width = height * contentAspect
        FitRect((containerWidth - width) / 2f, 0f, width, height)
    }
}

/** Переводит нормализованный бокс кадра в пиксели внутри контентного прямоугольника превью. */
fun FitRect.mapNormalized(box: NormalizedBox): FitRect = FitRect(
    left = left + box.left * width,
    top = top + box.top * height,
    width = (box.right - box.left) * width,
    height = (box.bottom - box.top) * height,
)
