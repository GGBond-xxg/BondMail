package com.bond.mail.ui.motion

/** Positive deltas advance into content; negative deltas return towards its start. */
internal class ChromeScrollPolicy(private val hideThreshold: Float, private val revealThreshold: Float) {
    private var accumulated = 0f
    private var direction = 0

    fun reset() { accumulated = 0f; direction = 0 }

    fun scroll(
        delta: Float,
        visible: Boolean,
        atStart: Boolean = false,
        scrollRange: Float = Float.POSITIVE_INFINITY,
    ): Boolean {
        // A short page must keep its controls, including when content shrinks after loading.
        if (scrollRange < hideThreshold || atStart) { reset(); return true }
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
