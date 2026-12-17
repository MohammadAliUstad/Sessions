package com.yugentech.sessions.ui.dash.homeScreen.stopwatch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.sessions.R
import com.yugentech.sessions.utils.formatClock
import kotlin.math.abs

/** The laps card's usual height: fixed, so nothing around it moves as questions are added. */
val LapsCardHeight = 184.dp

/**
 * One row per question, newest on top: the one being timed now (counting live, in the accent),
 * then each finished one with how it compares to the average: quicker in the tertiary tone,
 * slower in a muted one. Before the first lap, a short hint at how laps work.
 */
@Composable
fun StopwatchLaps(
    lapDurationsMs: List<Long>,
    currentQuestion: Int,
    currentLapSeconds: Int,
    hasStarted: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = LapsCardHeight
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        AnimatedContent(
            targetState = lapDurationsMs.isEmpty(),
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
            label = "lapsEmpty"
        ) { empty ->
            if (empty) {
                EmptyLaps(hasStarted, currentLapSeconds)
            } else {
                LapList(lapDurationsMs, currentQuestion, currentLapSeconds)
            }
        }
    }
}

@Composable
private fun EmptyLaps(hasStarted: Boolean, currentLapSeconds: Int) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Flag,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (hasStarted) {
                stringResource(R.string.stopwatch_question_timer, 1, formatClock(currentLapSeconds))
            } else {
                stringResource(R.string.stopwatch_empty_title)
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.stopwatch_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LapList(lapDurationsMs: List<Long>, currentQuestion: Int, currentLapSeconds: Int) {
    val average = lapDurationsMs.average().toLong()
    Column(modifier = Modifier.padding(top = 16.dp, start = 20.dp, end = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralStringResource(R.plurals.stopwatch_questions, lapDurationsMs.size, lapDurationsMs.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.stopwatch_average, formatClock((average / 1000L).toInt())),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Newest first: the live question, then the finished ones from the latest back
        val finished = lapDurationsMs.mapIndexed { index, ms -> index + 1 to ms }.asReversed()
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item(key = "current") {
                LapRow(
                    label = stringResource(R.string.stopwatch_question_short, currentQuestion),
                    time = formatClock(currentLapSeconds),
                    delta = null,
                    deltaColor = Color.Unspecified,
                    live = true
                )
            }
            items(finished, key = { it.first }) { (number, ms) ->
                val diffSeconds = ((ms - average) / 1000L).toInt()
                // Only once there's an average to speak of, and a real difference from it
                val showDelta = lapDurationsMs.size >= 2 && diffSeconds != 0
                LapRow(
                    label = stringResource(R.string.stopwatch_question_short, number),
                    time = formatClock((ms / 1000L).toInt()),
                    delta = if (showDelta) {
                        (if (diffSeconds < 0) "−" else "+") + formatClock(abs(diffSeconds))
                    } else {
                        null
                    },
                    deltaColor = if (diffSeconds < 0) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    live = false
                )
            }
        }
    }
}

@Composable
private fun LapRow(label: String, time: String, delta: String?, deltaColor: Color, live: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (live) FontWeight.SemiBold else FontWeight.Normal,
            color = if (live) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (delta != null) {
                Text(
                    text = delta,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = deltaColor
                )
            }
        }
        Text(
            text = time,
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (live) FontWeight.SemiBold else FontWeight.Medium,
            color = if (live) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(88.dp)
        )
    }
}
