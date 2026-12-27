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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.study.EducationBoard
import com.example.data.study.ExamConfig
import com.example.data.study.McqDifficulty
import com.example.data.study.SscCurriculumRepository
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyProgressSnapshot
import com.example.ui.components.BiometricCard

@Composable
fun StudyTestTab(
    progress: StudyProgressSnapshot,
    isBangla: Boolean,
    onStartExam: (ExamConfig) -> Unit
) {
    val groupSubjects = remember(progress.selectedGroup) {
        SscCurriculumRepository.subjectsForGroup(progress.selectedGroup)
    }
    val allGroupItems = remember(progress.selectedGroup) {
        SscExamEngine.allItemsForGroup(progress.selectedGroup)
    }
    val mistakeIds = remember(progress.mistakeLastWrongOption, allGroupItems) {
        val valid = allGroupItems.map { it.mcq.id }.toSet()
        progress.mistakeLastWrongOption.keys.filter { valid.contains(it) }.toSet()
    }

    var selectedSubjectIds by remember(progress.selectedGroup) { mutableStateOf(emptySet<String>()) }
    var selectedDifficulty by remember { mutableStateOf<McqDifficulty?>(null) }
    var selectedBoard by remember { mutableStateOf(EducationBoard.ALL) }
    var highYieldOnly by remember { mutableStateOf(false) }
    var questionCount by remember { mutableIntStateOf(10) }
    var timerMinutes by remember { mutableIntStateOf(10) }
    var instantFeedback by remember { mutableStateOf(false) }
    var negativeMarking by remember { mutableStateOf(false) }

    val customMatchingCount = remember(
        allGroupItems,
        selectedSubjectIds,
        selectedDifficulty,
        selectedBoard,
        highYieldOnly
    ) {
        allGroupItems.count { item ->
            val subOk = selectedSubjectIds.isEmpty() || selectedSubjectIds.contains(item.subjectId)
            val diffOk = selectedDifficulty == null || item.mcq.difficulty == selectedDifficulty
            val boardOk = selectedBoard == EducationBoard.ALL || item.mcq.board == selectedBoard
            val hyOk = !highYieldOnly || item.mcq.isHighYield
            subOk && diffOk && boardOk && hyOk
        }
    }
    val effectiveStartCount = if (questionCount <= 0) customMatchingCount else minOf(questionCount, customMatchingCount)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.study_quick_presets_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val quick10Title = stringResource(R.string.study_preset_quick10_title)
                PresetExamTile(
                    icon = Icons.Rounded.Bolt,
                    title = quick10Title,
                    subtitle = stringResource(R.string.study_preset_quick10_sub),
                    accent = MaterialTheme.colorScheme.primary,
                    enabled = allGroupItems.isNotEmpty(),
                    onClick = {
                        onStartExam(
                            ExamConfig(
                                titleEn = "Quick 10 Drill",
                                titleBn = "দ্রুত ১০ প্রশ্ন",
                                questionCount = 10,
                                timerMinutes = 6,
                                instantFeedback = true
                            )
                        )
                    },
                    testTag = "study_preset_quick10",
                    modifier = Modifier.weight(1f)
                )
                PresetExamTile(
                    icon = Icons.Rounded.Timer,
                    title = stringResource(R.string.study_preset_mini_title),
                    subtitle = stringResource(R.string.study_preset_mini_sub),
                    accent = MaterialTheme.colorScheme.secondary,
                    enabled = allGroupItems.isNotEmpty(),
                    onClick = {
                        onStartExam(
                            ExamConfig(
                                titleEn = "Mini Board Model",
                                titleBn = "মিনি বোর্ড মডেল",
                                questionCount = 15,
                                timerMinutes = 10,
                                instantFeedback = false
                            )
                        )
                    },
                    testTag = "study_preset_mini",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PresetExamTile(
                    icon = Icons.Rounded.ErrorOutline,
                    title = stringResource(R.string.study_preset_mistakes_title),
                    subtitle = stringResource(R.string.study_preset_mistakes_sub, mistakeIds.size),
                    accent = MaterialTheme.colorScheme.error,
                    enabled = mistakeIds.isNotEmpty(),
                    onClick = {
                        onStartExam(
                            ExamConfig(
                                titleEn = "Mistake Recovery Test",
                                titleBn = "ভুল সংশোধন পরীক্ষা",
                                questionCount = 0,
                                timerMinutes = 0,
                                instantFeedback = true,
                                onlyMistakes = true
                            )
                        )
                    },
                    testTag = "study_preset_mistakes",
                    modifier = Modifier.weight(1f)
                )
                PresetExamTile(
                    icon = Icons.Rounded.Quiz,
                    title = stringResource(R.string.study_preset_full_title),
                    subtitle = stringResource(R.string.study_preset_full_sub, allGroupItems.size),
                    accent = MaterialTheme.colorScheme.tertiary,
                    enabled = allGroupItems.isNotEmpty(),
                    onClick = {
                        onStartExam(
                            ExamConfig(
                                titleEn = "Full Group Mock",
                                titleBn = "পূর্ণ গ্রুপ মক টেস্ট",
                                questionCount = 0,
                                timerMinutes = maxOf(10, (allGroupItems.size * 0.75).toInt()),
                                instantFeedback = false,
                                negativeMarking = negativeMarking
                            )
                        )
                    },
                    testTag = "study_preset_full",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            val highYieldCount = remember(allGroupItems) { allGroupItems.count { it.mcq.isHighYield } }
            PresetExamTile(
                icon = Icons.Rounded.Bolt,
                title = stringResource(R.string.study_preset_high_yield_title),
                subtitle = "${stringResource(R.string.study_preset_high_yield_sub)} ($highYieldCount)",
                accent = MaterialTheme.colorScheme.primary,
                enabled = highYieldCount > 0,
                onClick = {
                    onStartExam(
                        ExamConfig(
                            titleEn = "High-Yield Board Special",
                            titleBn = "গুরুত্বপূর্ণ বোর্ড স্পেশাল",
                            highYieldOnly = true,
                            questionCount = minOf(15, highYieldCount),
                            timerMinutes = 10,
                            instantFeedback = true
                        )
                    )
                },
                testTag = "study_preset_high_yield",
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Custom Exam Builder (Britto-Style!)
        item {
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_custom_builder_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.study_custom_builder_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Subject multi-select row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.study_custom_subjects),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedSubjectIds.isEmpty(),
                                onClick = { selectedSubjectIds = emptySet() },
                                label = { Text(stringResource(R.string.study_custom_all_subjects)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                            groupSubjects.filter { s -> s.chapters.any { it.mcqs.isNotEmpty() } }.forEach { subject ->
                                val isSel = selectedSubjectIds.contains(subject.id)
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedSubjectIds = if (isSel) {
                                            selectedSubjectIds - subject.id
                                        } else {
                                            selectedSubjectIds + subject.id
                                        }
                                    },
                                    label = { Text(subject.title(isBangla)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }

                    // Difficulty selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.study_custom_difficulty),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                null to stringResource(R.string.study_diff_all),
                                McqDifficulty.EASY to stringResource(R.string.study_diff_easy),
                                McqDifficulty.MEDIUM to stringResource(R.string.study_diff_medium),
                                McqDifficulty.HARD to stringResource(R.string.study_diff_hard)
                            ).forEach { (diff, label) ->
                                FilterChip(
                                    selected = selectedDifficulty == diff,
                                    onClick = { selectedDifficulty = diff },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                            }
                        }
                    }

                    // Education Board selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.study_custom_board_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EducationBoard.entries.forEach { board ->
                                FilterChip(
                                    selected = selectedBoard == board,
                                    onClick = { selectedBoard = board },
                                    label = { Text(board.label(isBangla)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }

                    // Question count selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.study_custom_count),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15, 20, 0).forEach { c ->
                                val label = if (c == 0) stringResource(R.string.study_diff_all) else c.toString()
                                FilterChip(
                                    selected = questionCount == c,
                                    onClick = { questionCount = c },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    // Timer selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.study_custom_timer),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0, 5, 10, 15, 20).forEach { m ->
                                val label = if (m == 0) {
                                    stringResource(R.string.study_timer_off)
                                } else {
                                    stringResource(R.string.study_timer_min, m)
                                }
                                FilterChip(
                                    selected = timerMinutes == m,
                                    onClick = { timerMinutes = m },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    // Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.study_custom_instant_feedback),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = instantFeedback,
                            onCheckedChange = { instantFeedback = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.study_custom_negative_marking),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = negativeMarking,
                            onCheckedChange = { negativeMarking = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.study_high_yield_only),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = highYieldOnly,
                            onCheckedChange = { highYieldOnly = it }
                        )
                    }

                    if (customMatchingCount == 0) {
                        Text(
                            text = stringResource(R.string.study_no_matching_mcqs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            onStartExam(
                                ExamConfig(
                                    titleEn = if (selectedBoard == EducationBoard.ALL) "Custom Model Test" else "${selectedBoard.shortEn} Board Test",
                                    titleBn = if (selectedBoard == EducationBoard.ALL) "কাস্টম মডেল টেস্ট" else "${selectedBoard.shortBn} বোর্ড টেস্ট",
                                    subjectIds = selectedSubjectIds,
                                    difficulty = selectedDifficulty,
                                    boardFilter = selectedBoard,
                                    highYieldOnly = highYieldOnly,
                                    questionCount = questionCount,
                                    timerMinutes = timerMinutes,
                                    instantFeedback = instantFeedback,
                                    negativeMarking = negativeMarking
                                )
                            )
                        },
                        enabled = effectiveStartCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("study_custom_start_exam_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.study_start_exam, effectiveStartCount))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PresetExamTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val contentAlpha = if (enabled) 1f else 0.45f
    BiometricCard(
        modifier = modifier
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = if (enabled) accent.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f * contentAlpha)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent.copy(alpha = contentAlpha),
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
