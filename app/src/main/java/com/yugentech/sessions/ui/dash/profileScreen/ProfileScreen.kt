package com.yugentech.sessions.ui.dash.profileScreen

import com.yugentech.sessions.ui.components.isTwoPane
import com.yugentech.sessions.ui.components.TwoPaneMaxWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import com.yugentech.sessions.localization.currentLocale
import androidx.compose.ui.platform.LocalContext
import com.yugentech.sessions.R
import androidx.compose.ui.res.stringResource
import com.yugentech.sessions.ui.dash.mainScreen.components.bottomBarInset
import com.yugentech.sessions.ui.dash.mainScreen.components.topBarInset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.yugentech.sessions.user.model.UserData
import com.yugentech.sessions.theme.tokens.corners
import com.yugentech.sessions.theme.tokens.spacing
import com.yugentech.sessions.ui.dash.mainScreen.components.SectionHeader
import com.yugentech.sessions.ui.dash.profileScreen.components.AvatarPickerSheet
import com.yugentech.sessions.ui.dash.profileScreen.components.EditNameSheet
import com.yugentech.sessions.ui.dash.profileScreen.components.EmptySessionsCard
import com.yugentech.sessions.ui.dash.profileScreen.components.ProfileCard
import com.yugentech.sessions.ui.dash.profileScreen.components.SessionHistoryItem
import com.yugentech.sessions.ui.dash.util.dateHeader
import com.yugentech.sessions.ui.dash.util.formatTime
import com.yugentech.sessions.ui.dash.util.monthlyHeader
import com.yugentech.sessions.ui.dash.util.weeklyHeader
import com.yugentech.sessions.utils.AppConstants.EMPTY
import com.yugentech.sessions.viewModels.ProfileViewModel
import com.yugentech.sessions.viewModels.SessionSortOption
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(
    userId: String,
    modifier: Modifier = Modifier,
    profileViewModel: ProfileViewModel,
    onViewInsights: () -> Unit = {},
    isGuest: Boolean = false
) {
    val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()

    // A guest has no name until they pick one, so they're shown as "Guest"
    val guestName = stringResource(R.string.guest_name)
    val shownUser = (profileUiState.user ?: UserData(name = EMPTY)).let { user ->
        if (isGuest && user.name == null) user.copy(name = guestName) else user
    }

    // The name and avatar are edited in sheets right here (there's no Edit Profile screen).
    var showNameSheet by rememberSaveable { mutableStateOf(false) }
    var showAvatarSheet by rememberSaveable { mutableStateOf(false) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var sessionToDeleteId by remember { mutableStateOf<String?>(null) }

    var showGroupDeleteDialog by remember { mutableStateOf(false) }
    var groupDeleteTitle by remember { mutableStateOf("") }
    var sessionsToGroupDelete by remember { mutableStateOf<List<String>>(emptyList()) }

    val haptic = LocalHapticFeedback.current

    LaunchedEffect(userId) {
        profileViewModel.loadProfile(userId)
    }

    val context = LocalContext.current
    // Keyed on the locale too: the headers are formatted in the app's language
    val locale = currentLocale()
    val groupedSessions = remember(profileUiState.sessions, profileUiState.sortOption, locale) {
        profileUiState.sessions.groupBy { session ->
            when (profileUiState.sortOption) {
                SessionSortOption.DAILY -> dateHeader(context, session.timestamp)
                SessionSortOption.WEEKLY -> weeklyHeader(context, session.timestamp)
                SessionSortOption.MONTHLY -> monthlyHeader(context, session.timestamp)
            }
        }
    }

    val profileCard: @Composable () -> Unit = {
        ProfileCard(
            userData = shownUser,
            onEditName = { showNameSheet = true },
            onEditAvatar = { showAvatarSheet = true },
            onViewInsights = onViewInsights,
            streakCount = profileUiState.streakCount
        )
    }
    val profileHeader: @Composable () -> Unit = {
        SectionHeader(
            title = stringResource(R.string.profile_title),
            icon = Icons.Filled.Person
        )
    }
    // The history, a header per day, week or month with its sessions beneath
    val historyItems: LazyListScope.() -> Unit = {
        groupedSessions.entries.forEachIndexed { groupIndex, entry ->
            val (dateHeader, sessionsInGroup) = entry
            val totalDuration = sessionsInGroup.sumOf { it.duration.toLong() }

            item(key = "header_$groupIndex") {
                SectionHeader(
                    title = dateHeader,
                    icon = Icons.Default.DateRange,
                    trailingText = formatTime(totalDuration),
                    onDelete = {
                        groupDeleteTitle = dateHeader
                        sessionsToGroupDelete = sessionsInGroup.map { it.sessionId }
                        showGroupDeleteDialog = true
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                    }
                )
            }

            itemsIndexed(
                items = sessionsInGroup,
                key = { _, session -> session.sessionId }
            ) { index, session ->
                Box(modifier = Modifier.animateItem()) {
                    SessionHistoryItem(
                        session = session,
                        index = index,
                        totalCount = sessionsInGroup.size,
                        onDelete = {
                            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            sessionToDeleteId = session.sessionId
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }
    }

    if (isTwoPane()) {
        // With width to spare (a phone on its side, a tablet) the profile stays in view on the
        // left while the history scrolls on its own down the right
        val listPadding = PaddingValues(top = topBarInset, bottom = bottomBarInset + 8.dp)
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = MaterialTheme.spacing.m)
                // Kept together in the middle of a wide tablet
                .wrapContentWidth()
                .widthIn(max = TwoPaneMaxWidth),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.m)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(listPadding)
            ) {
                profileHeader()
                profileCard()
            }
            if (profileUiState.sessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .padding(listPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptySessionsCard()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs),
                    content = historyItems
                )
            }
        }
    } else if (profileUiState.sessions.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(
                    start = MaterialTheme.spacing.m,
                    top = topBarInset,
                    end = MaterialTheme.spacing.m,
                    bottom = bottomBarInset + 8.dp
                )
        ) {
            profileHeader()
            profileCard()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EmptySessionsCard()
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = MaterialTheme.spacing.m,
                top = topBarInset,
                end = MaterialTheme.spacing.m,
                bottom = bottomBarInset + 8.dp
            ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xxs)
        ) {
            item(key = "profile_header") { profileHeader() }
            item(key = "profile_card") { profileCard() }
            historyItems()
        }
    }

    // --- Sheets ---
    val user = profileUiState.user
    if (showNameSheet && user != null) {
        EditNameSheet(
            currentName = user.name.orEmpty(),
            onSave = { name ->
                profileViewModel.updateName(name)
                showNameSheet = false
            },
            onDismiss = { showNameSheet = false }
        )
    }

    if (showAvatarSheet && user != null) {
        AvatarPickerSheet(
            selectedAvatarId = user.avatarId ?: 0,
            onAvatarSelected = profileViewModel::updateAvatar,
            onDismiss = { showAvatarSheet = false }
        )
    }

    // --- Dialogs ---
    if (showGroupDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                showGroupDeleteDialog = false
                sessionsToGroupDelete = emptyList()
            },
            title = {
                val groupType = when (profileUiState.sortOption) {
                    SessionSortOption.DAILY -> R.string.profile_delete_day
                    SessionSortOption.WEEKLY -> R.string.profile_delete_week
                    SessionSortOption.MONTHLY -> R.string.profile_delete_month
                }
                Text(stringResource(groupType), style = MaterialTheme.typography.headlineSmall)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.m),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(MaterialTheme.corners.medium),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = groupDeleteTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(
                                horizontal = MaterialTheme.spacing.m,
                                vertical = MaterialTheme.spacing.s
                            )
                        )
                    }

                    Text(
                        text = stringResource(R.string.profile_delete_group_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            shape = RoundedCornerShape(MaterialTheme.corners.large),
            confirmButton = {
                Button(
                    onClick = {
                        profileViewModel.deleteSessions(sessionsToGroupDelete)
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        showGroupDeleteDialog = false
                        sessionsToGroupDelete = emptyList()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.delete_all_sessions_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showGroupDeleteDialog = false
                        sessionsToGroupDelete = emptyList()
                    }
                ) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    }

    if (showDeleteDialog && sessionToDeleteId != null) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                sessionToDeleteId = null
            },
            title = {
                Text(stringResource(R.string.profile_delete_session_title), style = MaterialTheme.typography.headlineSmall)
            },
            text = {
                Text(
                    stringResource(R.string.profile_delete_session_message),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            shape = RoundedCornerShape(MaterialTheme.corners.large),
            confirmButton = {
                Button(
                    onClick = {
                        profileViewModel.deleteSession(sessionToDeleteId!!)
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        showDeleteDialog = false
                        sessionToDeleteId = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        sessionToDeleteId = null
                    }
                ) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    }
}