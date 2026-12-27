package com.example.wear.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.wear.R
import com.example.wear.data.local.WearSleepSummaryEntity
import com.example.wear.ui.components.WearKeyValueRow
import com.example.wear.ui.components.WearNoticeCard
import com.example.wear.ui.components.formatMinutes
import com.example.wear.ui.components.formatShortTime

@Composable
fun SleepSummaryScreen(
    latestSleep: WearSleepSummaryEntity?
) {
    val columnState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding
        ) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec)
                ) {
                    Text(
                        text = stringResource(R.string.nav_sleep),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (latestSleep == null) {
                item {
                    WearNoticeCard(
                        icon = Icons.Rounded.Bedtime,
                        message = stringResource(R.string.sleep_no_data),
                        tint = MaterialTheme.colorScheme.secondary,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.transformedHeight(this, spec)
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.sleep_no_data_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                item {
                    Card(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = stringResource(R.string.nav_sleep),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatMinutes(latestSleep.durationMinutes),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${formatShortTime(latestSleep.startMillis)} – ${formatShortTime(latestSleep.endMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.sleep_source_fmt, latestSleep.source),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                val hasStages = listOf(
                    latestSleep.deepMinutes,
                    latestSleep.lightMinutes,
                    latestSleep.remMinutes,
                    latestSleep.awakeMinutes
                ).any { it != null }

                if (hasStages) {
                    item {
                        Card(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = SurfaceTransformation(spec)
                        ) {
                            latestSleep.deepMinutes?.let {
                                WearKeyValueRow(stringResource(R.string.sleep_deep), formatMinutes(it), MaterialTheme.colorScheme.secondary)
                            }
                            latestSleep.lightMinutes?.let {
                                WearKeyValueRow(stringResource(R.string.sleep_light), formatMinutes(it))
                            }
                            latestSleep.remMinutes?.let {
                                WearKeyValueRow(stringResource(R.string.sleep_rem), formatMinutes(it), MaterialTheme.colorScheme.primary)
                            }
                            latestSleep.awakeMinutes?.let {
                                WearKeyValueRow(stringResource(R.string.sleep_awake), formatMinutes(it), MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}
