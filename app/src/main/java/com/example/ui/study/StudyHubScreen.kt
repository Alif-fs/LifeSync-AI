package com.example.ui.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.study.CustomNewsRecord
import com.example.data.study.ExamConfig
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyGroup
import com.example.data.study.StudyHubTab
import com.example.data.study.StudyProgressSnapshot
import com.example.data.study.StudySubject

/**
 * Britto-inspired 5-tab SSC 2027 Pro Study Hub:
 * Learn (NCTB Syllabus & Notes/CQs), Test (Quick + Custom Timed Model Tests),
 * Mistakes (Auto-saved Mistake Bank), Routine (Pomodoro Focus Timer + Daily Planner),
 * and Stats (Honest Personal Subject Mastery & Exam History).
 */
@Composable
fun StudyHubScreen(
    progress: StudyProgressSnapshot,
    isBangla: Boolean,
    onSelectGroup: (StudyGroup) -> Unit,
    onAddStudyMinutes: (Int) -> Unit,
    onOpenSubject: (StudySubject) -> Unit,
    onStartExam: (ExamConfig) -> Unit,
    onDismissMistake: (String) -> Unit,
    onClearMistakes: () -> Unit,
    onEnsureDefaultRoutine: () -> Unit,
    onResetDefaultRoutine: () -> Unit,
    onToggleRoutineTask: (String) -> Unit,
    onAddRoutineTask: (String) -> Unit,
    onDeleteRoutineTask: (String) -> Unit,
    initialTab: StudyHubTab = StudyHubTab.LEARN,
    openToken: Int = 0,
    customNews: List<CustomNewsRecord> = emptyList(),
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(initialTab) }

    LaunchedEffect(initialTab, openToken) {
        activeTab = initialTab
    }

    val mistakeCount = remember(progress.selectedGroup, progress.mistakeLastWrongOption) {
        SscExamEngine.findMistakeItems(progress.selectedGroup, progress.mistakeLastWrongOption.keys).size
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.study_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
                            if (mistakeCount > 0) "$base ($mistakeCount)" else base
                        }
                        StudyHubTab.ROUTINE -> stringResource(R.string.study_tab_routine)
                        StudyHubTab.PROGRESS -> stringResource(R.string.study_tab_progress)
                    }
                    val selected = activeTab == tab
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { activeTab = tab }
                            .testTag("study_tab_${tab.name.lowercase()}"),
                        shape = RoundedCornerShape(999.dp),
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
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220)) + slideInVertically(animationSpec = tween(220)) { it / 18 })
                    .togetherWith(fadeOut(animationSpec = tween(160)))
            },
            label = "study_hub_tab_transition",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                StudyHubTab.LEARN -> StudyLearnTab(
                    progress = progress,
                    isBangla = isBangla,
                    onSelectGroup = onSelectGroup,
                    onAddStudyMinutes = onAddStudyMinutes,
                    onOpenSubject = onOpenSubject
                )

                StudyHubTab.TEST -> StudyTestTab(
                    progress = progress,
                    isBangla = isBangla,
                    onStartExam = onStartExam
                )

                StudyHubTab.BOARDS -> StudyBoardsAndNewsTab(
                    progress = progress,
                    isBangla = isBangla,
                    customNews = customNews,
                    onDrillTopic = onStartExam
                )

                StudyHubTab.MISTAKES -> StudyMistakesTab(
                    progress = progress,
                    isBangla = isBangla,
                    onDrillMistakes = onStartExam,
                    onDismissMistake = onDismissMistake,
                    onClearAll = onClearMistakes
                )

                StudyHubTab.ROUTINE -> StudyRoutineAndFocusTab(
                    progress = progress,
                    isBangla = isBangla,
                    onAddStudyMinutes = onAddStudyMinutes,
                    onEnsureDefaultRoutine = onEnsureDefaultRoutine,
                    onResetDefaultRoutine = onResetDefaultRoutine,
                    onToggleTask = onToggleRoutineTask,
                    onAddTask = onAddRoutineTask,
                    onDeleteTask = onDeleteRoutineTask
                )

                StudyHubTab.PROGRESS -> StudyProgressTab(
                    progress = progress,
                    isBangla = isBangla,
                    onDrillSubject = onStartExam
                )
            }
        }
    }
}
