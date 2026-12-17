package com.yugentech.sessions.ui.dash.homeScreen

import androidx.compose.ui.Alignment
import com.yugentech.sessions.R
import androidx.compose.ui.res.stringResource
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.yugentech.sessions.stopwatch.HomeMode
import com.yugentech.sessions.stopwatch.StopwatchState
import com.yugentech.sessions.stopwatch.StopwatchViewModel
import com.yugentech.sessions.templates.viewmodel.TemplateViewModel
import com.yugentech.sessions.timer.state.TimerMode
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.dp
import com.yugentech.sessions.ui.components.isCompactHeight
import com.yugentech.sessions.ui.dash.homeScreen.stopwatch.HomeModeMenu
import com.yugentech.sessions.ui.dash.homeScreen.stopwatch.StopwatchOptionsSheet
import com.yugentech.sessions.ui.dash.homeScreen.stopwatch.StopwatchActions
import com.yugentech.sessions.ui.dash.homeScreen.stopwatch.StopwatchFinishDialog
import com.yugentech.sessions.ui.dash.homeScreen.stopwatch.StopwatchHome
import com.yugentech.sessions.theme.config.HomeLayout
import com.yugentech.sessions.theme.viewmodel.ThemeViewModel
import com.yugentech.sessions.timer.viewmodel.TimerViewModel
import com.yugentech.sessions.ui.dash.homeScreen.components.FinishConfirmationDialog
import com.yugentech.sessions.ui.dash.homeScreen.components.dialogs.DurationPickerDialog
import com.yugentech.sessions.ui.dash.homeScreen.components.dialogs.GoalReachedDialog
import com.yugentech.sessions.ui.dash.homeScreen.components.dialogs.ReviewReminderDialog
import com.yugentech.sessions.ui.dash.homeScreen.components.dialogs.SetsSettingsSheet
import com.yugentech.sessions.ui.dash.homeScreen.components.dialogs.SoundSelectionSheet
import com.yugentech.sessions.ui.dash.homeScreen.components.dialogs.TaskSelectionSheet
import com.yugentech.sessions.ui.dash.homeScreen.layouts.ClassicHome
import com.yugentech.sessions.ui.dash.homeScreen.layouts.refined.RefinedHome
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.AliveGradient
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeActions
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.HomeUi
import com.yugentech.sessions.ui.dash.homeScreen.layouts.studio.StudioHome
import com.yugentech.sessions.ui.dash.mainScreen.components.bottomBarInset
import com.yugentech.sessions.ui.dash.mainScreen.components.topBarInset
import com.yugentech.sessions.ui.dash.util.models.ActiveDialog
import com.yugentech.sessions.utils.AppConstants
import com.yugentech.sessions.viewModels.HomeViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    timerViewModel: TimerViewModel,
    userId: String,
    templateViewModel: TemplateViewModel = koinViewModel(),
    themeViewModel: ThemeViewModel = koinViewModel(),
    stopwatchViewModel: StopwatchViewModel = koinViewModel()
) {
    val themeConfig by themeViewModel.themeConfiguration.collectAsStateWithLifecycle()
    val timerState by timerViewModel.timerState.collectAsStateWithLifecycle()
    val dashboardState by timerViewModel.dashboardState.collectAsStateWithLifecycle()
    val templates by templateViewModel.templates.collectAsStateWithLifecycle()
    val errorMessage by timerViewModel.errorMessage.collectAsStateWithLifecycle()
    val showGoalReached by timerViewModel.showGoalReachedDialog.collectAsStateWithLifecycle()
    val setsRemainingToConfirm by timerViewModel.showFinishConfirmation.collectAsStateWithLifecycle()
    val homeDataState by homeViewModel.dataState.collectAsStateWithLifecycle()
    val stopwatchState by stopwatchViewModel.state.collectAsStateWithLifecycle()
    val homeMode by stopwatchViewModel.homeMode.collectAsStateWithLifecycle()
    val stopwatchSettings by stopwatchViewModel.settings.collectAsStateWithLifecycle()
    val stopwatchMode = homeMode == HomeMode.Stopwatch

    val config = timerState.timerConfig
    val isSessionActive = !timerState.isIdle

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val context = view.context
    val scrollState = rememberScrollState()
    var activeDialog by remember { mutableStateOf(ActiveDialog.None) }
    var showStopwatchFinish by remember { mutableStateOf(false) }
    var showStopwatchOptions by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        homeViewModel.initUserData(userId)
//        homeViewModel.injectDummyData()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val inset = topBarInset
            val bottomInset = bottomBarInset
            // The space between the top bar and the floating nav dock
            val screenHeight = maxHeight - inset - bottomInset

            // The newer layouts get a living glow across the top, up under the bar; Classic stays as it was
            if (themeConfig.homeLayout != HomeLayout.CLASSIC && themeConfig.showHomeGradient) {
                // The stopwatch is always focus time, so it glows in the focus colour
                AliveGradient(
                    mode = if (stopwatchMode) TimerMode.Focus else timerState.currentMode,
                    running = if (stopwatchMode) stopwatchState.isRunning else timerState.isTimerRunning,
                    sessionActive = if (stopwatchMode) !stopwatchState.isIdle else !timerState.isIdle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxHeight * 0.45f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(top = inset, bottom = bottomInset),
                // The layouts cap their width on a tablet; this keeps them in the middle
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val ui = HomeUi(
                    timer = timerState,
                    dashboard = dashboardState,
                    errorMessage = errorMessage,
                    cardStyle = themeConfig.cardStyle,
                    cardAnimationStyle = themeConfig.cardAnimationStyle
                )
                val gesture = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                val actions = HomeActions(
                    onTaskClick = { activeDialog = ActiveDialog.TaskSelection; gesture() },
                    onToggleAmbient = { timerViewModel.toggleAmbientSound(); gesture() },
                    onFocusClick = { activeDialog = ActiveDialog.Focus; gesture() },
                    onShortBreakClick = { activeDialog = ActiveDialog.ShortBreak; gesture() },
                    onSoundClick = { activeDialog = ActiveDialog.Sound; gesture() },
                    onSetsClick = { activeDialog = ActiveDialog.SetsSettings; gesture() },
                    onStartStop = {
                        if (timerState.isTimerRunning) timerViewModel.stopTimer(view) else timerViewModel.startTimer(view)
                    },
                    onDiscard = { timerViewModel.stopAndDiscardSession() },
                    onFinish = { timerViewModel.stopAndSaveSession() },
                    onSkip = { timerViewModel.skipToNextMode() }
                )

                val stopwatchActions = StopwatchActions(
                    onTaskClick = { activeDialog = ActiveDialog.TaskSelection; gesture() },
                    // No haptic here: starting and pausing buzz through the alerts, as the timer's
                    // play button does (and following the vibration setting)
                    onToggle = { stopwatchViewModel.toggle() },
                    onLap = {
                        stopwatchViewModel.lap()
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    },
                    // Finishing a running stopwatch pauses (or ends) it, which buzzes through the
                    // stop alert; only an already paused one needs the button's own
                    onFinish = {
                        if (!stopwatchState.isRunning) gesture()
                        // Under a minute isn't logged (as with the timer), so there's nothing to ask
                        if (stopwatchState.elapsedMs() < StopwatchState.MIN_LOGGED_MS) {
                            stopwatchViewModel.discard()
                        } else {
                            stopwatchViewModel.pause()
                            showStopwatchFinish = true
                        }
                    },
                    // The same ambient sounds as the timer's, playing while the stopwatch runs
                    onSound = { activeDialog = ActiveDialog.Sound; gesture() },
                    onOptions = { showStopwatchOptions = true; gesture() }
                )

                // Moving between the modes reads as depth, not a tab change: toward the stopwatch
                // the timer grows past and fades while the stopwatch grows in from just behind it
                // and settles on a soft spring; back to the timer, the reverse
                AnimatedContent(
                    targetState = stopwatchMode,
                    transitionSpec = {
                        val forward = targetState
                        val settle = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                        (fadeIn(tween(durationMillis = 260, delayMillis = 90, easing = LinearOutSlowInEasing)) +
                            scaleIn(settle, initialScale = if (forward) 0.9f else 1.08f))
                            .togetherWith(
                                fadeOut(tween(durationMillis = 120, easing = FastOutLinearInEasing)) +
                                    scaleOut(tween(220, easing = FastOutLinearInEasing), targetScale = if (forward) 1.08f else 0.9f)
                            )
                            .using(SizeTransform(clip = false))
                    },
                    contentAlignment = Alignment.TopCenter,
                    label = "homeMode"
                ) { showStopwatch ->
                    if (showStopwatch) {
                        StopwatchHome(
                            layout = themeConfig.homeLayout,
                            state = stopwatchState,
                            settings = stopwatchSettings,
                            task = config.sessionTask,
                            actions = stopwatchActions,
                            screenHeight = screenHeight
                        )
                    } else {
                        // The chosen design; every one draws the same session and opens the same sheets
                        when (themeConfig.homeLayout) {
                            HomeLayout.CLASSIC -> ClassicHome(ui, actions, screenHeight)
                            HomeLayout.REFINED -> RefinedHome(ui, actions, screenHeight)
                            HomeLayout.STUDIO -> StudioHome(ui, actions, screenHeight)
                        }
                    }
                }

                if (activeDialog != ActiveDialog.None) {
                    val closeDialog = { activeDialog = ActiveDialog.None }

                    val currentFocus = config.focusDuration
                    val currentShort = config.shortBreakDuration
                    val currentLong = config.longBreakDuration

                    when (activeDialog) {
                        ActiveDialog.Focus -> {
                            DurationPickerDialog(
                                title = stringResource(R.string.duration_focus_title),
                                description = stringResource(R.string.duration_focus_subtitle),
                                initialValue = currentFocus,
                                // Up to 3 hours, for a full practice exam paper in one block
                                range = 5..180,
                                step = 5,
                                presets = listOf(25, 45, 60, 90, 120, 180),
                                onDismiss = closeDialog,
                                onConfirm = { newMins ->
                                    timerViewModel.updateFocusDuration(newMins)
                                    closeDialog()
                                },
                                onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                            )
                        }

                        ActiveDialog.ShortBreak -> {
                            DurationPickerDialog(
                                title = stringResource(R.string.mode_short_break),
                                description = stringResource(R.string.duration_break_subtitle),
                                initialValue = currentShort,
                                range = 5..30,
                                step = 5,
                                presets = listOf(5, 10, 15),
                                onDismiss = closeDialog,
                                onConfirm = { newMins ->
                                    timerViewModel.updateShortBreakDuration(newMins)
                                    closeDialog()
                                },
                                onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                            )
                        }

                        ActiveDialog.SetsSettings -> {
                            SetsSettingsSheet(
                                currentSets = config.targetSets,
                                currentLongBreak = currentLong,
                                currentSetsPerLongBreak = config.setsPerLongBreak,
                                currentLongBreakEnabled = config.longBreakEnabled,
                                onSave = { newSets, newLongBreak, newSetsPerLongBreak, newLongBreakEnabled ->
                                    timerViewModel.updateLongBreakAndTargetSets(newSets, newLongBreak)
                                    timerViewModel.updateSetsPerLongBreak(newSetsPerLongBreak)
                                    timerViewModel.updateLongBreakEnabled(newLongBreakEnabled)
                                    closeDialog()
                                },
                                onDismiss = closeDialog,
                                onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                            )
                        }

                        ActiveDialog.TaskSelection -> {
                            TaskSelectionSheet(
                                currentTask = config.sessionTask,
                                templates = templates,
                                focusDuration = config.focusDuration,
                                shortBreakDuration = config.shortBreakDuration,
                                longBreakDuration = config.longBreakDuration,
                                targetSets = config.targetSets,
                                longBreakEnabled = config.longBreakEnabled,
                                setsPerLongBreak = config.setsPerLongBreak,
                                // Mid-session only the name can change: a template's timings would restart the timer
                                sessionActive = isSessionActive,
                                onSetTask = { newTask ->
                                    timerViewModel.updateSessionTask(newTask)
                                    closeDialog()
                                },
                                onApplyTemplate = { template ->
                                    timerViewModel.updateSessionTask(template.name)
                                    if (isSessionActive) {
                                        closeDialog()
                                        return@TaskSelectionSheet
                                    }
                                    timerViewModel.updateFocusDuration(template.focusDuration)
                                    timerViewModel.updateShortBreakDuration(template.shortBreakDuration)
                                    timerViewModel.updateLongBreakAndTargetSets(
                                        template.targetSets,
                                        template.longBreakDuration
                                    )
                                    timerViewModel.updateSetsPerLongBreak(template.setsPerLongBreak)
                                    timerViewModel.updateLongBreakEnabled(template.longBreakEnabled)
                                    closeDialog()
                                },
                                onSaveTemplate = { name ->
                                    templateViewModel.saveTemplate(name, config)
                                    // A template just saved is the one in use: the session takes
                                    // its name, so it isn't logged under the task from before.
                                    // Its timings are the current ones already, so only the name
                                    // changes (allowed mid-session too).
                                    timerViewModel.updateSessionTask(name)
                                    closeDialog()
                                },
                                onDeleteTemplate = { id ->
                                    templateViewModel.deleteTemplate(id)
                                },
                                onDismiss = closeDialog,
                                onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                            )
                        }

                        ActiveDialog.Sound -> {
                            SoundSelectionSheet(
                                currentSoundId = config.activeBackgroundSoundId,
                                onConfirm = { newSoundId ->
                                    timerViewModel.stopPreview()
                                    timerViewModel.updateBackgroundSound(newSoundId)
                                    closeDialog()
                                },
                                onDismiss = {
                                    timerViewModel.stopPreview()
                                    closeDialog()
                                },
                                onPreview = { previewId ->
                                    timerViewModel.playPreview(previewId)
                                },
                                onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                            )
                        }

                        ActiveDialog.None -> Unit
                    }
                }


            }

            // A phone on its side has no top bar on Home, so the mode menu sits in the corner
            if (isCompactHeight()) {
                HomeModeMenu(
                    mode = homeMode,
                    available = timerState.isIdle && stopwatchState.isIdle,
                    onChange = stopwatchViewModel::setHomeMode,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End))
                        .padding(4.dp)
                )
            }

            if (showStopwatchOptions) {
                StopwatchOptionsSheet(
                    current = stopwatchSettings,
                    onSave = { options ->
                        stopwatchViewModel.setSettings(options)
                        showStopwatchOptions = false
                    },
                    onDismiss = { showStopwatchOptions = false },
                    onHaptic = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) }
                )
            }

            if (showStopwatchFinish) {
                val now = System.currentTimeMillis()
                StopwatchFinishDialog(
                    elapsedSeconds = (stopwatchState.elapsedMs(now) / 1000L).toInt(),
                    laps = stopwatchState.lapsAtFinish(now),
                    task = config.sessionTask,
                    onSave = {
                        stopwatchViewModel.finish(config.sessionTask)
                        showStopwatchFinish = false
                    },
                    onDiscard = {
                        stopwatchViewModel.discard()
                        showStopwatchFinish = false
                    },
                    // Keeps the run, paused, to carry on with
                    onDismiss = { showStopwatchFinish = false }
                )
            }

            if (showGoalReached) {
                GoalReachedDialog(
                    onDismiss = {
                        timerViewModel.dismissGoalReachedDialog()
                        homeViewModel.triggerReviewPrompt()
                    }
                )
            }

            if (homeDataState.shouldShowReviewDialog) {
                ReviewReminderDialog(
                    onDismiss = { homeViewModel.onReviewDialogDismissed() },
                    onReviewClick = {
                        homeViewModel.onReviewPromptShown()
                        openPlayStore(context)
                    }
                )
            }

            setsRemainingToConfirm?.let { setsLeft ->
                FinishConfirmationDialog(
                    setsRemaining = setsLeft,
                    onConfirm = { timerViewModel.confirmFinishSession() },
                    onDismiss = { timerViewModel.dismissFinishConfirmation() }
                )
            }
        }
    }
}

private fun openPlayStore(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, AppConstants.MARKET_URL.toUri()).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(
                Intent.ACTION_VIEW,
                AppConstants.PLAY_STORE_URL.toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}