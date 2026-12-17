package com.yugentech.sessions.ui.dash.homeScreen.stopwatch

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.yugentech.sessions.R
import com.yugentech.sessions.stopwatch.HomeMode

/** The height the switch keeps on Home, shown or not, so nothing shifts when it fades. */
val HomeModeSwitchHeight = 52.dp

/**
 * A small pill above Home that switches between the Pomodoro timer and the stopwatch. It's only
 * offered while neither is running: once one starts it fades out (keeping its space, so the dial
 * doesn't jump), and comes back when that one is finished.
 */
@Composable
fun HomeModeSwitch(
    mode: HomeMode,
    available: Boolean,
    onChange: (HomeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val alpha by animateFloatAsState(if (available) 1f else 0f, tween(350), label = "modeSwitchAlpha")
    Box(
        modifier = modifier.height(HomeModeSwitchHeight),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer { this.alpha = alpha }
                .height(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ModeSegment(
                label = stringResource(R.string.home_mode_pomodoro),
                icon = { Icon(Icons.Outlined.HourglassEmpty, contentDescription = null, modifier = Modifier.size(18.dp)) },
                selected = mode == HomeMode.Pomodoro,
                enabled = available,
                onClick = { onChange(HomeMode.Pomodoro) }
            )
            ModeSegment(
                label = stringResource(R.string.stopwatch_title),
                icon = { Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) },
                selected = mode == HomeMode.Stopwatch,
                enabled = available,
                onClick = { onChange(HomeMode.Stopwatch) }
            )
        }
    }
}

@Composable
private fun ModeSegment(
    label: String,
    icon: @Composable () -> Unit,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) scheme.secondaryContainer else Color.Transparent,
        tween(250),
        label = "modeSegmentContainer"
    )
    val content by animateColorAsState(
        if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        tween(250),
        label = "modeSegmentContent"
    )
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(min = 116.dp)
            .clip(CircleShape)
            .background(container)
            .selectable(
                selected = selected,
                enabled = enabled && !selected,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = content)
        }
    }
}
