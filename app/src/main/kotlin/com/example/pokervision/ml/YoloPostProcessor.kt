package com.example.pokervision.ml

import com.example.pokervision.model.Card
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import kotlin.math.max
import kotlin.math.min

/** Кандидат детекции в координатах входа модели (xyxy, пиксели 0..inputSize). */
internal data class YoloDetection(
    val classId: Int,
    val confidence: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

/**
 * Чистая (не зависящая от Android) логика постпроцессинга YOLOv8:
 * декодирование выхода, порог уверенности, NMS и маппинг классов в карты.
 */
internal object YoloPostProcessor {
    /**
     * Порядок классов под датасет Roboflow «Playing Cards» (augmented-startups/playing-cards-ow27d, v3),
     * он же — алфавитный порядок имён из data.yaml:
     * 10C..10S, 2C..2S, 3C..3S, ..., 9C..9S, AC..AS, JC..JS, KC..KS, QC..QS.
     *
     * Внутри ранга масти идут в порядке C, D, H, S (CLUBS, DIAMONDS, HEARTS, SPADES).
     *
     * TODO: если обучаете модель на датасете с другим порядком классов, обновите этот список
     *       и тест YoloPostProcessorTest.classIndexToCard_matchesPlayingCardsDatasetOrder.
     */
    private val classRankOrder: List<Rank> = listOf(
        Rank.TEN,
        Rank.TWO,
        Rank.THREE,
        Rank.FOUR,
        Rank.FIVE,
        Rank.SIX,
        Rank.SEVEN,
        Rank.EIGHT,
        Rank.NINE,
        Rank.ACE,
        Rank.JACK,
        Rank.KING,
        Rank.QUEEN,
    )

    private val classSuitOrder: List<Suit> = listOf(
        Suit.CLUBS,
        Suit.DIAMONDS,
        Suit.HEARTS,
        Suit.SPADES,
    )

    val classCards: List<Card> = classRankOrder.flatMap { rank ->
        classSuitOrder.map { suit -> Card(rank, suit) }
    }

    fun classIndexToCard(index: Int): Card? = classCards.getOrNull(index)

    /**
     * Декодирует сырой выход YOLOv8 (без встроенного NMS).
     *
     * Вероятности классов — в диапазоне 0..1. Поддерживаются формы
     * [1][4 + numClasses][N] и [1][N][4 + numClasses].
     *
     * @param boxesNormalized true, если cx, cy, w, h на выходе модели нормированы в 0..1
     * (так экспортирует Ultralytics 8.4.82); false — если координаты уже в пикселях входа.
     * @throws IllegalArgumentException если форма выхода не соответствует numClasses.
     */
    fun decode(
        output: Array<Array<FloatArray>>,
        numClasses: Int,
        confidenceThreshold: Float,
        inputSize: Int,
        boxesNormalized: Boolean = false,
    ): List<YoloDetection> {
        require(output.size == 1) {
            "Ожидается batch = 1, получено измерений: ${output.size}"
        }
        val channels = numClasses + 4
        val first = output[0]
        require(first.isNotEmpty()) { "Пустой выход модели" }
        val dim1 = first.size
        val dim2 = first.first().size
        require(first.all { it.size == dim2 }) { "Неровный тензор выхода модели" }

        val channelsFirst = when {
            dim1 == channels -> true
            dim2 == channels -> false
            else -> throw IllegalArgumentException(
                "Неожиданная форма выхода модели: [1, $dim1, $dim2]. " +
                    "Ожидается [1, $channels, N] или [1, N, $channels] (4 + numClasses). " +
                    "Если модель экспортирована со встроенным NMS, нужен другой постпроцессинг.",
            )
        }

        val anchors = if (channelsFirst) dim2 else dim1
        val maxCoordinate = inputSize.toFloat()
        val coordinateScale = if (boxesNormalized) maxCoordinate else 1f
        val detections = ArrayList<YoloDetection>()

        for (i in 0 until anchors) {
            fun value(channel: Int): Float =
                if (channelsFirst) output[0][channel][i] else output[0][i][channel]

            var bestClass = -1
            var bestScore = Float.NEGATIVE_INFINITY
            for (classIndex in 0 until numClasses) {
                val score = value(4 + classIndex)
                if (score > bestScore) {
                    bestScore = score
                    bestClass = classIndex
                }
            }
            if (bestClass < 0 || bestScore < confidenceThreshold) continue

            val cx = value(0) * coordinateScale
            val cy = value(1) * coordinateScale
            val width = value(2) * coordinateScale
            val height = value(3) * coordinateScale
            if (width <= 0f || height <= 0f) continue

            // xywh (центр) → xyxy и обрезка по границам входа.
            val left = (cx - width / 2f).coerceIn(0f, maxCoordinate)
            val top = (cy - height / 2f).coerceIn(0f, maxCoordinate)
            val right = (cx + width / 2f).coerceIn(0f, maxCoordinate)
            val bottom = (cy + height / 2f).coerceIn(0f, maxCoordinate)
            if (right <= left || bottom <= top) continue

            detections.add(
                YoloDetection(
                    classId = bestClass,
                    confidence = bestScore,
                    left = left,
                    top = top,
                    right = right,
                    bottom = bottom,
                ),
            )
        }

        return detections
    }

    /**
     * Убирает почти совпадающие боксы разных классов (например, одна и та же карта
     * предсказана как 7♠ и 6♠): из пары с IoU выше [iouThreshold] остаётся более уверенный.
     * Вызывается после class-aware NMS, чтобы не подавлять соседние карты с частичным перекрытием.
     */
    fun suppressCrossClassDuplicates(
        detections: List<YoloDetection>,
        iouThreshold: Float = 0.7f,
    ): List<YoloDetection> {
        val sorted = detections.sortedByDescending { it.confidence }
        val kept = ArrayList<YoloDetection>(sorted.size)
        for (candidate in sorted) {
            val hasMoreConfidentTwin = kept.any { other ->
                other.classId != candidate.classId && iou(other, candidate) > iouThreshold
            }
            if (!hasMoreConfidentTwin) kept.add(candidate)
        }
        return kept
    }

    /**
     * NMS: результат отсортирован по убыванию уверенности.
     *
     * @param classAgnostic false — class-aware NMS, как в YOLOv8 (подавляются только боксы
     * одного класса); true — бокс подавляется любым более уверенным пересекающимся боксом
     * другого класса (полезно для карт: один уголок не должен получать два разных класса).
     */
    fun nms(
        detections: List<YoloDetection>,
        iouThreshold: Float,
        classAgnostic: Boolean = false,
    ): List<YoloDetection> {
        val sorted = detections.sortedByDescending { it.confidence }
        val selected = ArrayList<YoloDetection>()

        for (candidate in sorted) {
            val suppressed = selected.any { kept ->
                (classAgnostic || kept.classId == candidate.classId) &&
                    iou(kept, candidate) > iouThreshold
            }
            if (!suppressed) selected.add(candidate)
        }
        return selected
    }

    /** Intersection over Union двух прямоугольников. */
    fun iou(a: YoloDetection, b: YoloDetection): Float {
        val interLeft = max(a.left, b.left)
        val interTop = max(a.top, b.top)
        val interRight = min(a.right, b.right)
        val interBottom = min(a.bottom, b.bottom)
        val interWidth = (interRight - interLeft).coerceAtLeast(0f)
        val interHeight = (interBottom - interTop).coerceAtLeast(0f)
        val intersection = interWidth * interHeight

        val areaA = (a.right - a.left).coerceAtLeast(0f) * (a.bottom - a.top).coerceAtLeast(0f)
        val areaB = (b.right - b.left).coerceAtLeast(0f) * (b.bottom - b.top).coerceAtLeast(0f)
        val union = areaA + areaB - intersection
        return if (union <= 0f) 0f else intersection / union
    }
}
