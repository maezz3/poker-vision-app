package com.example.pokervision.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** JUnit4-тесты геометрии наложения real-time боксов на превью (FIT_CENTER). */
class PreviewMappingTest {

    @Test
    fun fitCenterRect_tallContainerWithNarrowContent_fitsHeightAndCentersHorizontally() {
        // Контейнер 500×1000 (aspect 0.5), кадр 3:4 (0.75) — шире контейнера.
        val rect = fitCenterRect(containerWidth = 500f, containerHeight = 1000f, contentAspect = 0.75f)

        assertEquals(0f, rect.left, 0.01f)
        assertEquals(500f, rect.width, 0.01f)
        assertEquals(500f / 0.75f, rect.height, 0.01f)
        assertEquals((1000f - 500f / 0.75f) / 2f, rect.top, 0.01f)
    }

    @Test
    fun fitCenterRect_wideContainerWithSquareContent_fitsHeightAndCentersHorizontally() {
        // Контейнер 1000×500, кадр 1:1 — уже контейнера, вписываем по высоте.
        val rect = fitCenterRect(containerWidth = 1000f, containerHeight = 500f, contentAspect = 1f)

        assertEquals(250f, rect.left, 0.01f)
        assertEquals(0f, rect.top, 0.01f)
        assertEquals(500f, rect.width, 0.01f)
        assertEquals(500f, rect.height, 0.01f)
    }

    @Test
    fun fitCenterRect_wideContentInWideContainer_fitsWidth() {
        // Контейнер 1000×1000, кадр 4:3 (1.333) — шире контейнера, вписываем по ширине.
        val rect = fitCenterRect(containerWidth = 1000f, containerHeight = 1000f, contentAspect = 4f / 3f)

        assertEquals(0f, rect.left, 0.01f)
        assertEquals(750f, rect.height, 0.01f)
        assertEquals(125f, rect.top, 0.01f)
        assertEquals(1000f, rect.width, 0.01f)
    }

    @Test
    fun mapNormalized_placesBoxInsideContentRect() {
        val content = FitRect(left = 100f, top = 50f, width = 400f, height = 800f)
        val box = NormalizedBox(left = 0.25f, top = 0.5f, right = 0.75f, bottom = 1f)

        val mapped = content.mapNormalized(box)

        assertEquals(200f, mapped.left, 0.01f)
        assertEquals(450f, mapped.top, 0.01f)
        assertEquals(200f, mapped.width, 0.01f)
        assertEquals(400f, mapped.height, 0.01f)
    }

    @Test
    fun fitCenterRect_invalidArguments_throw() {
        assertThrows(IllegalArgumentException::class.java) {
            fitCenterRect(0f, 100f, 1f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            fitCenterRect(100f, 100f, 0f)
        }
    }
}
