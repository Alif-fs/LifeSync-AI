package com.example.data.study

/**
 * Admin governance rules and serializable records for live SSC 2027 Hub updates.
 * Firestore security rules independently enforce the verified Admin email for all cloud writes.
 */
object SscAdminConfig {
    const val ADMIN_EMAIL: String = "al.29755555@gmail.com"
    const val COLLECTION_MCQS: String = "ssc_custom_mcqs"
    const val COLLECTION_NEWS: String = "ssc_custom_news"

    fun isAuthorizedAdmin(
        isGuest: Boolean,
        email: String?,
        isEmailVerified: Boolean
    ): Boolean {
        if (isGuest || !isEmailVerified) return false
        return email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true
    }
}

data class CustomMcqRecord(
    val id: String,
    val subjectId: String,
    val chapterId: String,
    val questionEn: String,
    val questionBn: String,
    val optionsEn: List<String>,
    val optionsBn: List<String>,
    val correctIndex: Int,
    val explanationEn: String,
    val explanationBn: String,
    val difficulty: McqDifficulty = McqDifficulty.MEDIUM,
    val board: EducationBoard = EducationBoard.DHAKA,
    val boardYear: Int? = 2026,
    val isHighYield: Boolean = true,
    val detailedNoteEn: String = "",
    val detailedNoteBn: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toStudyMcq(): StudyMcq = StudyMcq(
        id = id,
        questionEn = questionEn,
        questionBn = questionBn.ifBlank { questionEn },
        optionsEn = optionsEn,
        optionsBn = if (optionsBn.size == 4 && optionsBn.all { it.isNotBlank() }) optionsBn else optionsEn,
        correctIndex = correctIndex.coerceIn(0, 3),
        explanationEn = explanationEn,
        explanationBn = explanationBn.ifBlank { explanationEn },
        difficulty = difficulty,
        board = board,
        boardYear = boardYear,
        isHighYield = isHighYield,
        detailedNoteEn = detailedNoteEn,
        detailedNoteBn = detailedNoteBn.ifBlank { detailedNoteEn }
    )
}

data class CustomNewsRecord(
    val id: String,
    val category: NewsCategory = NewsCategory.SYLLABUS,
    val badgeEn: String,
    val badgeBn: String,
    val titleEn: String,
    val titleBn: String,
    val summaryEn: String,
    val summaryBn: String,
    val actionTipEn: String,
    val actionTipBn: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toNewsItem(): SscNewsItem = SscNewsItem(
        id = id,
        category = category,
        badgeEn = badgeEn,
        badgeBn = badgeBn.ifBlank { badgeEn },
        titleEn = titleEn,
        titleBn = titleBn.ifBlank { titleEn },
        summaryEn = summaryEn,
        summaryBn = summaryBn.ifBlank { summaryEn },
        actionTipEn = actionTipEn,
        actionTipBn = actionTipBn.ifBlank { actionTipEn }
    )
}

sealed interface AdminSyncResult {
    data object Idle : AdminSyncResult
    data object Working : AdminSyncResult
    data class Success(val message: String) : AdminSyncResult
    data class Error(val message: String) : AdminSyncResult
}
