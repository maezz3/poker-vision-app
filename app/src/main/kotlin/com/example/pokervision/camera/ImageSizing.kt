package com.example.pokervision.camera

/**
 * Подбирает степень уменьшения снимка при JPEG-декодировании (`BitmapFactory.Options.inSampleSize`),
 * чтобы большая сторона итогового Bitmap не превышала [maxSide].
 *
 * Степень всегда является степенью двойки — это оптимальный режим для JPEG-декодера Android.
 */
internal fun calculateInSampleSize(width: Int, height: Int, maxSide: Int): Int {
    require(width > 0 && height > 0) { "Размеры снимка должны быть положительными: ${width}x$height" }
    require(maxSide > 0) { "maxSide должен быть положительным: $maxSide" }

    var sampleSize = 1
    val maxDimension = maxOf(width, height)
    while (maxDimension / sampleSize > maxSide) {
        sampleSize *= 2
    }
    return sampleSize
}
