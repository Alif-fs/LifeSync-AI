package com.example.data.study

import kotlin.math.roundToInt

/**
 * Pure Britto-style exam builder, scorer, mistake aggregator, and mastery analytics engine.
 * All scores and percentages reflect real user attempts only.
 */
object SscExamEngine {

    fun allItemsForGroup(group: StudyGroup): List<ExamQuestionItem> {
        val result = mutableListOf<ExamQuestionItem>()
        SscCurriculumRepository.subjectsForGroup(group).forEach { subject ->
            subject.chapters.forEach { chapter ->
                chapter.mcqs.forEach { mcq ->
                    result.add(
                        ExamQuestionItem(
                            mcq = mcq,
                            subjectId = subject.id,
                            subjectTitleEn = subject.titleEn,
                            subjectTitleBn = subject.titleBn,
                            chapterId = chapter.id,
                            chapterTitleEn = chapter.titleEn,
                            chapterTitleBn = chapter.titleBn
                        )
                    )
                }
            }
        }
        return result
    }

    fun buildSession(
        group: StudyGroup,
        config: ExamConfig,
        mistakeIds: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis(),
        shuffle: Boolean = true
    ): ActiveExamSession {
        var pool = allItemsForGroup(group)
        if (config.onlyMistakes) {
            pool = pool.filter { mistakeIds.contains(it.mcq.id) }
        }
        if (config.subjectIds.isNotEmpty()) {
            pool = pool.filter { config.subjectIds.contains(it.subjectId) }
        }
        if (config.difficulty != null) {
            pool = pool.filter { it.mcq.difficulty == config.difficulty }
        }
        val bFilter = config.boardFilter
        if (bFilter != null && bFilter != EducationBoard.ALL) {
            pool = pool.filter { it.mcq.board == bFilter }
        }
        if (config.highYieldOnly) {
            pool = pool.filter { it.mcq.isHighYield }
        }
        val ordered = if (shuffle) pool.shuffled() else pool
        val picked = if (config.questionCount > 0) ordered.take(config.questionCount) else ordered
        return ActiveExamSession(
            id = "exam_${nowMillis}_${picked.size}",
            config = config,
            items = picked,
            startedAtMillis = nowMillis
        )
    }

    fun scoreSession(
        session: ActiveExamSession,
        answers: Map<String, Int>,
        durationSeconds: Int,
        finishedAtMillis: Long = System.currentTimeMillis()
    ): ExamResultSummary {
        var correct = 0
        var wrong = 0
        var skipped = 0

        val breakdownMap = linkedMapOf<String, MutableList<Pair<ExamQuestionItem, Int?>>>()
        session.items.forEach { item ->
            val selected = answers[item.mcq.id]
            when {
                selected == null -> skipped++
                selected == item.mcq.correctIndex -> correct++
                else -> wrong++
            }
            breakdownMap.getOrPut(item.subjectId) { mutableListOf() }.add(item to selected)
        }

        val penalty = if (session.config.negativeMarking) wrong * 0.25 else 0.0
        val raw = ((correct - penalty).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0

        val breakdowns = breakdownMap.map { (subId, pairs) ->
            val first = pairs.first().first
            var c = 0
            var w = 0
            var s = 0
            pairs.forEach { (it, sel) ->
                when {
                    sel == null -> s++
                    sel == it.mcq.correctIndex -> c++
                    else -> w++
                }
            }
            SubjectExamBreakdown(
                subjectId = subId,
                titleEn = first.subjectTitleEn,
                titleBn = first.subjectTitleBn,
                correct = c,
                wrong = w,
                skipped = s
            )
        }

        return ExamResultSummary(
            sessionId = session.id,
            titleEn = session.config.titleEn,
            titleBn = session.config.titleBn,
            timestampMillis = finishedAtMillis,
            durationSeconds = durationSeconds.coerceAtLeast(1),
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            rawScore = raw,
            maxScore = session.items.size.toDouble(),
            negativeMarking = session.config.negativeMarking,
            answers = answers.toMap(),
            items = session.items,
            subjectBreakdowns = breakdowns
        )
    }

    fun computeSubjectMastery(
        group: StudyGroup,
        progress: StudyProgressSnapshot
    ): List<SubjectMasteryStat> {
        return SscCurriculumRepository.subjectsForGroup(group).map { subject ->
            val allMcqs = subject.chapters.flatMap { it.mcqs }
            var attempts = 0
            var correct = 0
            var wrong = 0
            var mistakes = 0
            allMcqs.forEach { mcq ->
                val st = progress.questionStats[mcq.id]
                if (st != null) {
                    attempts += st.attempts
                    correct += st.correct
                    wrong += st.wrong
                }
                if (progress.mistakeLastWrongOption.containsKey(mcq.id)) {
                    mistakes++
                }
            }
            val acc = if (attempts == 0) null else ((correct.toDouble() / attempts) * 100.0).toInt()
            val mastery = when {
                attempts == 0 && mistakes == 0 -> MasteryLevel.NEW
                mistakes > 0 || (acc != null && acc < 60) -> MasteryLevel.WEAK
                acc != null && acc >= 80 -> MasteryLevel.STRONG
                else -> MasteryLevel.LEARNING
            }
            SubjectMasteryStat(
                subject = subject,
                completedChapters = subject.chapters.count { progress.completedChapterIds.contains(it.id) },
                totalChapters = subject.chapters.size,
                totalMcqs = allMcqs.size,
                attempts = attempts,
                correct = correct,
                wrong = wrong,
                activeMistakes = mistakes,
                mastery = mastery
            )
        }
    }

    fun findMistakeItems(
        group: StudyGroup,
        mistakeIds: Set<String>
    ): List<ExamQuestionItem> {
        if (mistakeIds.isEmpty()) return emptyList()
        return allItemsForGroup(group).filter { mistakeIds.contains(it.mcq.id) }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }

    fun formatScore(score: Double): String {
        val rounded = (score * 100.0).roundToInt() / 100.0
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    }

    fun defaultRoutineForGroup(group: StudyGroup, isBangla: Boolean): List<StudyRoutineTask> = when (group) {
        StudyGroup.SCIENCE -> if (isBangla) listOf(
            StudyRoutineTask("r1", "গণিত ও উচ্চতর গণিত — সূত্র + ৫টি অঙ্ক", 45),
            StudyRoutineTask("r2", "পদার্থবিজ্ঞান — ১টি অধ্যায় রিভিশন + MCQ", 35),
            StudyRoutineTask("r3", "রসায়ন / জীববিজ্ঞান — নোট ও CQ অনুশীলন", 30),
            StudyRoutineTask("r4", "বাংলা ও ইংরেজি — ব্যাকরণ / রাইটিং", 25)
        ) else listOf(
            StudyRoutineTask("r1", "Math & Higher Math — formulas + 5 problems", 45),
            StudyRoutineTask("r2", "Physics — 1 chapter notes + MCQ drill", 35),
            StudyRoutineTask("r3", "Chemistry / Biology — diagram & CQ review", 30),
            StudyRoutineTask("r4", "Bangla & English — grammar / writing", 25)
        )
        StudyGroup.BUSINESS -> if (isBangla) listOf(
            StudyRoutineTask("r1", "হিসাববিজ্ঞান — জাবেদা ও সমীকরণ অনুশীলন", 45),
            StudyRoutineTask("r2", "ফিন্যান্স ও ব্যাংকিং — সময়মূল্য অঙ্ক", 30),
            StudyRoutineTask("r3", "ব্যবসায় উদ্যোগ / সাধারণ বিজ্ঞান নোট", 25),
            StudyRoutineTask("r4", "গণিত ও ইংরেজি — MCQ প্র্যাকটিস", 30)
        ) else listOf(
            StudyRoutineTask("r1", "Accounting — equation & ledger practice", 45),
            StudyRoutineTask("r2", "Finance & Banking — TVM problems", 30),
            StudyRoutineTask("r3", "Business Ent. / General Science notes", 25),
            StudyRoutineTask("r4", "Math & English — quick MCQ drill", 30)
        )
        StudyGroup.HUMANITIES -> if (isBangla) listOf(
            StudyRoutineTask("r1", "ইতিহাস ও পৌরনীতি — ১টি অধ্যায় ও CQ পয়েন্ট", 35),
            StudyRoutineTask("r2", "ভূগোল ও অর্থনীতি — চিত্র ও সূত্র রিভিশন", 35),
            StudyRoutineTask("r3", "সাধারণ গণিত ও সাধারণ বিজ্ঞান — অনুশীলন", 30),
            StudyRoutineTask("r4", "বাংলা ও ইংরেজি — রিডিং ও ব্যাকরণ", 25)
        ) else listOf(
            StudyRoutineTask("r1", "History & Civics — 1 chapter & CQ outline", 35),
            StudyRoutineTask("r2", "Geography & Economics — maps & curves", 35),
            StudyRoutineTask("r3", "General Math & Science — practice", 30),
            StudyRoutineTask("r4", "Bangla & English — reading & grammar", 25)
        )
    }
}
