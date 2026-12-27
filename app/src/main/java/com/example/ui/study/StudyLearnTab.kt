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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.study.MasteryLevel
import com.example.data.study.SscCurriculumRepository
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyCategory
import com.example.data.study.StudyFilter
import com.example.data.study.StudyGroup
import com.example.data.study.StudyProgressSnapshot
import com.example.data.study.StudySubject
import com.example.data.study.SubjectMasteryStat
import com.example.ui.components.BiometricCard
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun StudyLearnTab(
    progress: StudyProgressSnapshot,
    isBangla: Boolean,
    onSelectGroup: (StudyGroup) -> Unit,
    onAddStudyMinutes: (Int) -> Unit,
    onOpenSubject: (StudySubject) -> Unit
) {
    var activeFilter by rememberSaveable { mutableStateOf(StudyFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val summary = remember(progress) {
        SscCurriculumRepository.computeProgress(
            group = progress.selectedGroup,
            completedChapterIds = progress.completedChapterIds,
            bookmarkedChapterIds = progress.bookmarkedChapterIds,
            progressSnapshot = progress
        )
    }

    val masteryList = remember(progress) {
        SscExamEngine.computeSubjectMastery(progress.selectedGroup, progress)
    }
    val masteryBySubject = remember(masteryList) {
        masteryList.associateBy { it.subject.id }
    }
    val weakIds = remember(masteryList) {
        masteryList.filter { it.mastery == MasteryLevel.WEAK }.map { it.subject.id }.toSet()
    }

    val filteredSubjects = remember(
        progress.selectedGroup,
        activeFilter,
        searchQuery,
        progress.bookmarkedChapterIds,
        weakIds
    ) {
        SscCurriculumRepository.filterSubjects(
            group = progress.selectedGroup,
            filter = activeFilter,
            query = searchQuery,
            bookmarkedChapterIds = progress.bookmarkedChapterIds,
            weakSubjectIds = weakIds
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Readiness Hero Card
        item {
            BiometricCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_progress_hero_card"),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.study_progress_label),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(
                                        R.string.study_chapters_done,
                                        summary.completedCount,
                                        summary.totalCount
                                    ) + " · " + stringResource(R.string.study_questions_pool, summary.totalQuestionsAvailable),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = "${summary.percent}%",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LinearProgressIndicator(
                        progress = { summary.percent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        strokeCap = StrokeCap.Round
                    )

                    // Compact status pills row: Streak, Accuracy, Weak Count
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (progress.studyStreakDays > 0) {
                            MiniStatusPill(
                                label = stringResource(R.string.study_streak_badge, progress.studyStreakDays),
                                icon = Icons.Rounded.LocalFireDepartment
                            )
                        }
                        summary.overallAccuracyPercent?.let { acc ->
                            MiniStatusPill(
                                label = "${stringResource(R.string.study_accuracy_label)} $acc%",
                                icon = null
                            )
                        }
                        if (summary.weakSubjectsCount > 0) {
                            MiniStatusPill(
                                label = stringResource(R.string.study_weak_badge, summary.weakSubjectsCount),
                                icon = null,
                                isWarning = true
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.study_today_minutes,
                                    progress.studyMinutesToday,
                                    progress.dailyGoalMinutes
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onAddStudyMinutes(30) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("study_add_30m_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = stringResource(R.string.study_add_30m),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { onAddStudyMinutes(60) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("study_add_60m_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = stringResource(R.string.study_add_60m),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // NCTB Group Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudyGroup.entries.forEach { grp ->
                    val selected = progress.selectedGroup == grp
                    val label = when (grp) {
                        StudyGroup.SCIENCE -> stringResource(R.string.study_group_science)
                        StudyGroup.BUSINESS -> stringResource(R.string.study_group_business)
                        StudyGroup.HUMANITIES -> stringResource(R.string.study_group_humanities)
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { onSelectGroup(grp) }
                            .testTag("study_group_${grp.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            }
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.study_search_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.study_cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_search_input")
            )
        }

        // Filter Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudyFilter.entries.forEach { f ->
                    val label = when (f) {
                        StudyFilter.ALL -> stringResource(R.string.study_filter_all)
                        StudyFilter.COMPULSORY -> stringResource(R.string.study_filter_compulsory)
                        StudyFilter.GROUP -> stringResource(R.string.study_filter_group)
                        StudyFilter.SAVED -> "${stringResource(R.string.study_filter_saved)} (${summary.savedCount})"
                        StudyFilter.WEAK -> "${stringResource(R.string.study_filter_weak)} (${summary.weakSubjectsCount})"
                    }
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(label) },
                        leadingIcon = if (f == StudyFilter.SAVED) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("study_filter_${f.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredSubjects.isEmpty()) {
            item {
                BiometricCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.study_empty_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.study_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredSubjects, key = { it.id }) { subject ->
                SubjectListCard(
                    subject = subject,
                    masteryStat = masteryBySubject[subject.id],
                    isBangla = isBangla,
                    doneCount = subject.chapters.count { progress.completedChapterIds.contains(it.id) },
                    totalCount = subject.chapters.size,
                    onClick = { onOpenSubject(subject) }
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.study_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MiniStatusPill(
    label: String,
    icon: ImageVector?,
    isWarning: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isWarning) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SubjectListCard(
    subject: StudySubject,
    masteryStat: SubjectMasteryStat?,
    isBangla: Boolean,
    doneCount: Int,
    totalCount: Int,
    onClick: () -> Unit
) {
    val accent = if (subject.category == StudyCategory.COMPULSORY) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val frac = if (totalCount == 0) 0f else (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    BiometricCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("study_subject_${subject.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForSubject(subject.id),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = subject.title(isBangla),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = subject.code,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = subject.subtitle(isBangla),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (masteryStat != null && masteryStat.mastery != MasteryLevel.NEW) {
                            val badgeColor = when (masteryStat.mastery) {
                                MasteryLevel.STRONG -> MaterialTheme.colorScheme.primary
                                MasteryLevel.WEAK -> MaterialTheme.colorScheme.error
                                MasteryLevel.LEARNING -> MaterialTheme.colorScheme.secondary
                                MasteryLevel.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val badgeText = when (masteryStat.mastery) {
                                MasteryLevel.STRONG -> stringResource(R.string.study_mastery_strong)
                                MasteryLevel.WEAK -> stringResource(R.string.study_mastery_weak)
                                MasteryLevel.LEARNING -> stringResource(R.string.study_mastery_learning)
                                MasteryLevel.NEW -> stringResource(R.string.study_mastery_new)
                            }
                            Text(
                                text = "· $badgeText",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeColor,
                                maxLines = 1
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "$doneCount/$totalCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun iconForSubject(subjectId: String): ImageVector = when (subjectId) {
    "math", "hmath", "acc", "fin", "econ" -> Icons.Rounded.Calculate
    "phy", "chem", "bio", "gsci" -> Icons.Rounded.Science
    "ict" -> Icons.Rounded.Computer
    "bgs", "geo", "hist", "civ" -> Icons.Rounded.Public
    "bus" -> Icons.Rounded.Storefront
    else -> Icons.AutoMirrored.Rounded.MenuBook
}
