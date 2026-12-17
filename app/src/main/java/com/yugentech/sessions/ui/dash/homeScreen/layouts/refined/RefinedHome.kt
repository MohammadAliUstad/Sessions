package com.yugentech.sessions.ui.dash.homeScreen.layouts.refined

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.sp
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeColumnMaxWidth
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.uprightDialSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yugentech.sessions.theme.tokens.components
import com.yugentech.sessions.theme.tokens.dimensions.AppAnimations
import com.yugentech.sessions.theme.tokens.spacing
import com.yugentech.sessions.ui.components.isLandscape
import com.yugentech.sessions.ui.dash.homeScreen.components.bottomRow.SessionControlBar
import com.yugentech.sessions.ui.dash.homeScreen.components.durationSelection.SessionProgressCard
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeActions
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeLandscapeSplit
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeUi
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.minusDialMargin

/**
 * The calmer take: a status line over the task, the ring in the mode's colour, and a single plan
 * card. In landscape the task and ring take the left half, the card and buttons the right.
 */
@Composable
fun RefinedHome(ui: HomeUi, actions: HomeActions, screenHeight: Dp) {
    if (isLandscape()) {
        val margin = MaterialTheme.spacing.m
        HomeLandscapeSplit(
            screenHeight = screenHeight,
            top = { RefinedTop(ui, actions) },
            dial = { size -> RefinedDial(ui, size.minusDialMargin(margin)) }
        ) {
            RefinedCard(ui, actions)
            RefinedControls(ui, actions)
        }
        return
    }

    Column(
        modifier = Modifier
            // A phone's width at most, centred, so a tablet doesn't stretch the cards and buttons
            .widthIn(max = HomeColumnMaxWidth)
            .fillMaxWidth()
            .heightIn(min = screenHeight - 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        RefinedTop(ui, actions)
        RefinedDial(ui, uprightDialSize(MaterialTheme.components.timerSize, screenHeight))
        RefinedCard(ui, actions)
        RefinedControls(ui, actions)
    }
}

@Composable
private fun RefinedTop(ui: HomeUi, actions: HomeActions) {
    val config = ui.config
    RefinedHeader(
        isRunning = ui.isRunning,
        sessionTask = config.sessionTask,
        onTaskClick = actions.onTaskClick,
        onSoundBadgeClick = actions.onToggleAmbient,
        isAmbientEnabled = config.isAmbientEnabled,
        activeBackgroundSoundId = config.activeBackgroundSoundId
    )
}

@Composable
private fun RefinedDial(ui: HomeUi, size: Dp) {
    RefinedTimer(
        displayTime = ui.timer.currentTime.toInt(),
        selectedDuration = ui.timer.totalTime.toInt(),
        isStudying = ui.isRunning,
        currentMode = ui.mode,
        isSessionActive = ui.isSessionActive,
        errorMessage = ui.errorMessage,
        dialSize = size,
        // The clock grows and shrinks with the ring (64sp in the usual one), so it never wraps
        timeFontSize = if (size == MaterialTheme.components.timerSize) 64.sp else (size.value * 0.228f).sp
    )
}

@Composable
private fun RefinedCard(ui: HomeUi, actions: HomeActions) {
    val config = ui.config
    val fadeThrough = AppAnimations.Transitions.rememberExpressiveFadeThrough()
    AnimatedContent(
        targetState = ui.isSessionActive,
        transitionSpec = { fadeThrough() },
        label = "dashboard_swap"
    ) { showProgress ->
        if (showProgress) {
            SessionProgressCard(
                state = ui.dashboard,
                targetSets = config.targetSets,
                blockProgress = ui.blockProgress,
                isTimerRunning = ui.isRunning,
                onSkipToNext = actions.onSkip,
                cardStyle = ui.cardStyle,
                animationStyle = ui.cardAnimationStyle,
                pulse = ui.pulse
            )
        } else {
            RefinedPlanCard(
                focusDurationMinutes = config.focusDuration,
                shortBreakDurationMinutes = config.shortBreakDuration,
                onFocusClick = actions.onFocusClick,
                onShortBreakClick = actions.onShortBreakClick,
                targetSets = config.targetSets,
                longBreakDurationMinutes = config.longBreakDuration,
                setsPerLongBreak = config.setsPerLongBreak,
                longBreakEnabled = config.longBreakEnabled
            )
        }
    }
}

@Composable
private fun RefinedControls(ui: HomeUi, actions: HomeActions) {
    SessionControlBar(
        isStudying = ui.isRunning,
        isSessionActive = ui.isSessionActive,
        onStartStop = actions.onStartStop,
        onSoundClick = actions.onSoundClick,
        onSetsClick = actions.onSetsClick,
        onStopDiscard = actions.onDiscard,
        onStopSave = actions.onFinish,
        // Quiet while a session runs: play in a soft secondary tone, Discard and Finish on a
        // plain surface told apart by their icon colours; no tertiary
        playingContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        playingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        quietSideButtons = true
    )
}
