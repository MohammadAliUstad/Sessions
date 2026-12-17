package com.yugentech.sessions.ui.dash.homeScreen.stopwatch

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButtonShapes
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.yugentech.sessions.R
import com.yugentech.sessions.theme.tokens.components
import com.yugentech.sessions.theme.tokens.corners
import com.yugentech.sessions.theme.tokens.icons
import com.yugentech.sessions.theme.tokens.spacing
import com.yugentech.sessions.ui.dash.homeScreen.components.bottomRow.AnimatedPlayPauseIcon

/**
 * The stopwatch's three buttons, built like the timer's control bar so the two feel the same:
 * Finish on the left (once there's time to finish), play / pause in the middle, and Lap on the
 * right, under the thumb, while it runs.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StopwatchControlBar(
    isRunning: Boolean,
    hasStarted: Boolean,
    onToggle: () -> Unit,
    onLap: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSources = remember { List(3) { MutableInteractionSource() } }
    val finishLabel = stringResource(R.string.action_finish)
    val lapLabel = stringResource(R.string.stopwatch_lap)

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides MaterialTheme.spacing.none) {
        ButtonGroup(
            overflowIndicator = { state ->
                ButtonGroupDefaults.OverflowIndicator(
                    state,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(),
                    modifier = Modifier.size(MaterialTheme.components.controlBarItemSize)
                )
            },
            modifier = modifier.padding(
                horizontal = MaterialTheme.spacing.xs,
                vertical = MaterialTheme.spacing.s
            )
        ) {
            customItem(
                {
                    FilledTonalIconButton(
                        onClick = onFinish,
                        enabled = hasStarted,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        shapes = IconButtonDefaults.shapes(),
                        interactionSource = interactionSources[0],
                        modifier = Modifier
                            .size(MaterialTheme.components.controlBarItemSize)
                            .animateWidth(interactionSources[0])
                    ) {
                        SideButtonContent(Icons.Filled.Check, finishLabel)
                    }
                },
                { state ->
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.Check, contentDescription = null) },
                        text = { Text(finishLabel) },
                        enabled = hasStarted,
                        onClick = {
                            onFinish()
                            state.dismiss()
                        }
                    )
                }
            )

            customItem(
                {
                    FilledIconToggleButton(
                        onCheckedChange = { onToggle() },
                        checked = isRunning,
                        colors = IconButtonDefaults.filledIconToggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shapes = IconToggleButtonShapes(
                            shape = CircleShape,
                            pressedShape = CircleShape,
                            checkedShape = RoundedCornerShape(MaterialTheme.corners.medium)
                        ),
                        interactionSource = interactionSources[1],
                        modifier = Modifier
                            .size(
                                width = MaterialTheme.components.controlBarItemWidthWide,
                                height = MaterialTheme.components.controlBarItemSize
                            )
                            .animateWidth(interactionSources[1])
                    ) {
                        AnimatedPlayPauseIcon(
                            isStudying = isRunning,
                            modifier = Modifier.size(MaterialTheme.icons.xxl)
                        )
                    }
                },
                { state ->
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                        },
                        text = {
                            Text(
                                if (isRunning) stringResource(R.string.action_pause) else stringResource(R.string.action_play)
                            )
                        },
                        onClick = {
                            onToggle()
                            state.dismiss()
                        }
                    )
                }
            )

            customItem(
                {
                    FilledTonalIconButton(
                        onClick = onLap,
                        enabled = isRunning,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        shapes = IconButtonDefaults.shapes(),
                        interactionSource = interactionSources[2],
                        modifier = Modifier
                            .size(MaterialTheme.components.controlBarItemSize)
                            .animateWidth(interactionSources[2])
                    ) {
                        SideButtonContent(Icons.Outlined.Flag, lapLabel)
                    }
                },
                { state ->
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                        text = { Text(lapLabel) },
                        enabled = isRunning,
                        onClick = {
                            onLap()
                            state.dismiss()
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun SideButtonContent(icon: ImageVector, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(MaterialTheme.icons.medium))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = MaterialTheme.spacing.xxs)
        )
    }
}
