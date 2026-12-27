package com.example

import com.example.data.study.CustomMcqRecord
import com.example.data.study.CustomNewsRecord
import com.example.data.study.EducationBoard
import com.example.data.study.McqDifficulty
import com.example.data.study.NewsCategory
import com.example.data.study.SscAdminConfig
import com.example.data.study.SscCurriculumRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SscAdminTest {

    @After
    fun tearDown() {
        SscCurriculumRepository.setCustomMcqs(emptyList())
    }

    @Test
    fun adminAuthorizationRequiresVerifiedExactEmailAndNonGuest() {
        assertTrue(
            SscAdminConfig.isAuthorizedAdmin(
                isGuest = false,
                email = "al.29755555@gmail.com",
                isEmailVerified = true
            )
        )
        assertTrue(
            SscAdminConfig.isAuthorizedAdmin(
                isGuest = false,
                email = "  AL.29755555@GMAIL.COM  ",
                isEmailVerified = true
            )
        )

        // Fail-closed rejections
        assertFalse(
            SscAdminConfig.isAuthorizedAdmin(
                isGuest = true,
                email = "al.29755555@gmail.com",
                isEmailVerified = true
            )
        )
        assertFalse(
            SscAdminConfig.isAuthorizedAdmin(
                isGuest = false,
                email = "al.29755555@gmail.com",
                isEmailVerified = false
            )
        )
        assertFalse(
            SscAdminConfig.isAuthorizedAdmin(
                isGuest = false,
                email = "student@gmail.com",
                isEmailVerified = true
            )
        )
        assertFalse(
            SscAdminConfig.isAuthorizedAdmin(
                isGuest = false,
                email = "",
                isEmailVerified = true
            )
        )
        assertFalse(
            SscAdminConfig.isAuthorizedAdmin(
                isGuest = false,
                email = null,
                isEmailVerified = true
            )
        )
    }

    @Test
    fun customMcqOverlaysLiveIntoTargetChapterAndClearsCleanly() {
        val targetSubject = SscCurriculumRepository.allSubjects.first()
        val targetChapter = targetSubject.chapters.first()
        val baselineCount = targetChapter.mcqs.size

        val customRecord = CustomMcqRecord(
            id = "admin_test_mcq_1",
            subjectId = targetSubject.id,
            chapterId = targetChapter.id,
            questionEn = "Which unit measures electric resistance?",
            questionBn = "",
            optionsEn = listOf("Volt", "Ohm", "Ampere", "Watt"),
            optionsBn = emptyList(),
            correctIndex = 1,
            explanationEn = "Resistance is measured in Ohm (Ω).",
            explanationBn = "",
            difficulty = McqDifficulty.EASY,
            board = EducationBoard.DHAKA,
            boardYear = 2026,
            isHighYield = true,
            detailedNoteEn = "Frequently repeated in board MCQ set.",
            detailedNoteBn = ""
        )

        SscCurriculumRepository.setCustomMcqs(listOf(customRecord))
        val updatedChapter = SscCurriculumRepository.allSubjects
            .first { it.id == targetSubject.id }
            .chapters
            .first { it.id == targetChapter.id }

        assertEquals(baselineCount + 1, updatedChapter.mcqs.size)
        assertEquals("admin_test_mcq_1", updatedChapter.mcqs.first().id)

        SscCurriculumRepository.setCustomMcqs(emptyList())
        val restoredChapter = SscCurriculumRepository.allSubjects
            .first { it.id == targetSubject.id }
            .chapters
            .first { it.id == targetChapter.id }

        assertEquals(baselineCount, restoredChapter.mcqs.size)
    }

    @Test
    fun customRecordMappersApplySafeFallbacksAndBounds() {
        val mcq = CustomMcqRecord(
            id = "map_mcq",
            subjectId = "phys",
            chapterId = "ch1",
            questionEn = "Sample Q",
            questionBn = "",
            optionsEn = listOf("A", "B", "C", "D"),
            optionsBn = listOf("ক"),
            correctIndex = 99,
            explanationEn = "Because physics.",
            explanationBn = "",
            board = EducationBoard.RAJSHAHI,
            boardYear = 2025
        ).toStudyMcq()

        assertEquals("Sample Q", mcq.questionBn)
        assertEquals(listOf("A", "B", "C", "D"), mcq.optionsBn)
        assertEquals(3, mcq.correctIndex)
        assertEquals("Because physics.", mcq.explanationBn)
        assertTrue(mcq.boardBadge(false).contains("Rajshahi"))

        val news = CustomNewsRecord(
            id = "map_news",
            category = NewsCategory.MARKS_FORMAT,
            badgeEn = "Official",
            badgeBn = "",
            titleEn = "SSC 2027 Notice",
            titleBn = "",
            summaryEn = "Updated marks distribution released.",
            summaryBn = "",
            actionTipEn = "Focus on high-yield chapters.",
            actionTipBn = ""
        ).toNewsItem()

        assertEquals("Official", news.badgeBn)
        assertEquals("SSC 2027 Notice", news.titleBn)
        assertEquals("Updated marks distribution released.", news.summaryBn)
        assertEquals("Focus on high-yield chapters.", news.actionTipBn)
    }
}
