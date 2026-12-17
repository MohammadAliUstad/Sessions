package com.yugentech.sessions.ui.dash.homeScreen.layouts.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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

/**
 * Home on its side. A sideways phone is wide and short, so the dial takes the left half at
 * the full height there is, and everything else (the task, the plan or the session, and the
 * controls) stacks down the right. [dial] is told how big it can be; [side] fills the right.
 */
@Composable
fun HomeLandscapeSplit(
    screenHeight: Dp,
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
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = minHeight),
            contentAlignment = Alignment.Center
        ) {
            dial(landscapeDialSize(screenHeight))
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

/** As tall as the page allows with a little air above and below, within what still reads well. */
private fun landscapeDialSize(screenHeight: Dp): Dp =
    (screenHeight - 24.dp).coerceIn(160.dp, 300.dp)

/** For dials that add their own margin all round (the ring of Classic and Refined). */
fun Dp.minusDialMargin(margin: Dp): Dp = (this - margin * 2).coerceAtLeast(140.dp)
