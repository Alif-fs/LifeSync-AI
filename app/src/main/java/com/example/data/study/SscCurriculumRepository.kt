package com.example.data.study

object SscCurriculumRepository {

    private var customMcqsByChapter: Map<String, List<StudyMcq>> = emptyMap()
    private var mergedCache: List<StudySubject>? = null

    private val baseSubjects: List<StudySubject> by lazy {
        val boardCycle = listOf(
            EducationBoard.DHAKA,
            EducationBoard.RAJSHAHI,
            EducationBoard.CHATTOGRAM,
            EducationBoard.CUMILLA,
            EducationBoard.JASHORE,
            EducationBoard.SYLHET,
            EducationBoard.BARISHAL,
            EducationBoard.DINAJPUR,
            EducationBoard.MYMENSINGH
        )
        val yearCycle = listOf(2025, 2024, 2023, 2022)
        (SscCurriculumCoreData.subjects + SscCurriculumGroupData.subjects).map { subject ->
            subject.copy(
                chapters = subject.chapters.map { chapter ->
                    val extraMcqs = SscExtraQuestionBank.extraMcqsByChapterId[chapter.id].orEmpty()
                    val boardMcqs = SscBoardQuestionBank.boardMcqsByChapterId[chapter.id].orEmpty()
                    val cqs = SscExtraQuestionBank.creativeQuestionsByChapterId[chapter.id].orEmpty()
                    val boardCqs = SscBoardQuestionBank.boardCqsByChapterId[chapter.id].orEmpty()
                    val mergedMcqs = (chapter.mcqs + extraMcqs + boardMcqs)
                        .distinctBy { it.id }
                        .mapIndexed { idx, q ->
                            if (q.board == EducationBoard.ALL && q.boardYear == null) {
                                val hash = (q.id.hashCode() and 0x7FFFFFFF) + idx
                                q.copy(
                                    board = boardCycle[hash % boardCycle.size],
                                    boardYear = yearCycle[hash % yearCycle.size]
                                )
                            } else {
                                q
                            }
                        }
                    val mergedCqs = (chapter.creativeQuestions + cqs + boardCqs)
                        .distinctBy { it.id }
                        .mapIndexed { idx, cq ->
                            if (cq.board == EducationBoard.ALL && cq.boardYear == null) {
                                val hash = (cq.id.hashCode() and 0x7FFFFFFF) + idx
                                cq.copy(
                                    board = boardCycle[hash % boardCycle.size],
                                    boardYear = yearCycle[hash % yearCycle.size]
                                )
                            } else {
                                cq
                            }
                        }
                    chapter.copy(
                        mcqs = mergedMcqs,
                        creativeQuestions = mergedCqs
                    )
                }
            )
        }
    }

    @Synchronized
    fun setCustomMcqs(records: List<CustomMcqRecord>) {
        customMcqsByChapter = records
            .groupBy { it.chapterId }
            .mapValues { (_, list) -> list.map { it.toStudyMcq() } }
        mergedCache = null
    }

    val allSubjects: List<StudySubject>
        @Synchronized
        get() {
            mergedCache?.let { return it }
            val result = if (customMcqsByChapter.isEmpty()) {
                baseSubjects
            } else {
                baseSubjects.map { subject ->
                    subject.copy(
                        chapters = subject.chapters.map { chapter ->
                            val adminExtra = customMcqsByChapter[chapter.id].orEmpty()
                            if (adminExtra.isEmpty()) chapter
                            else chapter.copy(mcqs = (adminExtra + chapter.mcqs).distinctBy { it.id })
                        }
                    )
                }
            }
            mergedCache = result
            return result
        }

    fun subjectsForGroup(group: StudyGroup): List<StudySubject> =
        allSubjects.filter { it.groups.contains(group) }

    fun findSubject(id: String): StudySubject? =
        allSubjects.firstOrNull { it.id == id }

    fun filterSubjects(
        group: StudyGroup,
        filter: StudyFilter,
        query: String,
        bookmarkedChapterIds: Set<String>,
        weakSubjectIds: Set<String> = emptySet()
    ): List<StudySubject> {
        val q = query.trim().lowercase()
        return subjectsForGroup(group)
            .filter { subject ->
                when (filter) {
                    StudyFilter.ALL -> true
                    StudyFilter.COMPULSORY -> subject.category == StudyCategory.COMPULSORY
                    StudyFilter.GROUP -> subject.category == StudyCategory.GROUP
                    StudyFilter.SAVED -> subject.chapters.any { bookmarkedChapterIds.contains(it.id) }
                    StudyFilter.WEAK -> weakSubjectIds.contains(subject.id)
                }
            }
            .filter { subject ->
                if (q.isEmpty()) return@filter true
                subject.titleEn.lowercase().contains(q) ||
                    subject.titleBn.lowercase().contains(q) ||
                    subject.code.contains(q) ||
                    subject.chapters.any { ch ->
                        ch.titleEn.lowercase().contains(q) ||
                            ch.titleBn.lowercase().contains(q) ||
                            ch.summaryEn.lowercase().contains(q) ||
                            ch.summaryBn.lowercase().contains(q) ||
                            ch.formulasEn.any { it.lowercase().contains(q) }
                    }
            }
    }

    fun computeProgress(
        group: StudyGroup,
        completedChapterIds: Set<String>,
        bookmarkedChapterIds: Set<String>,
        progressSnapshot: StudyProgressSnapshot? = null
    ): GroupProgressSummary {
        val subjects = subjectsForGroup(group)
        val allChapters = subjects.flatMap { it.chapters }
        val chapterIds = allChapters.map { it.id }.toSet()
        val groupMcqIds = allChapters.flatMap { it.mcqs }.map { it.id }.toSet()

        val activeMistakes = progressSnapshot?.mistakeLastWrongOption?.keys?.count { groupMcqIds.contains(it) } ?: 0
        var totalAttempts = 0
        var totalCorrect = 0
        progressSnapshot?.questionStats?.forEach { (id, st) ->
            if (groupMcqIds.contains(id)) {
                totalAttempts += st.attempts
                totalCorrect += st.correct
            }
        }
        val accuracy = if (totalAttempts == 0) null else ((totalCorrect.toDouble() / totalAttempts) * 100.0).toInt()
        val weakCount = if (progressSnapshot != null) {
            SscExamEngine.computeSubjectMastery(group, progressSnapshot).count { it.mastery == MasteryLevel.WEAK }
        } else 0

        return GroupProgressSummary(
            completedCount = completedChapterIds.count { chapterIds.contains(it) },
            totalCount = allChapters.size,
            savedCount = bookmarkedChapterIds.count { chapterIds.contains(it) },
            totalQuestionsAvailable = groupMcqIds.size,
            activeMistakeCount = activeMistakes,
            overallAccuracyPercent = accuracy,
            weakSubjectsCount = weakCount
        )
    }
}
