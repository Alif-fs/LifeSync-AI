package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.NutritionLogDto
import com.example.data.streak.StreakSnapshot
import com.example.data.admin.AppAnnouncement
import com.example.data.admin.AppReleaseConfig
import com.example.data.study.StudyGroup
import com.example.data.study.StudyHubTab
import com.example.ui.admin.HomeAnnouncementBanner
import com.example.ui.admin.HomeUpdateBanner
import com.example.ui.components.BiometricCard
import com.example.ui.components.LifeSyncDestination
import com.example.ui.components.MetricValueText
import com.example.ui.components.NoFapStreakCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StreakSummaryCard
import com.example.viewmodel.DataUiState

@Composable
fun HomeScreen(
    displayName: String,
    isGuest: Boolean,
    isSigningIn: Boolean,
    showSignInSuggestionBanner: Boolean,
    localPendingCount: Int,
    healthState: DataUiState<List<HealthMetricDto>>,
    nutritionState: DataUiState<List<NutritionLogDto>>,
    activityState: DataUiState<List<ActivityLogDto>>,
    cachedRecordCount: Int,
    onSignInClick: () -> Unit,
    onDismissSuggestion: () -> Unit,
    onNavigate: (LifeSyncDestination) -> Unit,
    isOnline: Boolean = true,
    isBackgroundSyncRunning: Boolean = false,
    syncPendingCount: Int = 0,
    syncFailedCount: Int = 0,
    streakSnapshot: StreakSnapshot = StreakSnapshot(),
    noFapStartMillis: Long = 0L,
    noFapBestDays: Int = 0,
    noFapResetCount: Int = 0,
    onStartNoFap: () -> Unit = {},
    onResetNoFap: () -> Unit = {},
    studyProgressPercent: Int = 0,
    studyGroup: StudyGroup = StudyGroup.SCIENCE,
    studyTotalMcqs: Int = 0,
    studyMistakeCount: Int = 0,
    studyStreakDays: Int = 0,
    onOpenStudyHub: (StudyHubTab) -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    isBangla: Boolean = false,
    announcementBanner: AppAnnouncement? = null,
    onDismissAnnouncement: () -> Unit = {},
    updateBannerRelease: AppReleaseConfig? = null,
    showMaintenanceAdminPreview: Boolean = false,
    studyHubEnabled: Boolean = true,
    streaksEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val healthCount = (healthState as? DataUiState.Success)?.data.orEmpty()
        .count { !HealthMetricType.isRemoved(it.metricType) }
    val nutritionCount = (nutritionState as? DataUiState.Success)?.data?.size ?: 0
    val activityCount = (activityState as? DataUiState.Success)?.data?.size ?: 0

    val greetingText = if (displayName.isNotBlank()) {
        stringResource(R.string.home_greeting_named, displayName.substringBefore(" "))
    } else {
        stringResource(R.string.home_greeting_default)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Calm Greeting + Status Pill
        item {
            SectionHeader(
                title = greetingText,
                subtitle = stringResource(R.string.home_subtitle_simple),
                trailing = {
                    val (pillLabel, pillColor) = when {
                        isGuest -> stringResource(R.string.home_status_local_only) to MaterialTheme.colorScheme.secondary
                        !isOnline && syncPendingCount > 0 ->
                            stringResource(R.string.sync_status_offline_queued, syncPendingCount) to MaterialTheme.colorScheme.secondary
                        !isOnline ->
                            stringResource(R.string.sync_status_offline) to MaterialTheme.colorScheme.error
                        isBackgroundSyncRunning ->
                            stringResource(R.string.sync_status_syncing) to MaterialTheme.colorScheme.primary
                        syncFailedCount > 0 ->
                            stringResource(R.string.sync_status_failed, syncFailedCount) to MaterialTheme.colorScheme.error
                        syncPendingCount > 0 ->
                            stringResource(R.string.sync_status_pending, syncPendingCount) to MaterialTheme.colorScheme.secondary
                        else -> stringResource(R.string.sync_status_synced) to MaterialTheme.colorScheme.primary
                    }
                    StatusPill(
                        label = pillLabel,
                        accentColor = pillColor,
                        modifier = Modifier.testTag("home_sync_status_pill")
                    )
                }
            )
        }

        if (showMaintenanceAdminPreview) {
            item {
                StatusPill(
                    label = stringResource(R.string.admin_maintenance_preview_pill),
                    accentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("home_maintenance_admin_pill")
                )
            }
        }

        if (announcementBanner != null && announcementBanner.isVisible()) {
            item {
                HomeAnnouncementBanner(
                    announcement = announcementBanner,
                    isBangla = isBangla,
                    onDismiss = onDismissAnnouncement
                )
            }
        }

        if (updateBannerRelease != null) {
            item {
                HomeUpdateBanner(
                    release = updateBannerRelease,
                    isBangla = isBangla
                )
            }
        }

        // Featured SSC 2027 Pro Study Hub Card (above the fold with 1-tap module pills)
        if (studyHubEnabled) item {
            val groupLabel = when (studyGroup) {
                StudyGroup.SCIENCE -> stringResource(R.string.study_group_science)
                StudyGroup.BUSINESS -> stringResource(R.string.study_group_business)
                StudyGroup.HUMANITIES -> stringResource(R.string.study_group_humanities)
            }
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStudyHub(StudyHubTab.LEARN) }
                    .testTag("home_open_study_hub_card"),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.study_home_card_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (studyStreakDays > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = stringResource(R.string.study_streak_badge, studyStreakDays),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (studyTotalMcqs > 0) {
                                    stringResource(R.string.study_home_card_sub_pro, groupLabel, studyTotalMcqs)
                                } else {
                                    stringResource(R.string.study_home_card_sub)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = if (studyProgressPercent > 0) {
                                    "$studyProgressPercent%"
                                } else {
                                    stringResource(R.string.study_open_cta)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudyHubTab.entries.forEach { tab ->
                            val label = when (tab) {
                                StudyHubTab.LEARN -> stringResource(R.string.study_tab_learn)
                                StudyHubTab.TEST -> stringResource(R.string.study_tab_test)
                                StudyHubTab.BOARDS -> stringResource(R.string.study_tab_boards)
                                StudyHubTab.MISTAKES -> {
                                    val base = stringResource(R.string.study_tab_mistakes)
                                    if (studyMistakeCount > 0) "$base ($studyMistakeCount)" else base
                                }
                                StudyHubTab.ROUTINE -> stringResource(R.string.study_tab_routine)
                                StudyHubTab.PROGRESS -> stringResource(R.string.study_tab_progress)
                            }
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onOpenStudyHub(tab) }
                                    .testTag("home_study_tab_${tab.name.lowercase()}"),
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    if (tab == StudyHubTab.MISTAKES && studyMistakeCount > 0) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    }
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (tab == StudyHubTab.MISTAKES && studyMistakeCount > 0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gentle dismissible Sign-In suggestion banner for Guest mode
        item {
            AnimatedVisibility(visible = isGuest && showSignInSuggestionBanner) {
                BiometricCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_sign_in_suggestion_card"),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.34f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 8.dp, end = 6.dp, bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.guest_suggestion_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onDismissSuggestion,
                                modifier = Modifier.testTag("home_dismiss_sign_in_suggestion")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.guest_suggestion_dismiss),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (localPendingCount > 0) {
                            Text(
                                text = stringResource(R.string.guest_sync_pending_count, localPendingCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onSignInClick,
                                enabled = !isSigningIn,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_suggestion_sign_in_button")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = stringResource(R.string.auth_sign_in_google),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = onDismissSuggestion,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(stringResource(R.string.guest_suggestion_later))
                            }
                        }
                    }
                }
            }
        }

        if (streaksEnabled) {
            // Compact Daily Streak Card (milestones expand on tap)
            item {
                StreakSummaryCard(snapshot = streakSnapshot)
            }

            // Private On-Device No-Fap Streak Card
            item {
                NoFapStreakCard(
                    startMillis = noFapStartMillis,
                    storedBestDays = noFapBestDays,
                    resetCount = noFapResetCount,
                    onStartStreak = onStartNoFap,
                    onResetStreak = onResetNoFap
                )
            }
        }

        // One-Tap Quick Actions Row (Sleep, Meal, Move, Coach)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCircleButton(
                    label = stringResource(R.string.home_action_sleep),
                    icon = Icons.Rounded.Bedtime,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { onNavigate(LifeSyncDestination.HEALTH) },
                    testTag = "home_quick_health",
                    modifier = Modifier.weight(1f)
                )
                QuickActionCircleButton(
                    label = stringResource(R.string.home_action_meal),
                    icon = Icons.Rounded.Restaurant,
                    accent = MaterialTheme.colorScheme.secondary,
                    onClick = { onNavigate(LifeSyncDestination.NUTRITION) },
                    testTag = "home_quick_nutrition",
                    modifier = Modifier.weight(1f)
                )
                QuickActionCircleButton(
                    label = stringResource(R.string.home_action_move),
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    accent = MaterialTheme.colorScheme.tertiary,
                    onClick = { onNavigate(LifeSyncDestination.ACTIVITY) },
                    testTag = "home_quick_activity",
                    modifier = Modifier.weight(1f)
                )
                QuickActionCircleButton(
                    label = stringResource(R.string.home_action_coach),
                    icon = Icons.Rounded.AutoAwesome,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { onNavigate(LifeSyncDestination.AI_COACH) },
                    testTag = "home_quick_coach",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Clean 2×2 Overview Grid (zero technical jargon)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.home_overview_simple),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewMetricTile(
                        title = stringResource(R.string.health_title),
                        count = healthCount,
                        icon = Icons.Rounded.Bedtime,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onNavigate(LifeSyncDestination.HEALTH) },
                        testTag = "home_tile_health",
                        modifier = Modifier.weight(1f)
                    )
                    OverviewMetricTile(
                        title = stringResource(R.string.home_card_nutrition_title),
                        count = nutritionCount,
                        icon = Icons.Rounded.Restaurant,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { onNavigate(LifeSyncDestination.NUTRITION) },
                        testTag = "home_tile_nutrition",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewMetricTile(
                        title = stringResource(R.string.home_card_activity_title),
                        count = activityCount,
                        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                        accent = MaterialTheme.colorScheme.tertiary,
                        onClick = { onNavigate(LifeSyncDestination.ACTIVITY) },
                        testTag = "home_tile_activity",
                        modifier = Modifier.weight(1f)
                    )
                    BiometricCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenAnalytics)
                            .testTag("home_open_analytics_card"),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            MetricValueText(
                                value = if (cachedRecordCount == 0) {
                                    stringResource(R.string.common_no_data_dash)
                                } else {
                                    cachedRecordCount.toString()
                                },
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.analytics_home_card_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.home_card_stats_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Calm minimal footer pointer
        item {
            Text(
                text = "${stringResource(R.string.home_no_fake_notice)} ${stringResource(R.string.home_settings_hint)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionCircleButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OverviewMetricTile(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    BiometricCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            MetricValueText(
                value = if (count == 0) stringResource(R.string.common_no_data_dash) else count.toString(),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (count == 0) {
                    stringResource(R.string.home_card_no_entries)
                } else {
                    stringResource(R.string.home_card_entries_count, count)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
