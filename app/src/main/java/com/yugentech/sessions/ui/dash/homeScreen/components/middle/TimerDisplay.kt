package com.yugentech.sessions.ui.dash.homeScreen.components.middle

import com.yugentech.sessions.utils.clockTextScale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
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
import androidx.compose.ui.unit.sp
import com.yugentech.sessions.R
import com.yugentech.sessions.theme.tokens.components
import com.yugentech.sessions.theme.tokens.spacing
import com.yugentech.sessions.ui.dash.homeScreen.layouts.refined.RollingTime
import com.yugentech.sessions.ui.dash.homeScreen.layouts.shared.sessionEndTime

/**
 * Classic's dial: the wavy ring in the theme's primary colour, with some of Refined's calm. A soft
 * glow sits behind the ring and breathes while the clock runs, the digits roll into place as they
 * change, and a quiet line under the time says when the block ends (or that it's paused). At rest
 * the ring holds [idleLabel] instead, or an error in its place.
 */
@Composable
fun TimerDisplay(
    displayTime: Int,
    selectedDuration: Int,
    isStudying: Boolean,
    modifier: Modifier = Modifier,
    idleLabel: String = stringResource(R.string.timer_idle_classic),
    size: Dp = MaterialTheme.components.timerSize
) {
    val accent = MaterialTheme.colorScheme.primary
    val targetProgress = if (selectedDuration > 0) {
        val raw = 1f - (displayTime.toFloat() / selectedDuration.toFloat())
        raw.coerceIn(0f, 1f)
    } else {
        0f
    }

    // The clock fits the ring: the phone's own size at the usual ring, smaller in a smaller ring
    // (a phone on its side) so 05:00 never wraps, and larger in a tablet's bigger one. It has the
    // ring less the text's side padding (2 × spacing.xl) for five digits' width (about 3.1 × size).
    val baseTimeStyle = MaterialTheme.typography.displayLarge
        .copy(fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
    val sizedStyle = if (size == MaterialTheme.components.timerSize) {
        baseTimeStyle
    } else {
        val fontSize = minOf((size.value - 64f) / 3.1f, size.value * 0.2f).sp
        baseTimeStyle.copy(fontSize = fontSize, lineHeight = fontSize * 1.12f)
    }
    // An hour or more reads H:MM:SS, two characters longer, so it's set a little smaller
    val scale = clockTextScale(displayTime)
    val timeStyle = if (scale == 1f) {
        sizedStyle
    } else {
        sizedStyle.copy(fontSize = sizedStyle.fontSize * scale, lineHeight = sizedStyle.lineHeight * scale)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "timer_progress"
    )
    // As on Refined: the glow rises while the clock runs and settles when it stops
    val glowLevel by animateFloatAsState(if (isStudying) 1f else 0f, tween(900), label = "timerGlow")
    val breath = if (isStudying) {
        rememberInfiniteTransition(label = "timerBreath").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
            label = "timerBreathValue"
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .padding(MaterialTheme.spacing.m)
            .size(size)
            .aspectRatio(1f),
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
            progress = { animatedProgress },
            modifier = Modifier.fillMaxSize(),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        val showTimeDisplay = isStudying || (displayTime < selectedDuration)

        AnimatedContent(
            targetState = if (showTimeDisplay) "timer" else idleLabel,
            transitionSpec = {
                val duration = 300
                (slideInVertically(animationSpec = tween(duration)) { it / 2 } + fadeIn(animationSpec = tween(duration)))
                    .togetherWith(slideOutVertically(animationSpec = tween(duration)) { -it / 2 } + fadeOut(animationSpec = tween(duration)))
                    .using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.Center,
            label = "timer_text_animation"
        ) { target ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = MaterialTheme.spacing.xl)
            ) {
                if (target == "timer") {
                    RollingTime(
                        seconds = displayTime,
                        style = timeStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(MaterialTheme.spacing.xs))

                    // Running: when the block ends; stopped part way: that it's paused
                    val status = if (isStudying) {
                        stringResource(R.string.timer_ends_at, sessionEndTime(displayTime))
                    } else {
                        stringResource(R.string.timer_paused)
                    }
                    AnimatedContent(
                        targetState = status,
                        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                        contentAlignment = Alignment.Center,
                        label = "timerStatus"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = target,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        textAlign = TextAlign.Center,
                        color = if (target != stringResource(R.string.timer_idle_classic))
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
