package com.bond.mail.ui.motion

/** Positive deltas advance into content; negative deltas return towards its start. */
internal class ChromeScrollPolicy(
    private val hideThreshold: Float,
    private val revealThreshold: Float,
    private val keepVisibleForShortPages: Boolean = true,
) {
    private var accumulated = 0f
    private var direction = 0

    fun reset() { accumulated = 0f; direction = 0 }

    fun scroll(
        delta: Float,
        visible: Boolean,
        atStart: Boolean = false,
        scrollRange: Float = Float.POSITIVE_INFINITY,
    ): Boolean {
        // Lists keep their controls on short pages. Readers can also hide floating actions
        // through a deliberate edge swipe, where there is no remaining content to scroll.
        if ((keepVisibleForShortPages && scrollRange < hideThreshold) || atStart) { reset(); return true }
        if (delta == 0f) return visible
        val nextDirection = delta.compareTo(0f)
        if (direction != nextDirection) accumulated = 0f
        direction = nextDirection
        accumulated += delta
        return when {
            visible && accumulated >= hideThreshold -> { reset(); false }
            !visible && accumulated <= -revealThreshold -> { reset(); true }
            else -> visible
        }
    }
}
