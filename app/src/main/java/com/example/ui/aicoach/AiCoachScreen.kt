package com.example.ui.aicoach

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.CoachDataScope
import com.example.data.ai.CoachResponseValidator
import com.example.data.ai.CoachTopic
import com.example.data.local.entity.AiMessageEntity
import com.example.ui.components.BiometricCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SectionHeader
import com.example.viewmodel.CoachGenerationState

private data class CoachQuickAction(
    val topic: CoachTopic,
    val labelRes: Int,
    val promptRes: Int,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun AiCoachScreen(
    messages: List<AiMessageEntity>,
    generationState: CoachGenerationState,
    dataScope: CoachDataScope,
    includeHealthConnect: Boolean,
    isOnline: Boolean,
    onToggleIncludeHealthConnect: (Boolean) -> Unit,
    onSendMessage: (String, CoachTopic?) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val isBusy = generationState is CoachGenerationState.Loading ||
        generationState is CoachGenerationState.Validating

    LaunchedEffect(messages.size, generationState) {
        val total = messages.size + if (isBusy || generationState is CoachGenerationState.Error) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val quickActions = remember {
        listOf(
            CoachQuickAction(
                topic = CoachTopic.DAILY_SUMMARY,
                labelRes = R.string.coach_topic_daily,
                promptRes = R.string.coach_action_prompt_daily,
                icon = Icons.Rounded.Today,
                testTag = "coach_action_daily"
            ),
            CoachQuickAction(
                topic = CoachTopic.SLEEP_OBSERVATIONS,
                labelRes = R.string.coach_topic_sleep,
                promptRes = R.string.coach_action_prompt_sleep,
                icon = Icons.Rounded.Bedtime,
                testTag = "coach_action_sleep"
            ),
            CoachQuickAction(
                topic = CoachTopic.NUTRITION_EDUCATION,
                labelRes = R.string.coach_topic_nutrition,
                promptRes = R.string.coach_action_prompt_nutrition,
                icon = Icons.Rounded.Restaurant,
                testTag = "coach_action_nutrition"
            ),
            CoachQuickAction(
                topic = CoachTopic.HYDRATION_REMINDER,
                labelRes = R.string.coach_topic_hydration,
                promptRes = R.string.coach_action_prompt_hydration,
                icon = Icons.Rounded.WaterDrop,
                testTag = "coach_action_hydration"
            ),
            CoachQuickAction(
                topic = CoachTopic.ACTIVITY_BALANCE,
                labelRes = R.string.coach_topic_activity,
                promptRes = R.string.coach_action_prompt_activity,
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                testTag = "coach_action_activity"
            ),
            CoachQuickAction(
                topic = CoachTopic.WEEKLY_REPORT,
                labelRes = R.string.coach_topic_weekly,
                promptRes = R.string.coach_action_prompt_weekly,
                icon = Icons.Rounded.CalendarViewWeek,
                testTag = "coach_action_weekly"
            ),
            CoachQuickAction(
                topic = CoachTopic.MONTHLY_REPORT,
                labelRes = R.string.coach_topic_monthly,
                promptRes = R.string.coach_action_prompt_monthly,
                icon = Icons.Rounded.CalendarMonth,
                testTag = "coach_action_monthly"
            ),
            CoachQuickAction(
                topic = CoachTopic.HABIT_RECOMMENDATIONS,
                labelRes = R.string.coach_topic_habits,
                promptRes = R.string.coach_action_prompt_habits,
                icon = Icons.Rounded.CheckCircleOutline,
                testTag = "coach_action_habits"
            )
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.coach_clear_confirm_title)) },
            text = { Text(stringResource(R.string.coach_clear_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearChat()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("coach_clear_confirm_button")
                ) {
                    Text(stringResource(R.string.coach_clear_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = stringResource(R.string.coach_title),
                subtitle = stringResource(R.string.coach_subtitle),
                trailing = if (messages.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("coach_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.coach_clear_chat),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else null
            )
        }

        // Clean single-line Privacy & Health Connect chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = includeHealthConnect,
                onClick = { onToggleIncludeHealthConnect(!includeHealthConnect) },
                label = {
                    Text(
                        text = if (includeHealthConnect) {
                            stringResource(
                                R.string.coach_hc_included_chip,
                                dataScope.authorizedHealthConnectTypes,
                                dataScope.totalHealthConnectTypes
                            )
                        } else {
                            stringResource(R.string.coach_hc_excluded_chip)
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("coach_hc_privacy_chip")
            )
            if (!isOnline) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.sync_status_offline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Quick-Action Wellness Modes Strip (shown once a conversation begins to keep welcome view super clean)
        if (messages.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickActions.forEach { action ->
                    val promptText = stringResource(action.promptRes)
                    Surface(
                        onClick = {
                            if (!isBusy) {
                                onDismissError()
                                onSendMessage(promptText, action.topic)
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag(action.testTag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(action.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Messages area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && !isBusy) {
                item(key = "empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_coach_orb),
                            contentDescription = stringResource(R.string.cd_ai_orb),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.coach_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.coach_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.coach_privacy_short),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val starterPrompts = listOf(
                            stringResource(R.string.coach_prompt_1) to CoachTopic.ACTIVITY_BALANCE,
                            stringResource(R.string.coach_prompt_2) to CoachTopic.HYDRATION_REMINDER,
                            stringResource(R.string.coach_prompt_3) to CoachTopic.NUTRITION_EDUCATION,
                            stringResource(R.string.coach_prompt_4) to CoachTopic.SLEEP_OBSERVATIONS
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            starterPrompts.forEachIndexed { index, (prompt, topic) ->
                                Surface(
                                    onClick = { onSendMessage(prompt, topic) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("coach_prompt_$index")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                if (msg.role == "user") {
                    ChatBubble(isUser = true, text = msg.content)
                } else {
                    val structured = remember(msg.content) {
                        CoachResponseValidator.tryDecodeStoredResponse(msg.content)
                    }
                    if (structured != null) {
                        CoachStructuredCard(
                            response = structured,
                            onFollowUpClick = { prompt ->
                                if (!isBusy) {
                                    onSendMessage(prompt, null)
                                }
                            }
                        )
                    } else {
                        // Graceful compatibility for legacy plain-text messages
                        ChatBubble(isUser = false, text = msg.content)
                    }
                }
            }

            when (generationState) {
                is CoachGenerationState.Loading, is CoachGenerationState.Validating -> item(key = "loading") {
                    BiometricCard(modifier = Modifier.widthIn(max = 280.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = if (generationState is CoachGenerationState.Validating) {
                                    stringResource(R.string.coach_validating)
                                } else {
                                    stringResource(R.string.coach_thinking)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is CoachGenerationState.Error -> item(key = "error") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ErrorBanner(message = generationState.message)
                        AnimatedVisibility(visible = generationState.isSafetyBlocked) {
                            Text(
                                text = stringResource(R.string.coach_safety_blocked_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }

                CoachGenerationState.Idle -> Unit
            }
        }

        // Disclaimer + Composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.coach_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(stringResource(R.string.coach_input_hint)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_input_field")
                )
                Spacer(modifier = Modifier.width(2.dp))
                Surface(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty() && !isBusy) {
                            inputText = ""
                            onSendMessage(toSend, null)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isBusy,
                    shape = CircleShape,
                    color = if (inputText.isNotBlank() && !isBusy) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("coach_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.coach_send),
                            tint = if (inputText.isNotBlank() && !isBusy) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    isUser: Boolean,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(
                1.dp,
                if (isUser) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                }
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = if (isUser) {
                        stringResource(R.string.coach_role_user)
                    } else {
                        stringResource(R.string.coach_role_assistant)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUser) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
