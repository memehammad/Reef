package dev.pranav.reef.util

/** Pure rules for how long a Mindful Launch unlock may last. */
object MindfulUnlockPolicy {
    const val DEFAULT_MAX_MINUTES = 10
    const val MIN_MAX_MINUTES = 1
    const val MAX_MAX_MINUTES = 120

    private val QUICK_OPTIONS = listOf(1, 2, 5, 10, 15, 30, 45, 60, 90, 120)

    fun coerceMax(maxMinutes: Int): Int = maxMinutes.coerceIn(MIN_MAX_MINUTES, MAX_MAX_MINUTES)

    fun clampMinutes(requested: Int, maxMinutes: Int): Int =
        requested.coerceIn(1, coerceMax(maxMinutes))

    /** Up to six quick-pick values, all within the max, always including the max itself. */
    fun quickOptions(maxMinutes: Int): List<Int> {
        val max = coerceMax(maxMinutes)
        val below = QUICK_OPTIONS.filter { it < max }.takeLast(5)
        return below + max
    }

    fun defaultSelection(maxMinutes: Int): Int = clampMinutes(DEFAULT_MAX_MINUTES, maxMinutes)
}
