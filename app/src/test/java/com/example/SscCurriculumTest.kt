package com.example

import com.example.core.preferences.StudyPreferences
import com.example.data.study.SscCurriculumRepository
import com.example.data.study.StudyFilter
import com.example.data.study.StudyGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SscCurriculumTest {

    @Test
    fun allSubjectAndChapterAndMcqIdsAreUnique() {
        val subjects = SscCurriculumRepository.allSubjects
        assertEquals(subjects.size, subjects.map { it.id }.toSet().size)

        val chapters = subjects.flatMap { it.chapters }
        assertEquals(chapters.size, chapters.map { it.id }.toSet().size)

        val mcqs = chapters.flatMap { it.mcqs }
        assertEquals(mcqs.size, mcqs.map { it.id }.toSet().size)
    }

    @Test
    fun eachSscGroupContainsCompulsoryPlusGroupSubjects() {
        val scienceIds = SscCurriculumRepository.subjectsForGroup(StudyGroup.SCIENCE).map { it.id }.toSet()
        assertTrue(scienceIds.containsAll(setOf("bn1", "bn2", "en1", "en2", "math", "ict", "bgs", "rel")))
        assertTrue(scienceIds.containsAll(setOf("phy", "chem", "bio", "hmath")))

        val businessIds = SscCurriculumRepository.subjectsForGroup(StudyGroup.BUSINESS).map { it.id }.toSet()
        assertTrue(businessIds.containsAll(setOf("bn1", "math", "ict", "acc", "fin", "bus", "gsci")))

        val humanitiesIds = SscCurriculumRepository.subjectsForGroup(StudyGroup.HUMANITIES).map { it.id }.toSet()
        assertTrue(humanitiesIds.containsAll(setOf("bn1", "math", "ict", "hist", "geo", "econ", "civ", "gsci")))
    }

    @Test
    fun searchAndSavedFilterWorkAcrossEnglishAndBengali() {
        val phyByBn = SscCurriculumRepository.filterSubjects(
            group = StudyGroup.SCIENCE,
            filter = StudyFilter.ALL,
            query = "পদার্থ",
            bookmarkedChapterIds = emptySet()
        )
        assertTrue(phyByBn.any { it.id == "phy" })

        val saved = SscCurriculumRepository.filterSubjects(
            group = StudyGroup.SCIENCE,
            filter = StudyFilter.SAVED,
            query = "",
            bookmarkedChapterIds = setOf("math_c3")
        )
        assertEquals(listOf("math"), saved.map { it.id })
    }

    @Test
    fun studyPreferencesPersistGroupProgressBookmarksScoresAndMinutes() {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = StudyPreferences(ctx)

        prefs.selectGroup(StudyGroup.BUSINESS)
        prefs.toggleChapterCompleted("acc_c1")
        prefs.toggleChapterBookmarked("acc_c1")
        prefs.recordMcqScore("acc_c1", 1)
        prefs.addStudyMinutes(30)
        prefs.addStudyMinutes(45)

        val reloaded = StudyPreferences(ctx).state.value
        assertEquals(StudyGroup.BUSINESS, reloaded.selectedGroup)
        assertTrue(reloaded.completedChapterIds.contains("acc_c1"))
        assertTrue(reloaded.bookmarkedChapterIds.contains("acc_c1"))
        assertEquals(1, reloaded.mcqBestScores["acc_c1"])
        assertEquals(75, reloaded.studyMinutesToday)

        val progress = SscCurriculumRepository.computeProgress(
            group = StudyGroup.BUSINESS,
            completedChapterIds = reloaded.completedChapterIds,
            bookmarkedChapterIds = reloaded.bookmarkedChapterIds
        )
        assertEquals(1, progress.completedCount)
        assertEquals(1, progress.savedCount)
        assertNotNull(SscCurriculumRepository.findSubject("acc"))
    }
}
