package com.example

import com.example.core.preferences.StudyPreferences
import com.example.data.study.ExamConfig
import com.example.data.study.MasteryLevel
import com.example.data.study.McqDifficulty
import com.example.data.study.SscCurriculumRepository
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SscExamProTest {

    @Test
    fun expandedQuestionBankHasUniqueIdsAcrossAllSubjectsAndCqs() {
        val allMcqs = SscCurriculumRepository.allSubjects.flatMap { it.chapters }.flatMap { it.mcqs }
        assertTrue("Expected rich MCQ bank >= 40, got ${allMcqs.size}", allMcqs.size >= 40)
        assertEquals(allMcqs.size, allMcqs.map { it.id }.toSet().size)

        val allCqs = SscCurriculumRepository.allSubjects.flatMap { it.chapters }.flatMap { it.creativeQuestions }
        assertTrue("Expected sample CQs >= 4", allCqs.size >= 4)
        assertEquals(allCqs.size, allCqs.map { it.id }.toSet().size)
    }

    @Test
    fun examScorerSupportsNegativeMarkingAndBreakdown() {
        val session = SscExamEngine.buildSession(
            group = StudyGroup.SCIENCE,
            config = ExamConfig(
                titleEn = "Physics Test",
                titleBn = "পদার্থবিজ্ঞান পরীক্ষা",
                subjectIds = setOf("phy"),
                questionCount = 3,
                timerMinutes = 5,
                negativeMarking = true
            ),
            shuffle = false
        )
        assertEquals(3, session.items.size)
        val answers = mapOf(
            session.items[0].mcq.id to session.items[0].mcq.correctIndex,
            session.items[1].mcq.id to ((session.items[1].mcq.correctIndex + 1) % 4)
            // 3rd skipped
        )
        val result = SscExamEngine.scoreSession(session, answers, durationSeconds = 95)
        assertEquals(1, result.correctCount)
        assertEquals(1, result.wrongCount)
        assertEquals(1, result.skippedCount)
        assertEquals(0.75, result.rawScore, 0.001)
        assertEquals(50, result.accuracyPercent)
    }

    @Test
    fun difficultyFilterBuildsMatchingCustomExam() {
        val hardSession = SscExamEngine.buildSession(
            group = StudyGroup.SCIENCE,
            config = ExamConfig(
                titleEn = "Hard Only",
                titleBn = "কঠিন",
                difficulty = McqDifficulty.HARD,
                questionCount = 0
            ),
            shuffle = false
        )
        assertTrue(hardSession.items.isNotEmpty())
        assertTrue(hardSession.items.all { it.mcq.difficulty == McqDifficulty.HARD })
    }

    @Test
    fun mistakeBankExamHistoryRoutineAndMasteryPersistAndUpdate() {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = StudyPreferences(ctx)
        val phyItems = SscExamEngine.allItemsForGroup(StudyGroup.SCIENCE).filter { it.subjectId == "phy" }
        val q0 = phyItems[0].mcq

        // Wrong answer lands in Mistake Bank and marks subject WEAK
        prefs.recordQuestionAttempt(q0.id, selectedOption = (q0.correctIndex + 1) % 4, isCorrect = false)
        var snap = prefs.state.value
        assertTrue(snap.mistakeLastWrongOption.containsKey(q0.id))
        var phyMastery = SscExamEngine.computeSubjectMastery(StudyGroup.SCIENCE, snap).first { it.subject.id == "phy" }
        assertEquals(MasteryLevel.WEAK, phyMastery.mastery)

        // Solving it right removes it from Mistake Bank
        prefs.recordQuestionAttempt(q0.id, selectedOption = q0.correctIndex, isCorrect = true)
        snap = prefs.state.value
        assertFalse(snap.mistakeLastWrongOption.containsKey(q0.id))

        // Record full exam result -> persists to history
        val session = SscExamEngine.buildSession(
            group = StudyGroup.SCIENCE,
            config = ExamConfig("Mini Mock", "মিনি মক", subjectIds = setOf("phy"), questionCount = 2),
            shuffle = false
        )
        val res = SscExamEngine.scoreSession(
            session,
            mapOf(
                session.items[0].mcq.id to session.items[0].mcq.correctIndex,
                session.items[1].mcq.id to session.items[1].mcq.correctIndex
            ),
            durationSeconds = 40
        )
        prefs.recordExamResult(res)

        // Routine persistence
        prefs.ensureDefaultRoutine(isBangla = false)
        val firstTaskId = prefs.state.value.routineTasks.first().id
        prefs.toggleRoutineTask(firstTaskId)
        prefs.addRoutineTask("Revise Trigonometry", 25)

        val reloaded = StudyPreferences(ctx).state.value
        assertEquals(1, reloaded.examHistory.size)
        assertTrue(reloaded.routineTasks.first { it.id == firstTaskId }.completed)
        assertTrue(reloaded.routineTasks.any { it.title == "Revise Trigonometry" })
        assertTrue(reloaded.studyStreakDays >= 1)
    }
}
