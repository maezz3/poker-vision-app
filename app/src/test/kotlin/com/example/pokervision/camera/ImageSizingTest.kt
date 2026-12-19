package com.example.pokervision.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** JUnit4-тесты подбора inSampleSize при JPEG-декодировании снимка. */
class ImageSizingTest {

    @Test
    fun sampleSize_12mpPhoto_isTwo() {
        assertEquals(2, calculateInSampleSize(width = 4000, height = 3000, maxSide = 2048))
    }

    @Test
    fun sampleSize_48mpPhoto_isFour() {
        assertEquals(4, calculateInSampleSize(width = 8000, height = 6000, maxSide = 2048))
    }

    @Test
    fun sampleSize_exactLimit_isOne() {
        assertEquals(1, calculateInSampleSize(width = 2048, height = 1536, maxSide = 2048))
    }

    @Test
    fun sampleSize_justOverLimit_isTwo() {
        assertEquals(2, calculateInSampleSize(width = 2049, height = 1000, maxSide = 2048))
    }

    @Test
    fun sampleSize_portraitPhoto_usesLargerSide() {
        assertEquals(2, calculateInSampleSize(width = 3000, height = 4000, maxSide = 2048))
    }

    @Test
    fun sampleSize_smallPhoto_isOne() {
        assertEquals(1, calculateInSampleSize(width = 640, height = 480, maxSide = 2048))
    }

    @Test
    fun sampleSize_invalidArguments_throw() {
        assertThrows(IllegalArgumentException::class.java) {
            calculateInSampleSize(width = 0, height = 480, maxSide = 2048)
        }
        assertThrows(IllegalArgumentException::class.java) {
            calculateInSampleSize(width = 640, height = 480, maxSide = 0)
        }
    }
}
