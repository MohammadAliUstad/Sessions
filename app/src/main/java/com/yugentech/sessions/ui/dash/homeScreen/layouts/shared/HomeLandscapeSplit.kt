package com.yugentech.sessions.ui.dash.homeScreen.layouts.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.platform.LocalConfiguration
import com.yugentech.sessions.ui.components.TwoPaneMaxWidth
import com.yugentech.sessions.ui.components.isLargeScreen

/**
 * Home on its side. A sideways phone is wide and short, so the page splits in two: the task
 * ([top]) over the dial on the left, and the plan or session and the controls ([side]) down the
 * right. Neither half holds more than a short screen's height. [dial] is told how big it can be:
 * as much as the left half has left under the task, in both directions.
 */
@Composable
fun HomeLandscapeSplit(
    screenHeight: Dp,
    top: @Composable () -> Unit,
    dial: @Composable (size: Dp) -> Unit,
    side: @Composable ColumnScope.() -> Unit
) {
    val minHeight = screenHeight - 1.dp
    // A tablet's dial can be bigger; a phone's stays within what reads well on its side
    val maxDial = if (isLargeScreen()) 440.dp else 300.dp
    Row(
        modifier = Modifier
            // On a wide tablet the halves stay together in the middle (HomeScreen centres this)
            .widthIn(max = TwoPaneMaxWidth)
            .fillMaxWidth()
            .heightIn(min = minHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = minHeight)
        ) {
            val size = min(screenHeight - TopAllowance - 16.dp, maxWidth - 16.dp)
                .coerceIn(140.dp, maxDial)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                top()
                dial(size)
            }
        }
        Column(
            modifier = Modifier
                .weight(1.15f)
                .heightIn(min = minHeight)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = side
        )
    }
}

/**
 * The widest Home's stacked (upright) layout gets: a phone's width, so on a tablet the task,
 * cards and buttons sit in a column in the middle instead of stretching across.
 */
val HomeColumnMaxWidth: Dp = 560.dp

/**
 * The dial's size with the page upright: [base] (the phone's) on a phone, and on a tablet as
 * big as suits the space, up to 420dp, so it doesn't sit small in the middle of a big screen.
 */
@Composable
fun uprightDialSize(base: Dp, screenHeight: Dp): Dp {
    if (!isLargeScreen()) return base
    val width = LocalConfiguration.current.screenWidthDp.dp
    return max(base, min(min(width * 0.55f, screenHeight * 0.42f), 420.dp))
}

/** Room kept for the task above the dial: every layout's header fits in about this much. */
private val TopAllowance = 80.dp

/** For dials that add their own margin all round (the ring of Classic and Refined). */
fun Dp.minusDialMargin(margin: Dp): Dp = (this - margin * 2).coerceAtLeast(120.dp)
