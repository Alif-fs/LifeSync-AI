package com.example.data.study

enum class StudyGroup {
    SCIENCE,
    BUSINESS,
    HUMANITIES;

    companion object {
        fun fromRaw(raw: String?): StudyGroup =
            entries.firstOrNull { it.name == raw } ?: SCIENCE
    }
}

enum class StudyCategory {
    COMPULSORY,
    GROUP
}

enum class StudyFilter {
    ALL,
    COMPULSORY,
    GROUP,
    SAVED,
    WEAK
}

enum class McqDifficulty(val rank: Int) {
    EASY(1),
    MEDIUM(2),
    HARD(3)
}

enum class StudyHubTab {
    LEARN,
    TEST,
    BOARDS,
    MISTAKES,
    ROUTINE,
    PROGRESS
}

enum class EducationBoard(
    val shortEn: String,
    val shortBn: String,
    val smsCode: String
) {
    ALL("All Boards", "সকল বোর্ড", "ALL"),
    DHAKA("Dhaka", "ঢাকা", "DHA"),
    RAJSHAHI("Rajshahi", "রাজশাহী", "RAJ"),
    CHATTOGRAM("Chattogram", "চট্টগ্রাম", "CTG"),
    CUMILLA("Cumilla", "কুমিল্লা", "COM"),
    JASHORE("Jashore", "যশোর", "JES"),
    SYLHET("Sylhet", "সিলেট", "SYL"),
    BARISHAL("Barishal", "বরিশাল", "BAR"),
    DINAJPUR("Dinajpur", "দিনাজপুর", "DIN"),
    MYMENSINGH("Mymensingh", "ময়মনসিংহ", "MYM");

    fun label(isBangla: Boolean): String = if (isBangla) shortBn else shortEn
}

enum class MasteryLevel {
    NEW,
    WEAK,
    LEARNING,
    STRONG
}

data class StudyMcq(
    val id: String,
    val questionEn: String,
    val questionBn: String,
    val optionsEn: List<String>,
    val optionsBn: List<String>,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationBn: String,
    val difficulty: McqDifficulty = McqDifficulty.MEDIUM,
    val board: EducationBoard = EducationBoard.ALL,
    val boardYear: Int? = null,
    val isHighYield: Boolean = false,
    val detailedNoteEn: String = "",
    val detailedNoteBn: String = ""
) {
    fun question(isBangla: Boolean): String = if (isBangla) questionBn else questionEn
    fun options(isBangla: Boolean): List<String> = if (isBangla) optionsBn else optionsEn
    fun explanation(isBangla: Boolean): String = if (isBangla) explanationBn else explanationEn
    fun detailedNote(isBangla: Boolean): String = if (isBangla) detailedNoteBn else detailedNoteEn
    fun boardBadge(isBangla: Boolean): String {
        val base = board.label(isBangla)
        val yr = boardYear?.let { "'${it.toString().takeLast(2)}" }
        return if (yr != null && board != EducationBoard.ALL) "$base $yr" else base
    }
}

data class CreativeQuestion(
    val id: String,
    val stemEn: String,
    val stemBn: String,
    val qAEn: String,
    val qABn: String,
    val qBEn: String,
    val qBBn: String,
    val qCEn: String,
    val qCBn: String,
    val qDEn: String,
    val qDBn: String,
    val hintEn: String,
    val hintBn: String,
    val board: EducationBoard = EducationBoard.ALL,
    val boardYear: Int? = null,
    val isHighYield: Boolean = true
) {
    fun boardBadge(isBangla: Boolean): String {
        val base = board.label(isBangla)
        val yr = boardYear?.let { "'${it.toString().takeLast(2)}" }
        return if (yr != null && board != EducationBoard.ALL) "$base $yr" else base
    }
}

data class StudyChapter(
    val id: String,
    val number: Int,
    val titleEn: String,
    val titleBn: String,
    val summaryEn: String,
    val summaryBn: String,
    val keyNotesEn: List<String>,
    val keyNotesBn: List<String>,
    val formulasEn: List<String> = emptyList(),
    val formulasBn: List<String> = emptyList(),
    val creativeQuestions: List<CreativeQuestion> = emptyList(),
    val mcqs: List<StudyMcq> = emptyList()
) {
    fun title(isBangla: Boolean): String = if (isBangla) titleBn else titleEn
    fun summary(isBangla: Boolean): String = if (isBangla) summaryBn else summaryEn
    fun keyNotes(isBangla: Boolean): List<String> = if (isBangla) keyNotesBn else keyNotesEn
    fun formulas(isBangla: Boolean): List<String> = if (isBangla) formulasBn else formulasEn
}

data class StudySubject(
    val id: String,
    val code: String,
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String,
    val category: StudyCategory,
    val groups: Set<StudyGroup>,
    val chapters: List<StudyChapter>
) {
    fun title(isBangla: Boolean): String = if (isBangla) titleBn else titleEn
    fun subtitle(isBangla: Boolean): String = if (isBangla) subtitleBn else subtitleEn
}

data class ExamQuestionItem(
    val mcq: StudyMcq,
    val subjectId: String,
    val subjectTitleEn: String,
    val subjectTitleBn: String,
    val chapterId: String,
    val chapterTitleEn: String,
    val chapterTitleBn: String
)

data class ExamConfig(
    val titleEn: String,
    val titleBn: String,
    val subjectIds: Set<String> = emptySet(), // empty = all group subjects
    val difficulty: McqDifficulty? = null, // null = all difficulties
    val boardFilter: EducationBoard? = null, // null or ALL = all boards
    val highYieldOnly: Boolean = false,
    val questionCount: Int = 10,
    val timerMinutes: Int = 10, // 0 = untimed
    val instantFeedback: Boolean = false,
    val negativeMarking: Boolean = false,
    val onlyMistakes: Boolean = false
)

data class ActiveExamSession(
    val id: String,
    val config: ExamConfig,
    val items: List<ExamQuestionItem>,
    val startedAtMillis: Long
)

data class SubjectExamBreakdown(
    val subjectId: String,
    val titleEn: String,
    val titleBn: String,
    val correct: Int,
    val wrong: Int,
    val skipped: Int
) {
    val total: Int get() = correct + wrong + skipped
    val accuracyPercent: Int
        get() = if (correct + wrong == 0) 0 else ((correct.toDouble() / (correct + wrong)) * 100.0).toInt()
}

data class ExamResultSummary(
    val sessionId: String,
    val titleEn: String,
    val titleBn: String,
    val timestampMillis: Long,
    val durationSeconds: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val rawScore: Double,
    val maxScore: Double,
    val negativeMarking: Boolean,
    val answers: Map<String, Int>,
    val items: List<ExamQuestionItem>,
    val subjectBreakdowns: List<SubjectExamBreakdown>
) {
    val attempted: Int get() = correctCount + wrongCount
    val accuracyPercent: Int
        get() = if (attempted == 0) 0 else ((correctCount.toDouble() / attempted) * 100.0).toInt()
}

data class ExamHistoryEntry(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val timestampMillis: Long,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val score: Double,
    val maxScore: Int,
    val durationSeconds: Int
) {
    val accuracyPercent: Int
        get() = if (correctCount + wrongCount == 0) 0 else ((correctCount.toDouble() / (correctCount + wrongCount)) * 100.0).toInt()
}

data class QuestionStat(
    val correct: Int = 0,
    val wrong: Int = 0
) {
    val attempts: Int get() = correct + wrong
    val accuracyPercent: Int
        get() = if (attempts == 0) 0 else ((correct.toDouble() / attempts) * 100.0).toInt()
}

data class SubjectMasteryStat(
    val subject: StudySubject,
    val completedChapters: Int,
    val totalChapters: Int,
    val totalMcqs: Int,
    val attempts: Int,
    val correct: Int,
    val wrong: Int,
    val activeMistakes: Int,
    val mastery: MasteryLevel
) {
    val accuracyPercent: Int?
        get() = if (attempts == 0) null else ((correct.toDouble() / attempts) * 100.0).toInt()
}

data class StudyRoutineTask(
    val id: String,
    val title: String,
    val targetMinutes: Int = 30,
    val completed: Boolean = false
)

data class StudyProgressSnapshot(
    val selectedGroup: StudyGroup = StudyGroup.SCIENCE,
    val completedChapterIds: Set<String> = emptySet(),
    val bookmarkedChapterIds: Set<String> = emptySet(),
    val mcqBestScores: Map<String, Int> = emptyMap(),
    val questionStats: Map<String, QuestionStat> = emptyMap(),
    val mistakeLastWrongOption: Map<String, Int> = emptyMap(),
    val examHistory: List<ExamHistoryEntry> = emptyList(),
    val studyMinutesToday: Int = 0,
    val dailyGoalMinutes: Int = 120,
    val studyStreakDays: Int = 0,
    val lastStudyDayKey: String = "",
    val routineTasks: List<StudyRoutineTask> = emptyList(),
    val routineDayKey: String = ""
)

data class GroupProgressSummary(
    val completedCount: Int,
    val totalCount: Int,
    val savedCount: Int,
    val totalQuestionsAvailable: Int = 0,
    val activeMistakeCount: Int = 0,
    val overallAccuracyPercent: Int? = null,
    val weakSubjectsCount: Int = 0
) {
    val percent: Int
        get() = if (totalCount <= 0) 0 else ((completedCount.toDouble() / totalCount) * 100.0).toInt().coerceIn(0, 100)
}
