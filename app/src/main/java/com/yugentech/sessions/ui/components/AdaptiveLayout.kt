package com.yugentech.sessions.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

/**
 * Whether the window is wider than it is tall: a phone turned on its side, or a tablet or
 * split-screen window shaped that way. Screens use it to put things side by side instead of
 * stacking them, since a sideways phone has width to spare and very little height.
 */
@Composable
@ReadOnlyComposable
fun isLandscape(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp > configuration.screenHeightDp
}

/**
 * Whether the window is short: a phone on its side (under 480dp tall). Unlike [isLandscape], a
 * tablet on its side isn't short, so this is what decides when to shrink things or drop chrome
 * to save height.
 */
@Composable
@ReadOnlyComposable
fun isCompactHeight(): Boolean = LocalConfiguration.current.screenHeightDp < 480

/**
 * Whether the window is big in both directions: a tablet, either way up, or an unfolded
 * foldable. Things sized for a phone (dials, demos) can grow there.
 */
@Composable
@ReadOnlyComposable
fun isLargeScreen(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp >= 600 && configuration.screenHeightDp >= 600
}

/**
 * Whether there's width for two panes side by side: any landscape window, and a tablet held
 * upright too (700dp and wider).
 */
@Composable
@ReadOnlyComposable
fun isTwoPane(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp > configuration.screenHeightDp || configuration.screenWidthDp >= 700
}

/** The widest a page made of two panes gets before the panes drift too far apart. */
val TwoPaneMaxWidth: Dp = 1100.dp

/** The widest a dialog gets: a phone's dialog width, so a sideways screen doesn't stretch it out. */
val DialogMaxWidth: Dp = 460.dp

/**
 * A dialog's width: [fraction] of the screen on a phone held upright, as the app's dialogs have
 * always been, but no wider than [DialogMaxWidth] on a sideways phone or a tablet.
 */
fun Modifier.dialogWidth(fraction: Float = 0.86f): Modifier =
    fillMaxWidth(fraction).widthIn(max = DialogMaxWidth)

/** The widest a column of text, rows or cards gets before it stops reading well. */
val ReadableContentWidth: Dp = 640.dp

/**
 * Fills the space and hands [content] the side padding that keeps it within
 * [maxContentWidth], centred, and never less than [minPadding]. Pass it to a list's
 * contentPadding so a wide screen gets a comfortable column while the whole width still scrolls.
 *
 * With [clearSystemSides] the padding also clears a camera cutout or the system's buttons at
 * the sides (where a sideways phone has them); leave it off where something above already does.
 */
@Composable
fun ReadableWidth(
    minPadding: Dp,
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = ReadableContentWidth,
    clearSystemSides: Boolean = true,
    content: @Composable (sidePadding: Dp) -> Unit
) {
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val direction = LocalLayoutDirection.current
    // The same on both sides, so the column stays centred
    val systemSide = if (clearSystemSides) {
        max(sides.calculateStartPadding(direction), sides.calculateEndPadding(direction))
    } else {
        0.dp
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        content(max(minPadding + systemSide, (maxWidth - maxContentWidth) / 2))
    }
}

/**
 * [ReadableWidth]'s side padding for a page that spans the whole window, worked out from the
 * window's width so the page needn't be wrapped: at least [minPadding] past any camera cutout
 * or system buttons at the sides, and wider on a wide screen to keep the content a readable
 * column.
 */
@Composable
fun readableSidePadding(minPadding: Dp, maxContentWidth: Dp = ReadableContentWidth): Dp {
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val direction = LocalLayoutDirection.current
    val systemSide = max(sides.calculateStartPadding(direction), sides.calculateEndPadding(direction))
    val windowWidth = LocalConfiguration.current.screenWidthDp.dp
    return max(minPadding + systemSide, (windowWidth - maxContentWidth) / 2)
}
