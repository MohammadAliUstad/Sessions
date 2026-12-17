package com.yugentech.sessions.ui.dash.homeScreen.layouts

import androidx.compose.foundation.layout.widthIn
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeColumnMaxWidth
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.uprightDialSize
import com.yugentech.sessions.R
import androidx.compose.ui.res.stringResource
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
import com.yugentech.sessions.theme.tokens.spacing
import com.yugentech.sessions.ui.components.isLandscape
import com.yugentech.sessions.ui.dash.homeScreen.components.bottomRow.SessionControlBar
import com.yugentech.sessions.ui.dash.homeScreen.components.durationSelection.SessionConfigCard
import com.yugentech.sessions.ui.dash.homeScreen.components.durationSelection.SessionProgressCard
import com.yugentech.sessions.ui.dash.homeScreen.components.middle.TimerDisplay
import com.yugentech.sessions.ui.dash.homeScreen.components.topRow.SessionHeader
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeActions
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeLandscapeSplit
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeUi
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.minusDialMargin

/**
 * The original Home, exactly as it was: header chips, wavy ring, plan or progress card, button
 * group. In landscape the task and ring take the left half, the card and buttons the right.
 */
@Composable
fun ClassicHome(ui: HomeUi, actions: HomeActions, screenHeight: Dp) {
    if (isLandscape()) {
        val margin = MaterialTheme.spacing.m
        HomeLandscapeSplit(
            screenHeight = screenHeight,
            top = { ClassicHeader(ui, actions) },
            dial = { size -> ClassicTimer(ui, size.minusDialMargin(margin)) }
        ) {
            ClassicCard(ui, actions)
            ClassicControls(ui, actions)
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
        ClassicHeader(ui, actions)
        ClassicTimer(ui, uprightDialSize(MaterialTheme.components.timerSize, screenHeight))
        ClassicCard(ui, actions)
        ClassicControls(ui, actions)
    }
}

@Composable
private fun ClassicHeader(ui: HomeUi, actions: HomeActions) {
    val config = ui.config
    SessionHeader(
        isRunning = ui.isRunning,
        sessionTask = config.sessionTask,
        onTaskClick = actions.onTaskClick,
        onSoundBadgeClick = actions.onToggleAmbient,
        isAmbientEnabled = config.isAmbientEnabled,
        activeBackgroundSoundId = config.activeBackgroundSoundId
    )
}

@Composable
private fun ClassicTimer(ui: HomeUi, size: Dp) {
    TimerDisplay(
        displayTime = ui.timer.currentTime.toInt(),
        selectedDuration = ui.timer.totalTime.toInt(),
        isStudying = ui.isRunning,
        currentMode = ui.mode,
        idleLabel = ui.errorMessage ?: stringResource(R.string.timer_idle_classic),
        size = size
    )
}

@Composable
private fun ClassicCard(ui: HomeUi, actions: HomeActions) {
    val config = ui.config
    AnimatedContent(targetState = ui.isSessionActive, label = "dashboard_swap") { showProgress ->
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
            SessionConfigCard(
                focusDurationMinutes = config.focusDuration,
                shortBreakDurationMinutes = config.shortBreakDuration,
                onFocusClick = actions.onFocusClick,
                onShortBreakClick = actions.onShortBreakClick
            )
        }
    }
}

@Composable
private fun ClassicControls(ui: HomeUi, actions: HomeActions) {
    SessionControlBar(
        isStudying = ui.isRunning,
        isSessionActive = ui.isSessionActive,
        onStartStop = actions.onStartStop,
        onSoundClick = actions.onSoundClick,
        onSetsClick = actions.onSetsClick,
        onStopDiscard = actions.onDiscard,
        onStopSave = actions.onFinish
    )
}
