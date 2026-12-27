package com.example.ui.study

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.study.ActiveExamSession
import com.example.data.study.ExamResultSummary
import com.example.data.study.McqDifficulty
import com.example.data.study.SscExamEngine
import com.example.ui.components.BiometricCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun StudyExamRunnerScreen(
    session: ActiveExamSession,
    isBangla: Boolean,
    onFinishExam: (ExamResultSummary) -> Unit,
    onExitWithoutSaving: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentIndex by remember(session.id) { mutableIntStateOf(0) }
    val answers = remember(session.id) { mutableStateMapOf<String, Int>() }
    var elapsedSeconds by remember(session.id) { mutableIntStateOf(0) }
    var showSubmitDialog by remember { mutableStateOf(false) }

    val totalTimerSeconds = session.config.timerMinutes * 60
    val hasTimer = totalTimerSeconds > 0
    val remainingSeconds = (totalTimerSeconds - elapsedSeconds).coerceAtLeast(0)

    fun submitNow() {
        val result = SscExamEngine.scoreSession(
            session = session,
            answers = answers.toMap(),
            durationSeconds = elapsedSeconds.coerceAtLeast(1)
        )
        onFinishExam(result)
    }

    LaunchedEffect(session.id) {
        while (true) {
            delay(1_000L)
            elapsedSeconds++
            if (hasTimer && elapsedSeconds >= totalTimerSeconds) {
                submitNow()
                break
            }
        }
    }

    if (showSubmitDialog) {
        val unanswered = (session.items.size - answers.size).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(stringResource(R.string.study_exam_submit_title)) },
            text = { Text(stringResource(R.string.study_exam_submit_body, unanswered)) },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        submitNow()
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.study_exam_submit))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSubmitDialog = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    val item = session.items.getOrNull(currentIndex) ?: return
    val selectedOption = answers[item.mcq.id]
    val showFeedback = session.config.instantFeedback && selectedOption != null
    val optionLetters = if (isBangla) listOf("ক", "খ", "গ", "ঘ") else listOf("A", "B", "C", "D")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top status bar: Progress + Timer Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.study_exam_question_of, currentIndex + 1, session.items.size),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (hasTimer && remainingSeconds <= 60) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (hasTimer && remainingSeconds <= 60) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = SscExamEngine.formatDuration(if (hasTimer) remainingSeconds else elapsedSeconds),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (hasTimer && remainingSeconds <= 60) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { (answers.size.toFloat() / session.items.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerLow,
            strokeCap = StrokeCap.Round
        )

        // Navigator Dots Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            session.items.forEachIndexed { idx, qItem ->
                val isCurrent = idx == currentIndex
                val isAnswered = answers.containsKey(qItem.mcq.id)
                Surface(
                    modifier = Modifier
                        .size(38.dp)
                        .clickable { currentIndex = idx },
                    shape = CircleShape,
                    color = when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        // Scrollable Question Body
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BiometricCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBangla) item.subjectTitleBn else item.subjectTitleEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = item.mcq.boardBadge(isBangla),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    val diffLabel = when (item.mcq.difficulty) {
                                        McqDifficulty.EASY -> stringResource(R.string.study_diff_easy)
                                        McqDifficulty.MEDIUM -> stringResource(R.string.study_diff_medium)
                                        McqDifficulty.HARD -> stringResource(R.string.study_diff_hard)
                                    }
                                    Text(
                                        text = diffLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = item.mcq.question(isBangla),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            itemsIndexed(item.mcq.options(isBangla)) { idx, optText ->
                val isSelected = selectedOption == idx
                val isCorrect = idx == item.mcq.correctIndex

                val bg = when {
                    showFeedback && isCorrect -> MaterialTheme.colorScheme.primaryContainer
                    showFeedback && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    isSelected -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLowest
                }
                val border = when {
                    showFeedback && isCorrect -> MaterialTheme.colorScheme.primary
                    showFeedback && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    isSelected -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { answers[item.mcq.id] = idx }
                        .testTag("exam_option_$idx"),
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    border = BorderStroke(1.2.dp, border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = optionLetters.getOrElse(idx) { "${idx + 1}" },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (showFeedback) {
                item {
                    val isRight = selectedOption == item.mcq.correctIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isRight) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isRight) {
                                    stringResource(R.string.study_mcq_correct)
                                } else {
                                    stringResource(R.string.study_mcq_incorrect)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = item.mcq.explanation(isBangla),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val tip = item.mcq.detailedNote(isBangla)
                            if (tip.isNotBlank()) {
                                Text(
                                    text = "${stringResource(R.string.study_exam_tip_label)}: $tip",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { if (currentIndex > 0) currentIndex-- else onExitWithoutSaving() },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(
                    if (currentIndex > 0) stringResource(R.string.study_exam_prev)
                    else stringResource(R.string.study_exam_exit)
                )
            }

            if (currentIndex < session.items.lastIndex) {
                Button(
                    onClick = { currentIndex++ },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.study_exam_next))
                }
            } else {
                Button(
                    onClick = {
                        if (answers.size < session.items.size) showSubmitDialog = true else submitNow()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("exam_submit_button")
                ) {
                    Text(stringResource(R.string.study_exam_submit))
                }
            }
        }
    }
}

@Composable
fun StudyExamResultScreen(
    result: ExamResultSummary,
    isBangla: Boolean,
    onRetryWrongOnly: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wrongCount = result.wrongCount
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Score Card
        item {
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_result_hero_card"),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.study_result_title),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isBangla) result.titleBn else result.titleEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${SscExamEngine.formatScore(result.rawScore)}/${SscExamEngine.formatScore(result.maxScore)}",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResultStatBox(stringResource(R.string.study_result_correct), "${result.correctCount}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        ResultStatBox(stringResource(R.string.study_result_wrong), "${result.wrongCount}", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                        ResultStatBox(stringResource(R.string.study_result_skipped), "${result.skippedCount}", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                        ResultStatBox(stringResource(R.string.study_result_time), SscExamEngine.formatDuration(result.durationSeconds), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    }

                    if (result.negativeMarking) {
                        Text(
                            text = stringResource(R.string.study_result_negative_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (wrongCount > 0) {
                    OutlinedButton(
                        onClick = onRetryWrongOnly,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.study_result_retry_wrong, wrongCount))
                    }
                }
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("exam_result_done_button")
                ) {
                    Text(stringResource(R.string.study_result_done))
                }
            }
        }

        // Subject breakdown
        if (result.subjectBreakdowns.size > 1) {
            item {
                BiometricCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.study_result_subject_breakdown),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        result.subjectBreakdowns.forEach { b ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isBangla) b.titleBn else b.titleEn,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${b.correct}/${b.total} (${b.accuracyPercent}%)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (b.accuracyPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (b.accuracyPercent >= 70) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }

        // Solution Review
        item {
            Text(
                text = stringResource(R.string.study_result_review_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        itemsIndexed(result.items) { idx, item ->
            val userAns = result.answers[item.mcq.id]
            val correctIdx = item.mcq.correctIndex
            val isRight = userAns == correctIdx
            val opts = item.mcq.options(isBangla)

            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = item.mcq.boardBadge(isBangla),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = if (isBangla) item.subjectTitleBn else item.subjectTitleEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isRight) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                            contentDescription = null,
                            tint = if (isRight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Text(
                            text = "${idx + 1}. ${item.mcq.question(isBangla)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (!isRight && userAns != null) {
                        Text(
                            text = "${stringResource(R.string.study_mistakes_your_ans)}: ${opts.getOrNull(userAns).orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = "${stringResource(R.string.study_mistakes_correct_ans)}: ${opts.getOrNull(correctIdx).orEmpty()}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = item.mcq.explanation(isBangla),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val tip = item.mcq.detailedNote(isBangla)
                    if (tip.isNotBlank()) {
                        Text(
                            text = "${stringResource(R.string.study_exam_tip_label)}: $tip",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ResultStatBox(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = color,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
