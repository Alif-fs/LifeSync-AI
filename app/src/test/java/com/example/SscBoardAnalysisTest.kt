package com.example

import com.example.data.study.EducationBoard
import com.example.data.study.ExamConfig
import com.example.data.study.SscBoardAnalysisData
import com.example.data.study.SscCurriculumRepository
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SscBoardAnalysisTest {

    @Test
    fun allQuestionsHaveValidBoardBadgesAndAnswers() {
        var totalMcqs = 0
        var totalCqs = 0
        var highYieldMcqs = 0
        SscCurriculumRepository.allSubjects.forEach { subject ->
            subject.chapters.forEach { chapter ->
                chapter.mcqs.forEach { mcq ->
                    totalMcqs++
                    if (mcq.isHighYield) highYieldMcqs++
                    assertEquals("Option size EN mismatch for ${mcq.id}", 4, mcq.optionsEn.size)
                    assertEquals("Option size BN mismatch for ${mcq.id}", 4, mcq.optionsBn.size)
                    assertTrue("Invalid correctIndex for ${mcq.id}", mcq.correctIndex in 0..3)
                    assertTrue("Blank board badge EN for ${mcq.id}", mcq.boardBadge(false).isNotBlank())
                    assertTrue("Blank board badge BN for ${mcq.id}", mcq.boardBadge(true).isNotBlank())
                }
                chapter.creativeQuestions.forEach { cq ->
                    totalCqs++
                    assertTrue("Blank CQ board badge EN for ${cq.id}", cq.boardBadge(false).isNotBlank())
                    assertTrue("Blank CQ board badge BN for ${cq.id}", cq.boardBadge(true).isNotBlank())
                }
            }
        }
        assertTrue("Expected expanded MCQ bank (>= 75), got $totalMcqs", totalMcqs >= 75)
        assertTrue("Expected expanded CQ bank (>= 8), got $totalCqs", totalCqs >= 8)
        assertTrue("Expected high-yield tagged MCQs (>= 20), got $highYieldMcqs", highYieldMcqs >= 20)
    }

    @Test
    fun examEngineFiltersByBoardAndHighYield() {
        val dhakaSession = SscExamEngine.buildSession(
            group = StudyGroup.SCIENCE,
            config = ExamConfig(
                titleEn = "Dhaka Test",
                titleBn = "ঢাকা টেস্ট",
                boardFilter = EducationBoard.DHAKA,
                questionCount = 0
            ),
            shuffle = false
        )
        assertTrue("Expected Dhaka questions", dhakaSession.items.isNotEmpty())
        assertTrue(dhakaSession.items.all { it.mcq.board == EducationBoard.DHAKA })

        val highYieldSession = SscExamEngine.buildSession(
            group = StudyGroup.SCIENCE,
            config = ExamConfig(
                titleEn = "HY Test",
                titleBn = "গুরুত্বপূর্ণ টেস্ট",
                highYieldOnly = true,
                questionCount = 0
            ),
            shuffle = false
        )
        assertTrue("Expected high-yield questions", highYieldSession.items.isNotEmpty())
        assertTrue(highYieldSession.items.all { it.mcq.isHighYield })
    }

    @Test
    fun boardAnalysisAndDirectoryContainAllNineBoardsAndValidLinks() {
        val validSubjectIds = SscCurriculumRepository.allSubjects.map { it.id }.toSet()
        assertEquals(9, SscBoardAnalysisData.boardDirectory.size)
        assertTrue(SscBoardAnalysisData.newsItems.size >= 5)
        assertTrue(SscBoardAnalysisData.marksPatterns.size >= 4)
        assertTrue(SscBoardAnalysisData.topicTrends.size >= 8)
        SscBoardAnalysisData.topicTrends.forEach { trend ->
            assertTrue(
                "Trend ${trend.id} references unknown subject ${trend.subjectId}",
                validSubjectIds.contains(trend.subjectId)
            )
        }
    }
}
