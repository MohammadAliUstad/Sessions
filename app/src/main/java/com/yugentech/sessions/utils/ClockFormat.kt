package com.yugentech.sessions.utils

import java.util.Locale

/**
 * A countdown's time on a clock face: "MM:SS" under an hour, and "H:MM:SS" from an hour up, so a
 * long block (a 3-hour practice paper) reads as 2:59:59 rather than 179:59.
 */
fun formatClock(seconds: Int): String {
    val total = seconds.coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val secs = total % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, secs)
    }
}

/**
 * How much to shrink a clock's text so [formatClock]'s longer "H:MM:SS" fits where "MM:SS" was
 * sized to: the same width for seven characters as for five.
 */
fun clockTextScale(seconds: Int): Float = if (seconds >= 3600) 5f / 7f else 1f
