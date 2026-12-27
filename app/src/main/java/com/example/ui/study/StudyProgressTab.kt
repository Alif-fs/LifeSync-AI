package com.example.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.study.ExamConfig
import com.example.data.study.MasteryLevel
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyProgressSnapshot
import com.example.ui.components.BiometricCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudyProgressTab(
    progress: StudyProgressSnapshot,
    isBangla: Boolean,
    onDrillSubject: (ExamConfig) -> Unit
) {
    val masteryList = remember(progress) {
        SscExamEngine.computeSubjectMastery(progress.selectedGroup, progress)
    }
    val weakList = remember(masteryList) {
        masteryList.filter { it.mastery == MasteryLevel.WEAK }
    }
    val totalAttempted = remember(progress.questionStats) {
        progress.questionStats.values.sumOf { it.attempts }
    }
    val totalCorrect = remember(progress.questionStats) {
        progress.questionStats.values.sumOf { it.correct }
    }
    val overallAcc = if (totalAttempted == 0) null else ((totalCorrect.toDouble() / totalAttempted) * 100.0).toInt()
    val dateFmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Honest Personal KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressKpiBox(
                    label = stringResource(R.string.study_accuracy_label),
                    value = overallAcc?.let { "$it%" } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                ProgressKpiBox(
                    label = stringResource(R.string.study_stats_exams_taken),
                    value = "${progress.examHistory.size}",
                    modifier = Modifier.weight(1f)
                )
                ProgressKpiBox(
                    label = stringResource(R.string.study_stats_answered),
                    value = "$totalAttempted",
                    modifier = Modifier.weight(1f)
                )
                ProgressKpiBox(
                    label = stringResource(R.string.study_stats_streak),
                    value = "${progress.studyStreakDays}d",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weak Areas Spotlight
        if (weakList.isNotEmpty()) {
            item {
                BiometricCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f),
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.24f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.study_stats_weak_spotlight),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        weakList.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = st.subject.title(isBangla),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = (st.accuracyPercent?.let { "$it% · " }.orEmpty()) +
                                            "${st.activeMistakes} mistakes",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Button(
                                    onClick = {
                                        onDrillSubject(
                                            ExamConfig(
                                                titleEn = "${st.subject.titleEn} Drill",
                                                titleBn = "${st.subject.titleBn} অনুশীলন",
                                                subjectIds = setOf(st.subject.id),
                                                questionCount = 0,
                                                timerMinutes = 0,
                                                instantFeedback = true
                                            )
                                        )
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(stringResource(R.string.study_stats_drill_btn))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subject Mastery Bars
        item {
            BiometricCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.study_stats_subject_mastery),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    masteryList.forEach { st ->
                        val acc = st.accuracyPercent
                        val barColor = when (st.mastery) {
                            MasteryLevel.STRONG -> MaterialTheme.colorScheme.primary
                            MasteryLevel.LEARNING -> MaterialTheme.colorScheme.secondary
                            MasteryLevel.WEAK -> MaterialTheme.colorScheme.error
                            MasteryLevel.NEW -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = st.subject.title(isBangla),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = acc?.let { "$it%" } ?: stringResource(R.string.study_stats_not_tested),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = barColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ((acc ?: 0) / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }

        // Exam History Log
        item {
            Text(
                text = stringResource(R.string.study_stats_exam_history),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (progress.examHistory.isEmpty()) {
            item {
                BiometricCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.study_stats_no_exams),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }
        } else {
            items(progress.examHistory, key = { it.id }) { entry ->
                BiometricCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isBangla) entry.titleBn else entry.titleEn,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${dateFmt.format(Date(entry.timestampMillis))} · ${SscExamEngine.formatDuration(entry.durationSeconds)} · ${entry.accuracyPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${SscExamEngine.formatScore(entry.score)}/${entry.maxScore}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (entry.accuracyPercent >= 70) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.study_stats_honest_note),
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
private fun ProgressKpiBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary,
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
