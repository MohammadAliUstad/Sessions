package com.yugentech.sessions.ui.dash.homeScreen.layouts.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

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
    Row(
        modifier = Modifier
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
                .coerceIn(140.dp, 300.dp)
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

/** Room kept for the task above the dial: every layout's header fits in about this much. */
private val TopAllowance = 80.dp

/** For dials that add their own margin all round (the ring of Classic and Refined). */
fun Dp.minusDialMargin(margin: Dp): Dp = (this - margin * 2).coerceAtLeast(120.dp)
