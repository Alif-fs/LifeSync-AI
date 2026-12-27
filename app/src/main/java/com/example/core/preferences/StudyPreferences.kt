package com.example.core.preferences

import android.content.Context
import android.content.SharedPreferences
import com.example.data.study.ExamHistoryEntry
import com.example.data.study.ExamResultSummary
import com.example.data.study.QuestionStat
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyGroup
import com.example.data.study.StudyProgressSnapshot
import com.example.data.study.StudyRoutineTask
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Local on-device progress, Mistake Bank, Exam History, Study Streak, and Daily Routine storage
 * for the SSC 2027 Pro Study Hub.
 */
class StudyPreferences(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<StudyProgressSnapshot> = _state.asStateFlow()

    private fun dayKey(timeMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMillis))

    private fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return dayKey(cal.timeInMillis)
    }

    private fun loadState(): StudyProgressSnapshot {
        val today = dayKey()
        val savedDay = prefs.getString(KEY_STUDY_DAY, "").orEmpty()
        val minutesToday = if (savedDay == today) prefs.getInt(KEY_STUDY_MINUTES_TODAY, 0) else 0

        val lastStreakDay = prefs.getString(KEY_LAST_STREAK_DAY, "").orEmpty()
        val rawStreak = prefs.getInt(KEY_STUDY_STREAK, 0).coerceAtLeast(0)
        val activeStreak = if (lastStreakDay == today || lastStreakDay == yesterdayKey()) rawStreak else 0

        val group = StudyGroup.fromRaw(prefs.getString(KEY_GROUP, StudyGroup.SCIENCE.name))
        val savedRoutineDay = prefs.getString(KEY_ROUTINE_DAY, "").orEmpty()
        val loadedTasks = decodeTasks(prefs.getString(KEY_ROUTINE_TASKS, "").orEmpty())
        val effectiveTasks = when {
            loadedTasks.isEmpty() -> emptyList()
            savedRoutineDay != today -> loadedTasks.map { it.copy(completed = false) }
            else -> loadedTasks
        }

        return StudyProgressSnapshot(
            selectedGroup = group,
            completedChapterIds = prefs.getStringSet(KEY_COMPLETED, emptySet()).orEmpty().toSet(),
            bookmarkedChapterIds = prefs.getStringSet(KEY_BOOKMARKED, emptySet()).orEmpty().toSet(),
            mcqBestScores = decodeIntMap(prefs.getString(KEY_MCQ_SCORES, "").orEmpty()),
            questionStats = decodeQuestionStats(prefs.getString(KEY_QUESTION_STATS, "").orEmpty()),
            mistakeLastWrongOption = decodeIntMap(prefs.getString(KEY_MISTAKES, "").orEmpty()),
            examHistory = decodeExamHistory(prefs.getString(KEY_EXAM_HISTORY, "").orEmpty()),
            studyMinutesToday = minutesToday.coerceAtLeast(0),
            dailyGoalMinutes = prefs.getInt(KEY_DAILY_GOAL_MIN, 120).coerceIn(30, 600),
            studyStreakDays = activeStreak,
            lastStudyDayKey = lastStreakDay,
            routineTasks = effectiveTasks,
            routineDayKey = today
        )
    }

    fun selectGroup(group: StudyGroup) {
        prefs.edit().putString(KEY_GROUP, group.name).apply()
        _state.value = _state.value.copy(selectedGroup = group)
    }

    fun toggleChapterCompleted(chapterId: String) {
        val next = _state.value.completedChapterIds.toMutableSet()
        if (!next.add(chapterId)) next.remove(chapterId)
        prefs.edit().putStringSet(KEY_COMPLETED, next).apply()
        _state.value = _state.value.copy(completedChapterIds = next)
    }

    fun toggleChapterBookmarked(chapterId: String) {
        val next = _state.value.bookmarkedChapterIds.toMutableSet()
        if (!next.add(chapterId)) next.remove(chapterId)
        prefs.edit().putStringSet(KEY_BOOKMARKED, next).apply()
        _state.value = _state.value.copy(bookmarkedChapterIds = next)
    }

    fun recordMcqScore(chapterId: String, score: Int) {
        val current = _state.value.mcqBestScores[chapterId] ?: -1
        if (score <= current) return
        val next = _state.value.mcqBestScores.toMutableMap()
        next[chapterId] = score.coerceAtLeast(0)
        prefs.edit().putString(KEY_MCQ_SCORES, encodeIntMap(next)).apply()
        _state.value = _state.value.copy(mcqBestScores = next)
    }

    fun recordQuestionAttempt(questionId: String, selectedOption: Int, isCorrect: Boolean) {
        val stats = _state.value.questionStats.toMutableMap()
        val prev = stats[questionId] ?: QuestionStat()
        stats[questionId] = if (isCorrect) {
            prev.copy(correct = prev.correct + 1)
        } else {
            prev.copy(wrong = prev.wrong + 1)
        }

        val mistakes = _state.value.mistakeLastWrongOption.toMutableMap()
        if (isCorrect) {
            mistakes.remove(questionId)
        } else {
            mistakes[questionId] = selectedOption
        }

        prefs.edit()
            .putString(KEY_QUESTION_STATS, encodeQuestionStats(stats))
            .putString(KEY_MISTAKES, encodeIntMap(mistakes))
            .apply()
        _state.value = _state.value.copy(
            questionStats = stats,
            mistakeLastWrongOption = mistakes
        )
        touchStudyStreak()
    }

    fun recordExamResult(result: ExamResultSummary) {
        val stats = _state.value.questionStats.toMutableMap()
        val mistakes = _state.value.mistakeLastWrongOption.toMutableMap()

        result.items.forEach { item ->
            val sel = result.answers[item.mcq.id] ?: return@forEach
            val isCorrect = sel == item.mcq.correctIndex
            val prev = stats[item.mcq.id] ?: QuestionStat()
            stats[item.mcq.id] = if (isCorrect) {
                prev.copy(correct = prev.correct + 1)
            } else {
                prev.copy(wrong = prev.wrong + 1)
            }
            if (isCorrect) {
                mistakes.remove(item.mcq.id)
            } else {
                mistakes[item.mcq.id] = sel
            }
        }

        val entry = ExamHistoryEntry(
            id = result.sessionId,
            titleEn = result.titleEn,
            titleBn = result.titleBn,
            timestampMillis = result.timestampMillis,
            correctCount = result.correctCount,
            wrongCount = result.wrongCount,
            skippedCount = result.skippedCount,
            score = result.rawScore,
            maxScore = result.maxScore.toInt(),
            durationSeconds = result.durationSeconds
        )
        val history = (listOf(entry) + _state.value.examHistory).take(MAX_EXAM_HISTORY)

        prefs.edit()
            .putString(KEY_QUESTION_STATS, encodeQuestionStats(stats))
            .putString(KEY_MISTAKES, encodeIntMap(mistakes))
            .putString(KEY_EXAM_HISTORY, encodeExamHistory(history))
            .apply()
        _state.value = _state.value.copy(
            questionStats = stats,
            mistakeLastWrongOption = mistakes,
            examHistory = history
        )
        touchStudyStreak()
    }

    fun dismissMistake(questionId: String) {
        val mistakes = _state.value.mistakeLastWrongOption.toMutableMap()
        if (mistakes.remove(questionId) != null) {
            prefs.edit().putString(KEY_MISTAKES, encodeIntMap(mistakes)).apply()
            _state.value = _state.value.copy(mistakeLastWrongOption = mistakes)
        }
    }

    fun clearAllMistakes() {
        prefs.edit().remove(KEY_MISTAKES).apply()
        _state.value = _state.value.copy(mistakeLastWrongOption = emptyMap())
    }

    fun addStudyMinutes(minutes: Int) {
        if (minutes <= 0) return
        val today = dayKey()
        val savedDay = prefs.getString(KEY_STUDY_DAY, "").orEmpty()
        val base = if (savedDay == today) _state.value.studyMinutesToday else 0
        val updated = (base + minutes).coerceAtMost(960)
        prefs.edit()
            .putString(KEY_STUDY_DAY, today)
            .putInt(KEY_STUDY_MINUTES_TODAY, updated)
            .apply()
        _state.value = _state.value.copy(studyMinutesToday = updated)
        touchStudyStreak()
    }

    fun setDailyGoalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(30, 600)
        prefs.edit().putInt(KEY_DAILY_GOAL_MIN, clamped).apply()
        _state.value = _state.value.copy(dailyGoalMinutes = clamped)
    }

    fun ensureDefaultRoutine(isBangla: Boolean) {
        if (_state.value.routineTasks.isNotEmpty()) return
        val defaults = SscExamEngine.defaultRoutineForGroup(_state.value.selectedGroup, isBangla)
        saveRoutine(defaults)
    }

    fun resetRoutineToGroupDefault(isBangla: Boolean) {
        val defaults = SscExamEngine.defaultRoutineForGroup(_state.value.selectedGroup, isBangla)
        saveRoutine(defaults)
    }

    fun toggleRoutineTask(taskId: String) {
        val next = _state.value.routineTasks.map {
            if (it.id == taskId) it.copy(completed = !it.completed) else it
        }
        saveRoutine(next)
    }

    fun addRoutineTask(title: String, targetMinutes: Int = 30) {
        val clean = title.trim().replace("|", " ").replace(";", " ").take(80)
        if (clean.isEmpty()) return
        val next = _state.value.routineTasks + StudyRoutineTask(
            id = "rt_${System.currentTimeMillis()}",
            title = clean,
            targetMinutes = targetMinutes.coerceIn(10, 180),
            completed = false
        )
        saveRoutine(next)
    }

    fun deleteRoutineTask(taskId: String) {
        val next = _state.value.routineTasks.filterNot { it.id == taskId }
        saveRoutine(next)
    }

    private fun saveRoutine(tasks: List<StudyRoutineTask>) {
        val today = dayKey()
        prefs.edit()
            .putString(KEY_ROUTINE_DAY, today)
            .putString(KEY_ROUTINE_TASKS, encodeTasks(tasks))
            .apply()
        _state.value = _state.value.copy(routineTasks = tasks, routineDayKey = today)
    }

    private fun touchStudyStreak() {
        val today = dayKey()
        val last = _state.value.lastStudyDayKey
        if (last == today) return
        val nextStreak = if (last == yesterdayKey()) _state.value.studyStreakDays + 1 else 1
        prefs.edit()
            .putString(KEY_LAST_STREAK_DAY, today)
            .putInt(KEY_STUDY_STREAK, nextStreak)
            .apply()
        _state.value = _state.value.copy(studyStreakDays = nextStreak, lastStudyDayKey = today)
    }

    private fun encodeIntMap(map: Map<String, Int>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value}" }

    private fun decodeIntMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val out = mutableMapOf<String, Int>()
        raw.split(";").forEach { pair ->
            val p = pair.split("=")
            if (p.size == 2) {
                val v = p[1].toIntOrNull()
                if (v != null && p[0].isNotBlank()) out[p[0]] = v
            }
        }
        return out
    }

    private fun encodeQuestionStats(map: Map<String, QuestionStat>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value.correct},${it.value.wrong}" }

    private fun decodeQuestionStats(raw: String): Map<String, QuestionStat> {
        if (raw.isBlank()) return emptyMap()
        val out = mutableMapOf<String, QuestionStat>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("=")
            if (parts.size == 2 && parts[0].isNotBlank()) {
                val counts = parts[1].split(",")
                if (counts.size == 2) {
                    val c = counts[0].toIntOrNull() ?: 0
                    val w = counts[1].toIntOrNull() ?: 0
                    out[parts[0]] = QuestionStat(correct = c.coerceAtLeast(0), wrong = w.coerceAtLeast(0))
                }
            }
        }
        return out
    }

    private fun encodeExamHistory(list: List<ExamHistoryEntry>): String =
        list.joinToString("\n") { e ->
            listOf(
                e.id.replace("|", "_"),
                e.titleEn.replace("|", " ").replace("\n", " "),
                e.titleBn.replace("|", " ").replace("\n", " "),
                e.timestampMillis.toString(),
                e.correctCount.toString(),
                e.wrongCount.toString(),
                e.skippedCount.toString(),
                e.score.toString(),
                e.maxScore.toString(),
                e.durationSeconds.toString()
            ).joinToString("|")
        }

    private fun decodeExamHistory(raw: String): List<ExamHistoryEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 10) return@mapNotNull null
            runCatching {
                ExamHistoryEntry(
                    id = parts[0],
                    titleEn = parts[1],
                    titleBn = parts[2],
                    timestampMillis = parts[3].toLong(),
                    correctCount = parts[4].toInt(),
                    wrongCount = parts[5].toInt(),
                    skippedCount = parts[6].toInt(),
                    score = parts[7].toDouble(),
                    maxScore = parts[8].toInt(),
                    durationSeconds = parts[9].toInt()
                )
            }.getOrNull()
        }.toList()
    }

    private fun encodeTasks(list: List<StudyRoutineTask>): String =
        list.joinToString("\n") { t ->
            "${t.id}|${t.title.replace("|", " ")}|${t.targetMinutes}|${if (t.completed) 1 else 0}"
        }

    private fun decodeTasks(raw: String): List<StudyRoutineTask> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val p = line.split("|")
            if (p.size < 4) return@mapNotNull null
            val mins = p[2].toIntOrNull() ?: 30
            StudyRoutineTask(
                id = p[0],
                title = p[1],
                targetMinutes = mins,
                completed = p[3] == "1"
            )
        }.toList()
    }

    companion object {
        private const val PREFS_NAME = "lifesync_ssc_study_prefs"
        private const val KEY_GROUP = "selected_group"
        private const val KEY_COMPLETED = "completed_chapters"
        private const val KEY_BOOKMARKED = "bookmarked_chapters"
        private const val KEY_MCQ_SCORES = "mcq_best_scores"
        private const val KEY_QUESTION_STATS = "question_stats"
        private const val KEY_MISTAKES = "mistake_bank"
        private const val KEY_EXAM_HISTORY = "exam_history"
        private const val KEY_STUDY_DAY = "study_minutes_day"
        private const val KEY_STUDY_MINUTES_TODAY = "study_minutes_today"
        private const val KEY_DAILY_GOAL_MIN = "study_daily_goal_min"
        private const val KEY_LAST_STREAK_DAY = "study_last_streak_day"
        private const val KEY_STUDY_STREAK = "study_streak_days"
        private const val KEY_ROUTINE_DAY = "study_routine_day"
        private const val KEY_ROUTINE_TASKS = "study_routine_tasks"
        private const val MAX_EXAM_HISTORY = 30
    }
}
