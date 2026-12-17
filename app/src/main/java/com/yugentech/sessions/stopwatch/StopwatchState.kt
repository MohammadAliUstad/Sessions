package com.yugentech.sessions.stopwatch

import androidx.compose.runtime.Immutable

/** What Home shows: the Pomodoro timer, or the stopwatch for timing single questions. */
enum class HomeMode { Pomodoro, Stopwatch }

/**
 * A stopwatch kept as moments rather than ticks, so it stays right across rotation, the app
 * closing and the phone sleeping: the time banked before the last pause, when the current run
 * began (null while paused), and the total elapsed at each lap. Each lap closes one question.
 *
 * Wall-clock times, not the uptime clock, so a run survives the process (and a restart) ending.
 */
@Immutable
data class StopwatchState(
    val accumulatedMs: Long = 0L,
    val runningSince: Long? = null,
    val laps: List<Long> = emptyList()
) {
    val isRunning: Boolean get() = runningSince != null

    /** Never started, or reset: nothing to show or save. */
    val isIdle: Boolean get() = !isRunning && accumulatedMs == 0L

    fun elapsedMs(now: Long = System.currentTimeMillis()): Long =
        accumulatedMs + (runningSince?.let { (now - it).coerceAtLeast(0L) } ?: 0L)

    /** How long each finished question took, oldest first. */
    val lapDurations: List<Long>
        get() = laps.mapIndexed { index, at -> at - (laps.getOrNull(index - 1) ?: 0L) }

    /** The question being worked on now, counting from 1. */
    val currentQuestion: Int get() = laps.size + 1

    /** How long the current question has taken so far. */
    fun currentLapMs(now: Long = System.currentTimeMillis()): Long =
        (elapsedMs(now) - (laps.lastOrNull() ?: 0L)).coerceAtLeast(0L)

    /**
     * Questions to report at the end: the lapped ones, plus the last one if real time went into
     * it (not a moment's gap between the final lap and Finish).
     */
    fun questionsAtFinish(now: Long = System.currentTimeMillis()): Int =
        laps.size + if (currentLapMs(now) >= TAIL_COUNTS_MS) 1 else 0

    companion object {
        /** Shorter than this isn't logged, as with a Pomodoro block. */
        const val MIN_LOGGED_MS = 60_000L

        /** A lap needs a second at least, so a double tap doesn't make an empty question. */
        const val MIN_LAP_MS = 1_000L

        private const val TAIL_COUNTS_MS = 10_000L
    }
}
