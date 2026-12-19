package com.example.pokervision.camera

import com.example.pokervision.model.Card
import kotlin.math.exp

/** Карта для отрисовки real-time overlay: нормализованный бокс, уверенность и прозрачность. */
data class LiveOverlayCard(
    val card: Card,
    val confidence: Float,
    val box: NormalizedBox,
    val alpha: Float = 1f,
)

/**
 * Сглаживает real-time рамки между кадрами детекции:
 * - позиция/размер и уверенность экспоненциально приближаются к новым детекциям;
 * - новая карта плавно проявляется, пропавшая — плавно исчезает.
 *
 * Вызывается каждый кадр отрисовки (60 fps) с временем [dtSeconds] с прошлого вызова,
 * поэтому даже при детекции ~5–10 раз в секунду движение рамок остаётся плавным.
 */
class LiveOverlaySmoother(
    private val positionTauSeconds: Float = DEFAULT_POSITION_TAU_SECONDS,
    private val fadeInSeconds: Float = DEFAULT_FADE_IN_SECONDS,
    private val fadeOutSeconds: Float = DEFAULT_FADE_OUT_SECONDS,
) {
    init {
        require(positionTauSeconds > 0f) { "positionTauSeconds должен быть > 0" }
        require(fadeInSeconds > 0f) { "fadeInSeconds должен быть > 0" }
        require(fadeOutSeconds > 0f) { "fadeOutSeconds должен быть > 0" }
    }

    private val current = LinkedHashMap<Card, LiveOverlayCard>()

    /**
     * Обновляет сглаженные рамки по последним [targets] за [dtSeconds] секунд.
     * Возвращает карты для отрисовки (включая плавно исчезающие).
     */
    fun update(targets: List<LiveOverlayCard>, dtSeconds: Float): List<LiveOverlayCard> {
        if (targets.isEmpty() && current.isEmpty()) return emptyList()

        val dt = dtSeconds.coerceIn(0f, MAX_FRAME_DT_SECONDS)
        val moveAlpha = if (dt <= 0f) 1f else 1f - exp(-dt / positionTauSeconds)
        val targetsByCard = targets.associateBy { it.card }
        val next = LinkedHashMap<Card, LiveOverlayCard>()

        targetsByCard.forEach { (card, target) ->
            val previous = current[card]
            if (previous == null) {
                next[card] = target.copy(alpha = INITIAL_FADE_IN_ALPHA)
            } else {
                next[card] = LiveOverlayCard(
                    card = card,
                    confidence = lerp(previous.confidence, target.confidence, moveAlpha),
                    box = NormalizedBox(
                        left = lerp(previous.box.left, target.box.left, moveAlpha),
                        top = lerp(previous.box.top, target.box.top, moveAlpha),
                        right = lerp(previous.box.right, target.box.right, moveAlpha),
                        bottom = lerp(previous.box.bottom, target.box.bottom, moveAlpha),
                    ),
                    alpha = (previous.alpha + dt / fadeInSeconds).coerceAtMost(1f),
                )
            }
        }

        current.forEach { (card, previous) ->
            if (card !in targetsByCard) {
                val alpha = previous.alpha - dt / fadeOutSeconds
                if (alpha > MIN_VISIBLE_ALPHA) {
                    next[card] = previous.copy(alpha = alpha)
                }
            }
        }

        current.clear()
        current.putAll(next)
        return next.values.toList()
    }

    /** Сбрасывает сглаженное состояние (например, при смене ориентации). */
    fun clear() {
        current.clear()
    }

    private fun lerp(from: Float, to: Float, fraction: Float): Float =
        from + (to - from) * fraction

    companion object {
        const val DEFAULT_POSITION_TAU_SECONDS: Float = 0.09f
        const val DEFAULT_FADE_IN_SECONDS: Float = 0.14f
        const val DEFAULT_FADE_OUT_SECONDS: Float = 0.20f
        const val INITIAL_FADE_IN_ALPHA: Float = 0.35f
        const val MIN_VISIBLE_ALPHA: Float = 0.02f
        private const val MAX_FRAME_DT_SECONDS: Float = 0.1f
    }
}
