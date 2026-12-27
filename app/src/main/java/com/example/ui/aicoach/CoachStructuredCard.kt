package com.example.ui.aicoach

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.CoachDataWindow
import com.example.data.ai.CoachMeasuredSource
import com.example.data.ai.CoachRecommendationCategory
import com.example.data.ai.CoachStructuredResponse
import com.example.data.ai.CoachTopic
import com.example.data.ai.CoachUncertaintyLevel
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachStructuredCard(
    response: CoachStructuredResponse,
    onFollowUpClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLimitations by remember { mutableStateOf(false) }

    val uncertaintyColor = when (response.uncertaintyLevel) {
        CoachUncertaintyLevel.LOW -> MaterialTheme.colorScheme.primary
        CoachUncertaintyLevel.MEDIUM -> MaterialTheme.colorScheme.tertiary
        CoachUncertaintyLevel.HIGH -> MaterialTheme.colorScheme.error
    }
    val uncertaintyLabel = when (response.uncertaintyLevel) {
        CoachUncertaintyLevel.LOW -> stringResource(R.string.coach_uncertainty_low)
        CoachUncertaintyLevel.MEDIUM -> stringResource(R.string.coach_uncertainty_medium)
        CoachUncertaintyLevel.HIGH -> stringResource(R.string.coach_uncertainty_high)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("coach_structured_card"),
        shape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 6.dp,
            bottomEnd = 20.dp
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header badges: Role, Topic, Uncertainty
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallBadge(
                    icon = topicIcon(response.topic),
                    label = topicLabel(response.topic),
                    accent = MaterialTheme.colorScheme.secondary
                )
                if (response.dataWindow != CoachDataWindow.GENERAL) {
                    SmallBadge(
                        icon = null,
                        label = dataWindowLabel(response.dataWindow),
                        accent = MaterialTheme.colorScheme.primary
                    )
                }
                StatusPill(
                    label = uncertaintyLabel,
                    accentColor = uncertaintyColor
                )
            }

            // Headline & Summary
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = response.headline,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = response.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Measured Data section (strictly real authorized logs)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.coach_section_measured),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (response.measuredFacts.isEmpty()) {
                        Text(
                            text = stringResource(R.string.coach_no_measured_data_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        response.measuredFacts.forEach { fact ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fact.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = sourceLabel(fact.source),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = fact.value,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // AI Estimates & Observations (visually distinct from measured data)
            if (response.aiEstimatesAndObservations.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.coach_section_ai_estimates),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        response.aiEstimatesAndObservations.forEach { obs ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = obs,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Gentle Recommendations
            if (response.recommendations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.coach_section_recommendations),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    response.recommendations.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon(rec.category),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = rec.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rec.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Missing / Unavailable Data
            if (response.missingOrUnavailableData.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.coach_section_missing_data),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        response.missingOrUnavailableData.forEach { missing ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = missing,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Uncertainty & Limitations Footer
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${stringResource(R.string.coach_uncertainty_prefix)}: ${response.uncertaintyExplanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { showLimitations = !showLimitations },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("coach_limitations_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.coach_limitations_label),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showLimitations) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = showLimitations) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = response.limitations,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = response.safetyNotice,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (response.modelName != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.coach_validated_footer),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Follow-up chips
            if (response.followUpSuggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    response.followUpSuggestions.forEachIndexed { idx, prompt ->
                        Surface(
                            onClick = { onFollowUpClick(prompt) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("coach_followup_$idx")
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallBadge(
    icon: ImageVector?,
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

@Composable
private fun topicLabel(topic: CoachTopic): String = when (topic) {
    CoachTopic.DAILY_SUMMARY -> stringResource(R.string.coach_topic_daily)
    CoachTopic.SLEEP_OBSERVATIONS -> stringResource(R.string.coach_topic_sleep)
    CoachTopic.NUTRITION_EDUCATION -> stringResource(R.string.coach_topic_nutrition)
    CoachTopic.HYDRATION_REMINDER -> stringResource(R.string.coach_topic_hydration)
    CoachTopic.ACTIVITY_BALANCE -> stringResource(R.string.coach_topic_activity)
    CoachTopic.WEEKLY_REPORT -> stringResource(R.string.coach_topic_weekly)
    CoachTopic.MONTHLY_REPORT -> stringResource(R.string.coach_topic_monthly)
    CoachTopic.HABIT_RECOMMENDATIONS -> stringResource(R.string.coach_topic_habits)
    CoachTopic.GENERAL_QA -> stringResource(R.string.coach_topic_general)
}

@Composable
private fun dataWindowLabel(window: CoachDataWindow): String = when (window) {
    CoachDataWindow.DAILY -> stringResource(R.string.coach_window_daily)
    CoachDataWindow.WEEKLY -> stringResource(R.string.coach_window_weekly)
    CoachDataWindow.MONTHLY -> stringResource(R.string.coach_window_monthly)
    CoachDataWindow.GENERAL -> stringResource(R.string.coach_topic_general)
}

@Composable
private fun sourceLabel(source: CoachMeasuredSource): String = when (source) {
    CoachMeasuredSource.MANUAL -> stringResource(R.string.coach_source_manual)
    CoachMeasuredSource.WEAR_OS -> stringResource(R.string.coach_source_wear_os)
    CoachMeasuredSource.HEALTH_CONNECT -> stringResource(R.string.coach_source_health_connect)
    CoachMeasuredSource.AGGREGATED_LOGS -> stringResource(R.string.coach_source_aggregated)
}

private fun topicIcon(topic: CoachTopic): ImageVector = when (topic) {
    CoachTopic.DAILY_SUMMARY -> Icons.Rounded.Today
    CoachTopic.SLEEP_OBSERVATIONS -> Icons.Rounded.Bedtime
    CoachTopic.NUTRITION_EDUCATION -> Icons.Rounded.Restaurant
    CoachTopic.HYDRATION_REMINDER -> Icons.Rounded.WaterDrop
    CoachTopic.ACTIVITY_BALANCE -> Icons.AutoMirrored.Rounded.DirectionsWalk
    CoachTopic.WEEKLY_REPORT -> Icons.Rounded.CalendarViewWeek
    CoachTopic.MONTHLY_REPORT -> Icons.Rounded.CalendarMonth
    CoachTopic.HABIT_RECOMMENDATIONS -> Icons.Rounded.CheckCircleOutline
    CoachTopic.GENERAL_QA -> Icons.Rounded.AutoAwesome
}

private fun categoryIcon(category: CoachRecommendationCategory): ImageVector = when (category) {
    CoachRecommendationCategory.SLEEP -> Icons.Rounded.Bedtime
    CoachRecommendationCategory.NUTRITION -> Icons.Rounded.Restaurant
    CoachRecommendationCategory.HYDRATION -> Icons.Rounded.WaterDrop
    CoachRecommendationCategory.ACTIVITY -> Icons.AutoMirrored.Rounded.DirectionsWalk
    CoachRecommendationCategory.HABIT -> Icons.Rounded.CheckCircleOutline
    CoachRecommendationCategory.MINDFULNESS -> Icons.Rounded.SelfImprovement
}
