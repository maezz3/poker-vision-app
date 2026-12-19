package com.example.pokervision.camera

import com.example.pokervision.model.Card
import com.example.pokervision.model.Rank
import com.example.pokervision.model.Suit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** JUnit4-тесты сглаживания real-time рамок. */
class LiveOverlaySmootherTest {

    private val card = Card(Rank.ACE, Suit.SPADES)
    private val box = NormalizedBox(0.1f, 0.2f, 0.3f, 0.4f)

    private fun target(left: Float, top: Float, right: Float, bottom: Float, conf: Float = 0.9f) =
        LiveOverlayCard(card, conf, NormalizedBox(left, top, right, bottom))

    @Test
    fun update_firstAppearance_fadesInAndKeepsTargetBox() {
        val smoother = LiveOverlaySmoother()

        val first = smoother.update(listOf(target(0.1f, 0.2f, 0.3f, 0.4f)), dtSeconds = 0.016f).single()
        assertEquals(0.1f, first.box.left, 0.0001f)
        assertEquals(LiveOverlaySmoother.INITIAL_FADE_IN_ALPHA, first.alpha, 0.0001f)

        val later = smoother.update(listOf(target(0.1f, 0.2f, 0.3f, 0.4f)), dtSeconds = 0.5f).single()
        assertEquals(1f, later.alpha, 0.0001f)
    }

    @Test
    fun update_boxChange_movesGraduallyTowardTarget() {
        val smoother = LiveOverlaySmoother(positionTauSeconds = 0.09f)
        smoother.update(listOf(target(0f, 0f, 0.2f, 0.2f)), dtSeconds = 0.2f)

        // Цель сдвинулась на +0.4; за один кадр 16 мс бокс должен сдвинуться лишь частично.
        val moved = smoother.update(listOf(target(0.4f, 0.4f, 0.6f, 0.6f)), dtSeconds = 0.016f).single()
        assertTrue(moved.box.left > 0f)
        assertTrue(moved.box.left < 0.4f)

        repeat(60) {
            smoother.update(listOf(target(0.4f, 0.4f, 0.6f, 0.6f)), dtSeconds = 0.016f)
        }
        val settled = smoother.update(listOf(target(0.4f, 0.4f, 0.6f, 0.6f)), dtSeconds = 0.016f).single()
        assertEquals(0.4f, settled.box.left, 0.01f)
        assertEquals(0.4f, settled.box.top, 0.01f)
    }

    @Test
    fun update_missingTarget_fadesOutAndDisappears() {
        val smoother = LiveOverlaySmoother(fadeOutSeconds = 0.2f)
        smoother.update(listOf(target(0.1f, 0.2f, 0.3f, 0.4f)), dtSeconds = 0.2f)
        smoother.update(listOf(target(0.1f, 0.2f, 0.3f, 0.4f)), dtSeconds = 0.2f)

        val fading = smoother.update(emptyList(), dtSeconds = 0.05f).single()
        assertTrue(fading.alpha < 1f)
        assertTrue(fading.alpha > 0f)

        // dt ограничен 0.1 с на кадр, поэтому даём нескольким кадрам погасить рамку.
        repeat(5) { smoother.update(emptyList(), dtSeconds = 0.1f) }
        val gone = smoother.update(emptyList(), dtSeconds = 0.1f)
        assertTrue(gone.isEmpty())
    }

    @Test
    fun update_emptyTargetsAndEmptyState_returnsEmptyList() {
        val smoother = LiveOverlaySmoother()
        assertTrue(smoother.update(emptyList(), dtSeconds = 0.016f).isEmpty())
    }
}
