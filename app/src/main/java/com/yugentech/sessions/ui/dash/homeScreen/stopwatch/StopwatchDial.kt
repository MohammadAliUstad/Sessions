package com.yugentech.sessions.ui.dash.homeScreen.stopwatch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yugentech.sessions.R
import com.yugentech.sessions.theme.config.HomeLayout
import com.yugentech.sessions.theme.tokens.spacing
import com.yugentech.sessions.ui.dash.homeScreen.layouts.refined.RollingTime
import com.yugentech.sessions.ui.dash.homeScreen.layouts.studio.RollingClock
import com.yugentech.sessions.ui.dash.homeScreen.layouts.studio.drawFace
import com.yugentech.sessions.utils.clockTextScale

/**
 * The stopwatch in the chosen layout's own dial: Classic's and Refined's wavy ring, or Studio's
 * watch face, drawn in [accent]. The ring sweeps once a minute (or fills toward a lap target), the time counts up with rolling digits, and a quiet
 * line underneath says which lap is running (or that it's paused). A soft glow breathes
 * behind it while it runs, as it does for the timer.
 *
 * [minuteProgress] is read only while drawing, so the sweep moves every frame without the dial
 * recomposing; [seconds] changes once a second.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StopwatchDial(
    seconds: Int,
    minuteProgress: () -> Float,
    accent: Color,
    isRunning: Boolean,
    status: String,
    layout: HomeLayout,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val glowLevel by animateFloatAsState(if (isRunning) 1f else 0f, tween(900), label = "stopwatchGlow")
    val breath = if (isRunning) {
        rememberInfiniteTransition(label = "stopwatchBreath").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
            label = "stopwatchBreathValue"
        )
    } else {
        null
    }

    if (layout == HomeLayout.STUDIO) {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawFace(
                    faceTop = scheme.surfaceContainerHigh,
                    faceBottom = scheme.surfaceContainerLowest,
                    rimLight = scheme.onSurface,
                    beadRing = scheme.surface,
                    track = scheme.onSurface.copy(alpha = 0.12f),
                    accent = accent,
                    progress = minuteProgress(),
                    light = glowLevel * (0.75f + 0.25f * (breath?.value ?: 0f)),
                    bead = if (seconds > 0 || isRunning) 1f else 0f
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.stopwatch_title).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.5.sp,
                    color = accent
                )
                RollingClock(
                    seconds = seconds,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = (size.value * 0.24f * clockTextScale(seconds)).sp,
                        lineHeight = (size.value * 0.27f * clockTextScale(seconds)).sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.5).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = scheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                StatusLine(status)
            }
        }
        return
    }

    // Classic and Refined: the wavy ring, with the timer's glow behind it
    Box(
        modifier = modifier
            .padding(MaterialTheme.spacing.m)
            .size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val b = breath?.value ?: 0f
            val alpha = 0.06f + glowLevel * (0.08f + 0.06f * b)
            val radius = this.size.minDimension * (0.50f + 0.04f * glowLevel * b)
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = alpha), Color.Transparent), center, radius),
                radius = radius
            )
        }

        CircularWavyProgressIndicator(
            progress = minuteProgress,
            modifier = Modifier.fillMaxSize(),
            color = accent,
            trackColor = if (layout == HomeLayout.REFINED) {
                scheme.surfaceContainerHighest
            } else {
                scheme.surfaceVariant
            }
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = MaterialTheme.spacing.xl)
        ) {
            // Sized with the ring, as the timer's clock is, and smaller from an hour (H:MM:SS)
            val fontSize = (size.value * 0.215f * clockTextScale(seconds)).sp
            RollingTime(
                seconds = seconds,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.0625f
                ),
                color = scheme.onSurface
            )
            Spacer(Modifier.height(MaterialTheme.spacing.xs))
            StatusLine(status)
        }
    }
}

@Composable
private fun StatusLine(status: String) {
    AnimatedContent(
        targetState = status,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
        contentAlignment = Alignment.Center,
        label = "stopwatchStatus"
    ) { text ->
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
