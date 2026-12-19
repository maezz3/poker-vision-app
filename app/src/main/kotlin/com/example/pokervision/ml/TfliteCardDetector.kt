package com.example.pokervision.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import com.example.pokervision.model.DetectedCard
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import java.io.Closeable

/**
 * Детектор карт на TensorFlow Lite (YOLOv8n → TFLite).
 *
 * Контракт модели (проверяется при загрузке):
 * - вход: FLOAT32 [1, INPUT_SIZE, INPUT_SIZE, 3], RGB, нормализация 0..1;
 *   кадр вписывается через letterbox (пропорции сохраняются, поля 114, 114, 114);
 * - выход: FLOAT32 [1, 4 + NUM_CLASSES, N] или [1, N, 4 + NUM_CLASSES],
 *   сырой YOLOv8 без встроенного NMS: cx, cy, w, h (у экспорта 8.4.82 — нормированные 0..1,
 *   см. [OUTPUT_BOXES_NORMALIZED]) + вероятности классов.
 *
 * Модель загружается лениво при первом [detect], чтобы отсутствие файла модели
 * не мешало запуску приложения в демо-режиме.
 */
class TfliteCardDetector(context: Context) : CardDetector, Closeable {

    private val appContext: Context = context.applicationContext

    // Letterbox-подготовка Bitmap выполняется до TensorImage; здесь только нормализация [0..255] → [0..1].
    private val imageProcessor: ImageProcessor = ImageProcessor.Builder()
        .add(NormalizeOp(0f, 255f))
        .build()

    private val interpreterHolder = lazy(LazyThreadSafetyMode.SYNCHRONIZED) { createInterpreter() }
    private val interpreter: Interpreter get() = interpreterHolder.value

    @Synchronized
    override fun detect(bitmap: Bitmap): List<DetectedCard> {
        if (bitmap.isRecycled) {
            throw CardDetectionException("Снимок уже освобождён")
        }

        return try {
            // Загружаем и проверяем модель до тяжёлого препроцессинга (fail fast).
            val model = interpreter

            // 1. Препроцессинг: letterbox до 640×640 с полями 114 → TensorImage FLOAT32, значения 0..1.
            val transform = LetterboxTransform.calculate(
                sourceWidth = bitmap.width,
                sourceHeight = bitmap.height,
                inputSize = INPUT_SIZE,
            )
            val letterboxed = createLetterboxedBitmap(bitmap, transform)
            val processed = try {
                val inputImage = TensorImage(DataType.FLOAT32).apply { load(letterboxed) }
                imageProcessor.process(inputImage)
            } finally {
                letterboxed.recycle()
            }
            val inputBuffer = processed.buffer
                ?: throw CardDetectionException("Не удалось подготовить входной буфер модели")
            inputBuffer.rewind()

            // 2. Инференс. Форма выхода [1, dim1, dim2] определяется по тензору модели.
            val outputTensor = model.getOutputTensor(0)
            val outputShape = outputTensor.shape()
            if (outputShape.size != 3 || outputShape[0] != 1) {
                throw CardDetectionException(
                    "Неожиданная форма выхода модели: ${outputShape.contentToString()}. " +
                        "Ожидается [1, 4+NUM_CLASSES, N] или [1, N, 4+NUM_CLASSES].",
                )
            }
            val output = Array(1) { Array(outputShape[1]) { FloatArray(outputShape[2]) } }
            model.run(inputBuffer, output)

            // 3. Постпроцессинг: порог confidence → NMS → маппинг индексов в Rank/Suit.
            val raw = YoloPostProcessor.decode(
                output = output,
                numClasses = NUM_CLASSES,
                confidenceThreshold = CONFIDENCE_THRESHOLD,
                inputSize = INPUT_SIZE,
                boxesNormalized = OUTPUT_BOXES_NORMALIZED,
            )
            val selected = YoloPostProcessor.nms(
                detections = raw,
                iouThreshold = IOU_THRESHOLD,
                classAgnostic = NMS_CLASS_AGNOSTIC,
            ).let { detections ->
                // Одна карта, предсказанная двумя классами поверх друг друга, не должна
                // превратиться в две разные карты.
                YoloPostProcessor.suppressCrossClassDuplicates(
                    detections = detections,
                    iouThreshold = DUPLICATE_BOX_IOU_THRESHOLD,
                )
            }

            // 4. Координаты letterbox-входа 640×640 → координаты исходного снимка.
            selected.asSequence()
                .mapNotNull { detection ->
                    val card = YoloPostProcessor.classIndexToCard(detection.classId)
                        ?: return@mapNotNull null
                    val box = transform.mapBoxToSource(detection)
                        ?: return@mapNotNull null
                    DetectedCard(
                        card = card,
                        confidence = detection.confidence,
                        bbox = RectF(box.left, box.top, box.right, box.bottom),
                    )
                }
                // В колоде не может быть двух одинаковых карт — оставляем самый уверенный бокс.
                .distinctBy { it.card }
                .toList()
        } catch (e: CardDetectionException) {
            throw e
        } catch (e: Exception) {
            throw CardDetectionException(
                "Ошибка инференса TFLite: ${e.message ?: e.javaClass.simpleName}",
                e,
            )
        }
    }

    @Synchronized
    override fun close() {
        if (interpreterHolder.isInitialized()) {
            interpreterHolder.value.close()
        }
    }

    private fun createInterpreter(): Interpreter {
        val model = try {
            FileUtil.loadMappedFile(appContext, MODEL_ASSET)
        } catch (e: Exception) {
            throw CardDetectionException(
                "Не удалось загрузить модель assets/$MODEL_ASSET. " +
                    "Положите файл модели в app/src/main/assets/ или включите " +
                    "DetectorProvider.USE_FAKE_DETECTOR = true.",
                e,
            )
        }

        val created = try {
            Interpreter(model, Interpreter.Options().setNumThreads(NUM_THREADS))
        } catch (e: Exception) {
            throw CardDetectionException(
                "Не удалось инициализировать TFLite-интерпретатор: ${e.message ?: e.javaClass.simpleName}",
                e,
            )
        }

        try {
            validateModel(created)
        } catch (e: Exception) {
            created.close()
            if (e is CardDetectionException) throw e
            throw CardDetectionException(
                "Модель несовместима с препроцессингом: ${e.message ?: e.javaClass.simpleName}",
                e,
            )
        }
        return created
    }

    private fun createLetterboxedBitmap(source: Bitmap, transform: LetterboxTransform): Bitmap {
        val output = createBitmap(
            width = transform.inputSize,
            height = transform.inputSize,
            config = Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(output)
        canvas.drawColor(
            Color.rgb(LETTERBOX_PAD_COLOR, LETTERBOX_PAD_COLOR, LETTERBOX_PAD_COLOR),
        )

        val srcRect = Rect(0, 0, source.width, source.height)
        val dstRect = RectF(
            transform.padLeft.toFloat(),
            transform.padTop.toFloat(),
            (transform.padLeft + transform.scaledWidth).toFloat(),
            (transform.padTop + transform.scaledHeight).toFloat(),
        )
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }

    private fun validateModel(model: Interpreter) {
        val inputTensor = model.getInputTensor(0)
        val expectedInputShape = intArrayOf(1, INPUT_SIZE, INPUT_SIZE, 3)
        if (!inputTensor.shape().contentEquals(expectedInputShape) ||
            inputTensor.dataType() != DataType.FLOAT32
        ) {
            throw CardDetectionException(
                "Модель ожидает вход ${inputTensor.shape().contentToString()} " +
                    "(${inputTensor.dataType()}), а препроцессинг готовит " +
                    "$expectedInputShape (FLOAT32). Проверьте INPUT_SIZE и формат экспорта.",
            )
        }

        val outputTensor = model.getOutputTensor(0)
        val outputShape = outputTensor.shape()
        val expectedChannels = 4 + NUM_CLASSES
        val outputValid = outputShape.size == 3 &&
            outputShape[0] == 1 &&
            (outputShape[1] == expectedChannels || outputShape[2] == expectedChannels)
        if (!outputValid) {
            throw CardDetectionException(
                "Выход модели имеет форму ${outputShape.contentToString()}, " +
                    "ожидается [1, $expectedChannels, N] или [1, N, $expectedChannels]. " +
                    "Проверьте NUM_CLASSES и что экспорт выполнен без встроенного NMS.",
            )
        }
        if (outputTensor.dataType() != DataType.FLOAT32) {
            throw CardDetectionException(
                "Выход модели имеет тип ${outputTensor.dataType()}, ожидается FLOAT32. " +
                    "Для квантованной модели потребуется другой препроцессинг/постпроцессинг.",
            )
        }
    }

    companion object {
        /** Имя файла модели в app/src/main/assets. */
        const val MODEL_ASSET: String = "poker_yolo.tflite"

        /** Размер квадратного входа модели (сторона). */
        const val INPUT_SIZE: Int = 640

        /** Число классов модели: 52 карты (13 рангов × 4 масти). */
        const val NUM_CLASSES: Int = 52

        /** Минимальная уверенность детекции; ниже — бокс отбрасывается. */
        const val CONFIDENCE_THRESHOLD: Float = 0.25f

        /** Порог IoU для NMS: пересекающиеся боксы одного класса выше порога подавляются. */
        const val IOU_THRESHOLD: Float = 0.45f

        /** Число потоков CPU для TFLite Interpreter. */
        const val NUM_THREADS: Int = 4

        /** Значение серого поля letterbox (как в Ultralytics YOLO). */
        const val LETTERBOX_PAD_COLOR: Int = 114

        /**
         * true — модель экспортирована Ultralytics 8.4.82 и выдаёт cx, cy, w, h,
         * нормированные в 0..1 (умножаем на INPUT_SIZE перед NMS и обратным letterbox).
         * false — координаты на выходе уже в пикселях входа 0..INPUT_SIZE.
         */
        const val OUTPUT_BOXES_NORMALIZED: Boolean = true

        /**
         * false — class-aware NMS, как в YOLOv8: для полных рамок карт соседние повёрнутые
         * карты с частично пересекающимися боксами не подавляют друг друга.
         * Дубли одного и того же места разными классами убирает
         * [YoloPostProcessor.suppressCrossClassDuplicates].
         */
        const val NMS_CLASS_AGNOSTIC: Boolean = false

        /** Порог IoU, выше которого бокс другого класса считается дублем той же карты. */
        const val DUPLICATE_BOX_IOU_THRESHOLD: Float = 0.7f

        // TODO(модель): если выход модели содержит встроенный NMS ([1, N, 6]) или
        // требует sigmoid/иной нормализации, адаптируйте validateModel и YoloPostProcessor.
        // TODO(модель): если модель обучалась без letterbox (растяжение до квадрата),
        // замените createLetterboxedBitmap на прямое масштабирование и mapBoxToSource на линейный пересчёт.
    }
}
