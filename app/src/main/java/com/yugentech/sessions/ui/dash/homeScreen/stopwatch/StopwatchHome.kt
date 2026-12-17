package com.yugentech.sessions.ui.dash.homeScreen.stopwatch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.yugentech.sessions.R
import com.yugentech.sessions.stopwatch.StopwatchState
import com.yugentech.sessions.theme.config.HomeLayout
import com.yugentech.sessions.theme.tokens.components
import com.yugentech.sessions.theme.tokens.spacing
import com.yugentech.sessions.ui.components.isCompactHeight
import com.yugentech.sessions.ui.components.isLandscape
import com.yugentech.sessions.ui.components.isLargeScreen
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeColumnMaxWidth
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeLandscapeSplit
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.minusDialMargin
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.taskTapArea
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.uprightDialSize

/** What the stopwatch's Home can ask for; HomeScreen decides what each one does. */
class StopwatchActions(
    val onTaskClick: () -> Unit,
    val onToggle: () -> Unit,
    val onLap: () -> Unit,
    val onFinish: () -> Unit
)

/**
 * Home in stopwatch mode, for timing single questions: the task it logs to, the dial counting
 * up, the questions so far, and the buttons. It takes the chosen layout's dial so it feels part
 * of the same app. In landscape the task and dial take the left half, the laps and buttons the
 * right, as the timer's do.
 */
@Composable
fun StopwatchHome(
    layout: HomeLayout,
    state: StopwatchState,
    task: String,
    actions: StopwatchActions,
    screenHeight: Dp
) {
    // The time now, moved on every frame while running (and left alone while paused). The dial's
    // sweep reads it as it draws; the digits and laps only change once a second.
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        now.longValue = System.currentTimeMillis()
        while (state.isRunning) {
            withFrameMillis { }
            now.longValue = System.currentTimeMillis()
        }
    }
    val elapsedMs by remember(state) { derivedStateOf { state.elapsedMs(now.longValue) } }
    val seconds by remember(state) { derivedStateOf { (elapsedMs / 1000L).toInt() } }
    val lapSeconds by remember(state) {
        derivedStateOf { ((elapsedMs - (state.laps.lastOrNull() ?: 0L)) / 1000L).toInt() }
    }
    val minuteProgress = remember(state) { { (elapsedMs % 60_000L) / 60_000f } }

    val status = when {
        state.isRunning -> stringResource(R.string.stopwatch_question, state.currentQuestion)
        !state.isIdle -> stringResource(R.string.timer_paused)
        else -> stringResource(R.string.onboarding_focus_idle)
    }

    val header = @Composable { StopwatchHeader(task, actions.onTaskClick) }
    val dial = @Composable { size: Dp ->
        StopwatchDial(
            seconds = seconds,
            minuteProgress = minuteProgress,
            isRunning = state.isRunning,
            status = status,
            layout = layout,
            size = size
        )
    }
    val laps = @Composable { height: Dp ->
        StopwatchLaps(
            lapDurationsMs = state.lapDurations,
            currentQuestion = state.currentQuestion,
            currentLapSeconds = lapSeconds,
            hasStarted = !state.isIdle,
            height = height,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
    val controls = @Composable {
        StopwatchControlBar(
            isRunning = state.isRunning,
            hasStarted = !state.isIdle,
            onToggle = actions.onToggle,
            onLap = actions.onLap,
            onFinish = actions.onFinish
        )
    }

    if (isLandscape()) {
        val margin = MaterialTheme.spacing.m
        HomeLandscapeSplit(
            screenHeight = screenHeight,
            top = header,
            // Studio's face has no margin of its own; the rings do
            dial = { size -> dial(if (layout == HomeLayout.STUDIO) size else size.minusDialMargin(margin)) }
        ) {
            // Shorter on a phone on its side, so the buttons still fit under it
            laps(if (isCompactHeight()) 132.dp else LapsCardHeight)
            controls()
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            // A phone's width at most, centred, so a tablet doesn't stretch the card and buttons
            .widthIn(max = HomeColumnMaxWidth)
            .fillMaxWidth()
            .heightIn(min = screenHeight - 1.dp)
    ) {
        // The laps card is taller than the timer's plan card, so the dial gives a little height back
        val dialSize = if (layout == HomeLayout.STUDIO) {
            val cap = if (isLargeScreen()) 420.dp else 312.dp
            min(min(maxWidth * 0.80f, cap), screenHeight * 0.40f)
        } else {
            min(uprightDialSize(MaterialTheme.components.timerSize, screenHeight), screenHeight * 0.36f)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = screenHeight - 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            header()
            dial(dialSize)
            laps(LapsCardHeight)
            controls()
        }
    }
}

/** The task the run logs to; tap to change it, any time, as on the timer. */
@Composable
private fun StopwatchHeader(task: String, onTaskClick: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 24.dp - 12.dp)
            .taskTapArea(enabled = true, onClick = onTaskClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.stopwatch_timing_for),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = task.ifBlank { stringResource(R.string.task_placeholder_enter) },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = if (task.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
            color = if (task.isBlank()) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
