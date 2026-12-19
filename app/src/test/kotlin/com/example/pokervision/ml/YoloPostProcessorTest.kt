package com.example.pokervision.ml

import com.example.pokervision.model.Card
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** JUnit4-тесты чистой логики постпроцессинга YOLOv8 (без Android и TFLite). */
class YoloPostProcessorTest {

    private fun detection(
        classId: Int = 0,
        confidence: Float = 0.9f,
        left: Float = 0f,
        top: Float = 0f,
        right: Float = 10f,
        bottom: Float = 10f,
    ) = YoloDetection(classId, confidence, left, top, right, bottom)

    @Test
    fun decode_channelsFirst_picksBestClassAndFiltersByConfidence() {
        // Форма [1, 4 + 2, 2]: каналы [cx, cy, w, h, class0, class1], два якоря.
        val output = Array(1) { Array(6) { FloatArray(2) } }

        // Якорь 0: уверенность 0.9 у класса 1, бокс (100, 100, 40, 20).
        output[0][0][0] = 100f
        output[0][1][0] = 100f
        output[0][2][0] = 40f
        output[0][3][0] = 20f
        output[0][4][0] = 0.1f
        output[0][5][0] = 0.9f

        // Якорь 1: обе уверенности ниже порога 0.5.
        output[0][0][1] = 50f
        output[0][1][1] = 60f
        output[0][2][1] = 20f
        output[0][3][1] = 20f
        output[0][4][1] = 0.2f
        output[0][5][1] = 0.1f

        val detections = YoloPostProcessor.decode(
            output = output,
            numClasses = 2,
            confidenceThreshold = 0.5f,
            inputSize = 640,
        )

        assertEquals(1, detections.size)
        val detection = detections.single()
        assertEquals(1, detection.classId)
        assertEquals(0.9f, detection.confidence, 0.0001f)
        assertEquals(80f, detection.left, 0.0001f)
        assertEquals(90f, detection.top, 0.0001f)
        assertEquals(120f, detection.right, 0.0001f)
        assertEquals(110f, detection.bottom, 0.0001f)
    }

    @Test
    fun decode_channelsLast_returnsSameResult() {
        // Та же детекция в форме [1, 2, 4 + 2]: [cx, cy, w, h, class0, class1] на якорь.
        val output = Array(1) { Array(2) { FloatArray(6) } }

        output[0][0][0] = 100f
        output[0][0][1] = 100f
        output[0][0][2] = 40f
        output[0][0][3] = 20f
        output[0][0][4] = 0.1f
        output[0][0][5] = 0.9f

        output[0][1][0] = 50f
        output[0][1][1] = 60f
        output[0][1][2] = 20f
        output[0][1][3] = 20f
        output[0][1][4] = 0.2f
        output[0][1][5] = 0.1f

        val detections = YoloPostProcessor.decode(
            output = output,
            numClasses = 2,
            confidenceThreshold = 0.5f,
            inputSize = 640,
        )

        assertEquals(1, detections.size)
        val detection = detections.single()
        assertEquals(1, detection.classId)
        assertEquals(0.9f, detection.confidence, 0.0001f)
        assertEquals(80f, detection.left, 0.0001f)
        assertEquals(90f, detection.top, 0.0001f)
        assertEquals(120f, detection.right, 0.0001f)
        assertEquals(110f, detection.bottom, 0.0001f)
    }

    @Test
    fun decode_clampsBoxesToInputBounds_andSkipsDegenerateBoxes() {
        // [1, 4 + 1, 3]: один класс, три якоря.
        val output = Array(1) { Array(5) { FloatArray(3) } }

        // Якорь 0 выходит за левый верхний край.
        output[0][0][0] = 5f
        output[0][1][0] = 5f
        output[0][2][0] = 40f
        output[0][3][0] = 40f
        output[0][4][0] = 0.8f

        // Якорь 1 выходит за правый нижний край.
        output[0][0][1] = 635f
        output[0][1][1] = 630f
        output[0][2][1] = 40f
        output[0][3][1] = 60f
        output[0][4][1] = 0.7f

        // Якорь 2 с нулевой шириной должен быть отброшен.
        output[0][0][2] = 100f
        output[0][1][2] = 100f
        output[0][2][2] = 0f
        output[0][3][2] = 20f
        output[0][4][2] = 0.99f

        val detections = YoloPostProcessor.decode(
            output = output,
            numClasses = 1,
            confidenceThreshold = 0.5f,
            inputSize = 640,
        )

        assertEquals(2, detections.size)
        assertEquals(0f, detections[0].left, 0.0001f)
        assertEquals(0f, detections[0].top, 0.0001f)
        assertEquals(25f, detections[0].right, 0.0001f)
        assertEquals(25f, detections[0].bottom, 0.0001f)

        assertEquals(615f, detections[1].left, 0.0001f)
        assertEquals(600f, detections[1].top, 0.0001f)
        assertEquals(640f, detections[1].right, 0.0001f)
        assertEquals(640f, detections[1].bottom, 0.0001f)
    }

    @Test
    fun decode_unexpectedShape_throwsWithClearMessage() {
        // 4 + 2 = 6 каналов, а в тензоре [1, 5, 4] ни одно измерение не равно 6.
        val output = Array(1) { Array(5) { FloatArray(4) } }

        val error = assertThrows(IllegalArgumentException::class.java) {
            YoloPostProcessor.decode(
                output = output,
                numClasses = 2,
                confidenceThreshold = 0.35f,
                inputSize = 640,
            )
        }
        assertTrue(error.message.orEmpty().contains("Неожиданная форма выхода"))
    }

    @Test
    fun nms_suppressesOverlappingBoxesOfSameClass() {
        val best = detection(classId = 0, confidence = 0.9f, left = 0f, top = 0f, right = 10f, bottom = 10f)
        val duplicate = detection(classId = 0, confidence = 0.8f, left = 0f, top = 0f, right = 10f, bottom = 10f)
        val other = detection(classId = 0, confidence = 0.7f, left = 20f, top = 20f, right = 30f, bottom = 30f)

        val result = YoloPostProcessor.nms(listOf(duplicate, other, best), iouThreshold = 0.45f)

        assertEquals(listOf(best, other), result)
    }

    @Test
    fun nms_isClassAware_keepsOverlappingBoxesOfDifferentClasses() {
        val classZero = detection(classId = 0, confidence = 0.9f, left = 0f, top = 0f, right = 10f, bottom = 10f)
        val classOne = detection(classId = 1, confidence = 0.8f, left = 0f, top = 0f, right = 10f, bottom = 10f)
        val duplicateZero = detection(classId = 0, confidence = 0.7f, left = 0f, top = 0f, right = 10f, bottom = 10f)

        val result = YoloPostProcessor.nms(
            listOf(classZero, classOne, duplicateZero),
            iouThreshold = 0.45f,
        )

        assertEquals(listOf(classZero, classOne), result)
    }

    @Test
    fun nms_respectsIouThreshold() {
        // Пересечение 50, объединение 150, IoU = 1/3 ≈ 0.3333.
        val first = detection(confidence = 0.9f, left = 0f, top = 0f, right = 10f, bottom = 10f)
        val second = detection(confidence = 0.8f, left = 5f, top = 0f, right = 15f, bottom = 10f)

        val suppressed = YoloPostProcessor.nms(listOf(first, second), iouThreshold = 0.3f)
        assertEquals(listOf(first), suppressed)

        val kept = YoloPostProcessor.nms(listOf(first, second), iouThreshold = 0.4f)
        assertEquals(listOf(first, second), kept)
    }

    @Test
    fun iou_handlesIdenticalAndDisjointBoxes() {
        val a = detection(left = 0f, top = 0f, right = 10f, bottom = 10f)
        val disjoint = detection(left = 20f, top = 20f, right = 30f, bottom = 30f)

        assertEquals(1f, YoloPostProcessor.iou(a, a), 0.0001f)
        assertEquals(0f, YoloPostProcessor.iou(a, disjoint), 0.0001f)
    }

    @Test
    fun decode_normalizedBoxes_scalesCoordinatesToInputSize() {
        // Форма [1, 4 + 2, 1]: координаты нормированы в 0..1, как в экспорте Ultralytics 8.4.82.
        val output = Array(1) { Array(6) { FloatArray(1) } }
        output[0][0][0] = 0.25f // cx
        output[0][1][0] = 0.50f // cy
        output[0][2][0] = 0.10f // w
        output[0][3][0] = 0.20f // h
        output[0][4][0] = 0.1f
        output[0][5][0] = 0.9f

        val detections = YoloPostProcessor.decode(
            output = output,
            numClasses = 2,
            confidenceThreshold = 0.5f,
            inputSize = 640,
            boxesNormalized = true,
        )

        val detection = detections.single()
        assertEquals(1, detection.classId)
        assertEquals(0.9f, detection.confidence, 0.0001f)
        assertEquals(128f, detection.left, 0.01f)   // (0.25 - 0.05) * 640
        assertEquals(256f, detection.top, 0.01f)    // (0.50 - 0.10) * 640
        assertEquals(192f, detection.right, 0.01f)  // (0.25 + 0.05) * 640
        assertEquals(384f, detection.bottom, 0.01f) // (0.50 + 0.10) * 640
    }

    @Test
    fun nms_classAgnostic_suppressesOverlappingBoxOfDifferentClass() {
        val classZero = detection(classId = 0, confidence = 0.9f, left = 0f, top = 0f, right = 10f, bottom = 10f)
        val classOne = detection(classId = 1, confidence = 0.7f, left = 1f, top = 1f, right = 11f, bottom = 11f)

        val classAware = YoloPostProcessor.nms(listOf(classZero, classOne), iouThreshold = 0.45f)
        assertEquals(listOf(classZero, classOne), classAware)

        val agnostic = YoloPostProcessor.nms(
            listOf(classZero, classOne),
            iouThreshold = 0.45f,
            classAgnostic = true,
        )
        assertEquals(listOf(classZero), agnostic)
    }

    @Test
    fun suppressCrossClassDuplicates_dropsLowerConfidenceTwinOfSameCard() {
        val jack = detection(classId = 40, confidence = 0.9f, left = 10f, top = 10f, right = 100f, bottom = 100f)
        val king = detection(classId = 44, confidence = 0.8f, left = 11f, top = 11f, right = 101f, bottom = 101f)

        val result = YoloPostProcessor.suppressCrossClassDuplicates(listOf(king, jack), iouThreshold = 0.7f)

        assertEquals(listOf(jack), result)
    }

    @Test
    fun suppressCrossClassDuplicates_keepsPartlyOverlappingDifferentCards() {
        val first = detection(classId = 40, confidence = 0.9f, left = 0f, top = 0f, right = 10f, bottom = 10f)
        // Пересечение 5×10 = 50, объединение 150 → IoU = 1/3 < 0.7.
        val second = detection(classId = 44, confidence = 0.8f, left = 5f, top = 0f, right = 15f, bottom = 10f)

        val result = YoloPostProcessor.suppressCrossClassDuplicates(listOf(first, second), iouThreshold = 0.7f)

        assertEquals(listOf(first, second), result)
    }

    @Test
    fun classIndexToCard_matchesPlayingCardsDatasetOrder() {
        // data.yaml датасета Playing Cards (v3):
        // 10C, 10D, 10H, 10S, 2C, 2D, 2H, 2S, ..., 9C..9S, AC..AS, JC..JS, KC..KS, QC..QS.
        assertEquals(52, YoloPostProcessor.classCards.size)
        assertEquals(52, YoloPostProcessor.classCards.distinct().size)

        assertEquals(Card(Rank.TEN, Suit.CLUBS), YoloPostProcessor.classIndexToCard(0))
        assertEquals(Card(Rank.TEN, Suit.SPADES), YoloPostProcessor.classIndexToCard(3))
        assertEquals(Card(Rank.TWO, Suit.CLUBS), YoloPostProcessor.classIndexToCard(4))
        assertEquals(Card(Rank.TWO, Suit.SPADES), YoloPostProcessor.classIndexToCard(7))
        assertEquals(Card(Rank.NINE, Suit.CLUBS), YoloPostProcessor.classIndexToCard(32))
        assertEquals(Card(Rank.NINE, Suit.SPADES), YoloPostProcessor.classIndexToCard(35))
        assertEquals(Card(Rank.ACE, Suit.CLUBS), YoloPostProcessor.classIndexToCard(36))
        assertEquals(Card(Rank.ACE, Suit.SPADES), YoloPostProcessor.classIndexToCard(39))
        assertEquals(Card(Rank.JACK, Suit.CLUBS), YoloPostProcessor.classIndexToCard(40))
        assertEquals(Card(Rank.JACK, Suit.SPADES), YoloPostProcessor.classIndexToCard(43))
        assertEquals(Card(Rank.KING, Suit.CLUBS), YoloPostProcessor.classIndexToCard(44))
        assertEquals(Card(Rank.KING, Suit.SPADES), YoloPostProcessor.classIndexToCard(47))
        assertEquals(Card(Rank.QUEEN, Suit.CLUBS), YoloPostProcessor.classIndexToCard(48))
        assertEquals(Card(Rank.QUEEN, Suit.SPADES), YoloPostProcessor.classIndexToCard(51))

        assertNull(YoloPostProcessor.classIndexToCard(-1))
        assertNull(YoloPostProcessor.classIndexToCard(52))
    }
}
