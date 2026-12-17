package com.yugentech.sessions.ui.auth.onboardingScreen.components

import androidx.compose.foundation.layout.wrapContentWidth
import com.yugentech.sessions.ui.components.isCompactHeight
import com.yugentech.sessions.ui.components.isLargeScreen
import com.yugentech.sessions.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import com.yugentech.sessions.ui.components.isLandscape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.sessions.ui.auth.components.OnPaper
import com.yugentech.sessions.ui.auth.components.paperColors
import com.yugentech.sessions.timer.state.TimerMode
import com.yugentech.sessions.ui.dash.homeScreen.components.durationSelection.SessionTimeline
import com.yugentech.sessions.ui.dash.homeScreen.layouts.refined.RefinedTimer
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.modeColor
import com.yugentech.sessions.ui.dash.mainScreen.components.pressClickable
import com.yugentech.sessions.ui.dash.state.ItemStatus
import com.yugentech.sessions.ui.dash.state.SessionVisualItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

// ---------------------------------------------------------------- Shared pieces

/**
 * A 0 → 1 entrance that starts [delayMs] after the scene becomes [active], on a soft spring
 * (it overshoots a touch, so things settle rather than stop).
 */
@Composable
private fun rememberEntrance(active: Boolean, delayMs: Int): Animatable<Float, *> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            delay(delayMs.toLong())
            progress.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
        }
    }
    return progress
}

/** Fades in and rises [rise] into place as [progress] runs 0 → 1. */
private fun Modifier.rise(progress: () -> Float, rise: Dp = 24.dp): Modifier = graphicsLayer {
    val t = progress()
    alpha = t.coerceIn(0f, 1f)
    translationY = (1f - t) * rise.toPx()
}

/** A scene's headline and the line under it, rising in after [delayMs]. */
@Composable
private fun SceneText(title: String, body: String, active: Boolean, delayMs: Int) {
    val titleIn = rememberEntrance(active, delayMs)
    val bodyIn = rememberEntrance(active, delayMs + 140)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.rise({ titleIn.value })
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .rise({ bodyIn.value })
        )
    }
}

/** A hint with an icon: plain primary text straight on the aura, no container. */
@Composable
private fun Pill(text: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = primary)
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = primary)
    }
}

/**
 * Every scene's frame: its [visual] (the demo) and its [text], centred with room at the sides,
 * [gap] apart, the text under the demo or above it with [textFirst]. On its side the screen is too
 * short to stack them, so the demo takes the left half and the text the right, each scrolling if
 * it still doesn't fit.
 */
@Composable
private fun SceneColumn(
    gap: Dp,
    textFirst: Boolean = false,
    visual: @Composable () -> Unit,
    text: @Composable () -> Unit
) {
    if (isLandscape()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp)
                // On a tablet the two halves stay together in the middle rather than drifting
                // to the screen's edges
                .wrapContentWidth()
                .widthIn(max = 960.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(visual, text).forEach { part ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { part() }
                }
            }
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            // A phone's width at most, centred, so the cards and tiles don't stretch on a tablet
            .wrapContentWidth()
            .widthIn(max = 480.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (textFirst) text() else visual()
        Spacer(Modifier.height(gap))
        if (textFirst) visual() else text()
    }
}

// ---------------------------------------------------------------- 1. Focus

/** The demo's focus block, and how long its 5 minutes take to run here (a quick timelapse). */
private const val DEMO_FOCUS_SECONDS = 5 * 60
private const val DEMO_RUN_MS = 6_000f

/**
 * Home's timer, as the Refined layout draws it: tap it and the wavy ring fills while 5:00 counts
 * down as a timelapse, tap again to pause. When it runs out, rings ripple out from the dial and a
 * check pops in with stringResource(R.string.timer_session_complete); it holds a few seconds (or until a tap), then resets.
 */
@Composable
internal fun FocusScene(active: Boolean) {
    val haptic = LocalHapticFeedback.current
    val dialIn = rememberEntrance(active, 150)
    val hintIn = rememberEntrance(active, 1600)
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    // Leaving the scene pauses it, as leaving a real session would
    LaunchedEffect(active) { if (!active) running = false }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (progress < 1f) {
            val now = withFrameNanos { it }
            progress = (progress + (now - last) / 1_000_000f / DEMO_RUN_MS).coerceAtMost(1f)
            last = now
        }
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        running = false
    }

    // Run out: rings ripple out from the dial, the end state holds, then it resets for another go
    val full = progress >= 1f
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(full) {
        if (!full) {
            ripple.snapTo(0f)
            return@LaunchedEffect
        }
        launch { ripple.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }
        delay(3600)
        progress = 0f
    }
    val accent = modeColor(TimerMode.Focus)
    // A short screen (a phone on its side) gets a smaller dial and a tighter gap; a tablet a
    // bigger one. The clock inside grows and shrinks with it, so 05:00 always fits on one line.
    val compact = isCompactHeight()
    val dialSize = when {
        compact -> 160.dp
        isLargeScreen() -> 280.dp
        else -> 220.dp
    }

    val remaining = (DEMO_FOCUS_SECONDS * (1f - progress)).toInt()

    SceneColumn(
        gap = 40.dp,
        visual = {
            // Home's own timer (the Refined layout's), so the demo looks exactly like the app
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .rise({ dialIn.value }, 40.dp)
                    // Two rings that spread out from the ring's edge and fade as a block completes
                    .drawBehind {
                        val t = ripple.value
                        if (t <= 0f || t >= 1f) return@drawBehind
                        val edge = size.minDimension / 2f - 16.dp.toPx()
                        for (i in 0..1) {
                            val p = ((t - i * 0.18f) / 0.82f).coerceIn(0f, 1f)
                            if (p <= 0f) continue
                            drawCircle(
                                color = accent.copy(alpha = 0.35f * (1f - p)),
                                radius = edge + 44.dp.toPx() * p,
                                style = Stroke(width = 3.dp.toPx() * (1f - p) + 1.dp.toPx())
                            )
                        }
                    }
                    .pressClickable(shape = CircleShape) {
                        if (progress >= 1f) {
                            // A tap on the end state starts over straight away
                            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            progress = 0f
                            return@pressClickable
                        }
                        haptic.performHapticFeedback(
                            if (running) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
                        )
                        running = !running
                    }
            ) {
                RefinedTimer(
                    displayTime = remaining,
                    selectedDuration = DEMO_FOCUS_SECONDS,
                    isStudying = running,
                    currentMode = TimerMode.Focus,
                    isSessionActive = running || (progress > 0f && !full),
                    idleHint = stringResource(R.string.onboarding_focus_idle),
                    showEndTime = false,
                    dialSize = dialSize,
                    timeFontSize = (dialSize.value * 0.218f).sp,
                    // A light wash of the ring's own colour, rather than Home's darker surface track
                    trackColor = accent.copy(alpha = 0.18f),
                    rollingDigits = false,
                    animateProgress = false,
                    isComplete = full,
                    completeTitle = stringResource(R.string.timer_session_complete),
                    completeBody = stringResource(R.string.onboarding_focus_complete_body)
                )
            }
            Spacer(Modifier.height(if (compact) 8.dp else 20.dp))
            AnimatedContent(
                targetState = full,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
                modifier = Modifier.rise({ hintIn.value }, 12.dp),
                label = "focusHint"
            ) { done ->
                if (done) {
                    Pill(stringResource(R.string.onboarding_focus_again), Icons.Default.TouchApp)
                } else {
                    Pill(stringResource(R.string.onboarding_focus_tap), Icons.Default.TouchApp)
                }
            }
        }
    ) {
        SceneText(
            title = stringResource(R.string.onboarding_focus_title),
            body = stringResource(R.string.onboarding_focus_body),
            active = active,
            delayMs = 900
        )
    }
}

// ---------------------------------------------------------------- 2. Sets and breaks

/** The demo session: four focus blocks with short breaks between them and a long one before the last. */
private val DemoSchedule = listOf(
    Block.Focus, Block.Short, Block.Focus, Block.Short, Block.Focus, Block.Long, Block.Focus
)
private const val DEMO_SETS = 4

private enum class Block(val runMs: Int) { Focus(1600), Short(800), Long(1100) }

/**
 * A session card like the one on Home: each block's mark fills as it runs, then the next one
 * starts, and Skip sweeps the current block full and moves straight on. It starts over once the
 * last focus block ends.
 */
@Composable
internal fun SessionScene(active: Boolean) {
    val haptic = LocalHapticFeedback.current
    val cardIn = rememberEntrance(active, 200)
    var current by remember { mutableIntStateOf(0) }
    val blockProgress = remember { Animatable(0f) }

    LaunchedEffect(active, current) {
        if (!active) return@LaunchedEffect
        if (current >= DemoSchedule.size) {
            // Everything done: let it sit full for a moment, then go again
            delay(1600)
            current = 0
            return@LaunchedEffect
        }
        blockProgress.snapTo(0f)
        delay(if (current == 0) 900 else 120)
        val block = DemoSchedule[current]
        blockProgress.animateTo(1f, tween(block.runMs, easing = LinearEasing))
        current++
    }

    val items = DemoSchedule.mapIndexed { i, block ->
        val status = when {
            i < current -> ItemStatus.Completed
            i == current -> ItemStatus.Current
            else -> ItemStatus.Upcoming
        }
        when (block) {
            Block.Focus -> SessionVisualItem.FocusBlock(status)
            Block.Short -> SessionVisualItem.ShortBreak(status)
            Block.Long -> SessionVisualItem.LongBreak(status)
        }
    }
    val setsDone = DemoSchedule.take(current.coerceAtMost(DemoSchedule.size)).count { it == Block.Focus }
    val onBreak = current < DemoSchedule.size && DemoSchedule[current] != Block.Focus
    val finished = current >= DemoSchedule.size

    SceneColumn(
        gap = 44.dp,
        visual = {
            OnPaper {
                val colors = MaterialTheme.colorScheme
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .rise({ cardIn.value }, 32.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                AnimatedContent(
                                    targetState = when {
                                        finished -> stringResource(R.string.timer_session_complete)
                                        onBreak -> stringResource(R.string.onboarding_sets_on_break)
                                        else -> stringResource(R.string.timer_hint_focusing)
                                    },
                                    transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(120))) },
                                    label = "sessionPhase"
                                ) { phase ->
                                    Text(
                                        text = phase,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.Bottom) {
                                    AnimatedContent(
                                        targetState = setsDone,
                                        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(120))) },
                                        label = "sessionSets"
                                    ) { done ->
                                        Text(
                                            text = "$done",
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface
                                        )
                                    }
                                    Text(
                                        text = "/$DEMO_SETS",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = colors.onSurface.copy(alpha = 0.5f),
                                        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                                    )
                                }
                            }
                            val skipAlpha by animateFloatAsState(if (finished) 0.4f else 1f, tween(250), label = "demoSkip")
                            Surface(
                                shape = CircleShape,
                                color = colors.primary,
                                contentColor = colors.onPrimary,
                                modifier = Modifier
                                    .graphicsLayer { alpha = skipAlpha }
                                    .pressClickable(shape = CircleShape, enabled = !finished) {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                        current++
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.skip), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        SessionTimeline(
                            items = items,
                            progress = blockProgress.value,
                            ink = colors.onSurface
                        )
                    }
                }
            }
        }
    ) {
        SceneText(
            title = stringResource(R.string.onboarding_sets_title),
            body = stringResource(R.string.onboarding_sets_body),
            active = active,
            delayMs = 700
        )
    }
}

// ---------------------------------------------------------------- 3. Ambience

private class Sound(@param:StringRes val name: Int, val icon: ImageVector)

private val Sounds = listOf(
    Sound(R.string.sound_rain, Icons.Default.WaterDrop),
    Sound(R.string.sound_brown_noise, Icons.Default.GraphicEq),
    Sound(R.string.sound_fireplace, Icons.Default.LocalFireDepartment),
    Sound(R.string.sound_library, Icons.Default.LocalLibrary),
    Sound(R.string.sound_riverside, Icons.Default.Waves),
    Sound(R.string.sound_forest, Icons.Default.Forest)
)

/**
 * The six soundscapes as plain tiles under the scene's text: nothing plays and nothing moves
 * beyond the tiles rising in with the rest of the scene.
 */
@Composable
internal fun AmbienceScene(active: Boolean) {
    SceneColumn(
        gap = 40.dp,
        visual = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Sounds.chunked(3).forEachIndexed { row, sounds ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        sounds.forEachIndexed { column, sound ->
                            val index = row * 3 + column
                            SoundTile(
                                sound = sound,
                                entrance = rememberEntrance(active, 200 + index * 90),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    ) {
        SceneText(
            title = stringResource(R.string.onboarding_ambience_title),
            body = stringResource(R.string.onboarding_ambience_body),
            active = active,
            delayMs = 800
        )
    }
}

/** One soundscape: a glassy wash of the text colour over the aura, with a hairline edge. */
@Composable
private fun SoundTile(
    sound: Sound,
    entrance: Animatable<Float, *>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(92.dp)
            .rise({ entrance.value }, 20.dp)
            .clip(shape)
            .background(colors.onBackground.copy(alpha = 0.06f))
            .border(1.dp, colors.onBackground.copy(alpha = 0.10f), shape)
            .padding(8.dp)
    ) {
        Icon(
            sound.icon,
            contentDescription = null,
            tint = colors.onBackground.copy(alpha = 0.85f),
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(sound.name),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackground.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------- 4. Watch it grow

private const val HEAT_WEEKS = 12
private const val DEMO_HOURS = 48

/**
 * A focus heatmap filling in week by week, deeper for longer days, then the hours focused
 * counting up underneath.
 */
@Composable
internal fun GrowthScene(active: Boolean) {
    // The card is in the app's own colours: its heatmap and total use the accent colour
    val colors = paperColors()
    val haptic = LocalHapticFeedback.current
    val cardIn = rememberEntrance(active, 300)
    val fill = remember { Animatable(0f) }
    var hours by remember { mutableIntStateOf(0) }
    // How long was focused each day: mostly something, more toward the recent weeks.
    val days = remember {
        val random = Random(7)
        List(HEAT_WEEKS * 7) { i ->
            val recent = i / (HEAT_WEEKS * 7f)
            if (random.nextFloat() < 0.3f - recent * 0.22f) 0f else (0.2f + random.nextFloat() * 0.5f + recent * 0.3f).coerceAtMost(1f)
        }
    }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        delay(600)
        fill.animateTo(HEAT_WEEKS.toFloat(), tween(1500, easing = FastOutSlowInEasing))
        for (h in 1..DEMO_HOURS) {
            hours = h
            if (h % 8 == 0) haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
            delay(22)
        }
    }

    SceneColumn(
        gap = 32.dp,
        textFirst = true,
        visual = {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .rise({ cardIn.value }, 28.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        repeat(HEAT_WEEKS) { week ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                repeat(7) { day ->
                                    val amount = days[week * 7 + day]
                                    // Each week's column lights up as the fill sweeps past it
                                    val lit = (fill.value - week).coerceIn(0f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.onSurfaceVariant.copy(alpha = 0.10f))
                                            .graphicsLayer { alpha = lit }
                                            .background(colors.primary.copy(alpha = amount))
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = stringResource(R.string.onboarding_hours_short, hours),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Black,
                            color = colors.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.onboarding_growth_caption),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }
    ) {
        SceneText(
            title = stringResource(R.string.onboarding_growth_title),
            body = stringResource(R.string.onboarding_growth_body),
            active = active,
            delayMs = 100
        )
    }
}
