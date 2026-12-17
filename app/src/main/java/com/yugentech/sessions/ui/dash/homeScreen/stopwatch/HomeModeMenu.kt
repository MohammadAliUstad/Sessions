package com.yugentech.sessions.ui.dash.homeScreen.stopwatch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yugentech.sessions.R
import com.yugentech.sessions.stopwatch.HomeMode

/**
 * Home's three-dot menu: Pomodoro or Stopwatch, the current one ticked. While either is running
 * the other can't be picked, so the two never run at once.
 */
@Composable
fun HomeModeMenu(
    mode: HomeMode,
    available: Boolean,
    onChange: (HomeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Box(modifier = modifier) {
        IconButton(onClick = {
            open = true
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
        }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.cd_home_mode),
                tint = MaterialTheme.colorScheme.primary
            )
        }

        // Styled as the Profile tab's sort menu
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.width(210.dp),
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 8.dp,
            shadowElevation = 8.dp
        ) {
            HomeMode.entries.forEachIndexed { index, option ->
                val selected = option == mode
                DropdownMenuItem(
                    text = {
                        Text(
                            text = when (option) {
                                HomeMode.Pomodoro -> stringResource(R.string.home_mode_pomodoro)
                                HomeMode.Stopwatch -> stringResource(R.string.stopwatch_title)
                            },
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = when (option) {
                                HomeMode.Pomodoro -> Icons.Outlined.HourglassEmpty
                                HomeMode.Stopwatch -> Icons.Outlined.Timer
                            },
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    // The other mode waits until the running one is finished
                    enabled = selected || available,
                    onClick = {
                        if (!selected) {
                            onChange(option)
                            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        }
                        open = false
                    },
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
                if (index < HomeMode.entries.size - 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
