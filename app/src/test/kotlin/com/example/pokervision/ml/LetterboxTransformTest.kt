package com.example.pokervision.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** JUnit4-тесты геометрии letterbox: расчёт полей и обратный пересчёт bbox. */
class LetterboxTransformTest {

    @Test
    fun calculate_landscape_addsVerticalPadding() {
        val transform = LetterboxTransform.calculate(
            sourceWidth = 1280,
            sourceHeight = 720,
            inputSize = 640,
        )

        assertEquals(640, transform.scaledWidth)
        assertEquals(360, transform.scaledHeight)
        assertEquals(0, transform.padLeft)
        assertEquals(140, transform.padTop)
        assertEquals(0, transform.padRight)
        assertEquals(140, transform.padBottom)
    }

    @Test
    fun calculate_portrait_addsHorizontalPadding() {
        val transform = LetterboxTransform.calculate(
            sourceWidth = 480,
            sourceHeight = 640,
            inputSize = 640,
        )

        assertEquals(480, transform.scaledWidth)
        assertEquals(640, transform.scaledHeight)
        assertEquals(80, transform.padLeft)
        assertEquals(0, transform.padTop)
        assertEquals(80, transform.padRight)
        assertEquals(0, transform.padBottom)
    }

    @Test
    fun calculate_square_hasNoPadding() {
        val transform = LetterboxTransform.calculate(640, 640, 640)

        assertEquals(640, transform.scaledWidth)
        assertEquals(640, transform.scaledHeight)
        assertEquals(0, transform.padLeft)
        assertEquals(0, transform.padTop)
    }

    @Test
    fun calculate_upscalesSmallLandscape() {
        val transform = LetterboxTransform.calculate(320, 240, 640)

        assertEquals(640, transform.scaledWidth)
        assertEquals(480, transform.scaledHeight)
        assertEquals(0, transform.padLeft)
        assertEquals(80, transform.padTop)
    }

    @Test
    fun calculate_invalidDimensions_throw() {
        assertThrows(IllegalArgumentException::class.java) {
            LetterboxTransform.calculate(0, 720, 640)
        }
        assertThrows(IllegalArgumentException::class.java) {
            LetterboxTransform.calculate(1280, 720, 0)
        }
    }

    @Test
    fun mapBoxToSource_invertsLandscapeLetterbox() {
        // 1280×720 → 640×360 с полями по 140 сверху и снизу; масштаб 0.5.
        val transform = LetterboxTransform.calculate(1280, 720, 640)
        val detection = YoloDetection(
            classId = 0,
            confidence = 0.9f,
            left = 160f,
            top = 200f,
            right = 320f,
            bottom = 320f,
        )

        val box = transform.mapBoxToSource(detection)!!

        assertEquals(320f, box.left, 0.001f)
        assertEquals(120f, box.top, 0.001f)
        assertEquals(640f, box.right, 0.001f)
        assertEquals(360f, box.bottom, 0.001f)
    }

    @Test
    fun mapBoxToSource_invertsPortraitLetterbox() {
        // 480×640 → 480×640 с полями по 80 слева и справа; масштаб 1.0.
        val transform = LetterboxTransform.calculate(480, 640, 640)
        val detection = YoloDetection(
            classId = 0,
            confidence = 0.8f,
            left = 100f,
            top = 50f,
            right = 400f,
            bottom = 300f,
        )

        val box = transform.mapBoxToSource(detection)!!

        assertEquals(20f, box.left, 0.001f)
        assertEquals(50f, box.top, 0.001f)
        assertEquals(320f, box.right, 0.001f)
        assertEquals(300f, box.bottom, 0.001f)
    }

    @Test
    fun mapBoxToSource_clampsPartiallyOutOfBoundsBox() {
        val transform = LetterboxTransform.calculate(1280, 720, 640)
        val detection = YoloDetection(
            classId = 0,
            confidence = 0.9f,
            left = 0f,
            top = 100f,
            right = 640f,
            bottom = 200f,
        )

        val box = transform.mapBoxToSource(detection)!!

        assertEquals(0f, box.left, 0.001f)
        assertEquals(0f, box.top, 0.001f)
        assertEquals(1280f, box.right, 0.001f)
        assertEquals(120f, box.bottom, 0.001f)
    }

    @Test
    fun mapBoxToSource_returnsNullForBoxEntirelyInPadding() {
        val transform = LetterboxTransform.calculate(1280, 720, 640)
        val detection = YoloDetection(
            classId = 0,
            confidence = 0.9f,
            left = 100f,
            top = 20f,
            right = 200f,
            bottom = 100f,
        )

        assertNull(transform.mapBoxToSource(detection))
    }
}
