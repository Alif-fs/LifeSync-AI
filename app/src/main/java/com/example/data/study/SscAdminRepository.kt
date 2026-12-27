package com.example.data.study

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * Manages Admin-authored SSC 2027 MCQs and News updates with local cache persistence
 * and Firebase Firestore cloud sync guarded by verified Admin security rules.
 */
class SscAdminRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val firestore by lazy { Firebase.firestore }

    private val _customMcqs = MutableStateFlow(loadMcqs())
    val customMcqs: StateFlow<List<CustomMcqRecord>> = _customMcqs.asStateFlow()

    private val _customNews = MutableStateFlow(loadNews())
    val customNews: StateFlow<List<CustomNewsRecord>> = _customNews.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow(prefs.getLong(KEY_LAST_SYNC, 0L))
    val lastSyncMillis: StateFlow<Long> = _lastSyncMillis.asStateFlow()

    init {
        SscCurriculumRepository.setCustomMcqs(_customMcqs.value)
    }

    suspend fun pullFromCloudIfSignedIn(): Result<Pair<Int, Int>> {
        val user = Firebase.auth.currentUser ?: return Result.failure(IllegalStateException("Sign in required for cloud sync."))
        return runCatching {
            val mcqSnap = firestore.collection(SscAdminConfig.COLLECTION_MCQS).get().await()
            val newsSnap = firestore.collection(SscAdminConfig.COLLECTION_NEWS).get().await()

            val remoteMcqs = mcqSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                parseFirestoreMcq(doc.id, data)
            }
            val remoteNews = newsSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                parseFirestoreNews(doc.id, data)
            }

            if (remoteMcqs.isNotEmpty() || mcqSnap.metadata.isFromCache.not()) {
                val merged = mergeById(_customMcqs.value, remoteMcqs) { it.id to it.updatedAtMillis }
                saveMcqs(merged)
            }
            if (remoteNews.isNotEmpty() || newsSnap.metadata.isFromCache.not()) {
                val merged = mergeById(_customNews.value, remoteNews) { it.id to it.updatedAtMillis }
                saveNews(merged)
            }

            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST_SYNC, now).apply()
            _lastSyncMillis.value = now
            user.uid // touch to confirm active auth context
            _customMcqs.value.size to _customNews.value.size
        }
    }

    suspend fun upsertMcq(record: CustomMcqRecord, isOnline: Boolean): Result<Boolean> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(SecurityException("Sign in as Admin required."))
        if (!SscAdminConfig.isAuthorizedAdmin(false, user.email, user.isEmailVerified)) {
            return Result.failure(SecurityException("Only the verified Admin account can publish updates."))
        }
        val clean = sanitizeMcq(record)
        val updatedList = (_customMcqs.value.filterNot { it.id == clean.id } + clean)
            .sortedByDescending { it.updatedAtMillis }
        saveMcqs(updatedList)

        if (!isOnline) return Result.success(false)

        return runCatching {
            val payload = hashMapOf<String, Any>(
                "id" to clean.id,
                "subjectId" to clean.subjectId,
                "chapterId" to clean.chapterId,
                "questionEn" to clean.questionEn,
                "questionBn" to clean.questionBn,
                "optionsEn" to clean.optionsEn,
                "optionsBn" to clean.optionsBn,
                "correctIndex" to clean.correctIndex,
                "explanationEn" to clean.explanationEn,
                "explanationBn" to clean.explanationBn,
                "difficulty" to clean.difficulty.name,
                "board" to clean.board.name,
                "isHighYield" to clean.isHighYield,
                "detailedNoteEn" to clean.detailedNoteEn,
                "detailedNoteBn" to clean.detailedNoteBn,
                "updatedBy" to user.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (clean.boardYear != null) {
                payload["boardYear"] = clean.boardYear
            }
            firestore.collection(SscAdminConfig.COLLECTION_MCQS)
                .document(clean.id)
                .set(payload)
                .await()
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST_SYNC, now).apply()
            _lastSyncMillis.value = now
            true
        }
    }

    suspend fun deleteMcq(mcqId: String, isOnline: Boolean): Result<Boolean> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(SecurityException("Sign in as Admin required."))
        if (!SscAdminConfig.isAuthorizedAdmin(false, user.email, user.isEmailVerified)) {
            return Result.failure(SecurityException("Only the verified Admin account can delete items."))
        }
        saveMcqs(_customMcqs.value.filterNot { it.id == mcqId })
        if (!isOnline) return Result.success(false)
        return runCatching {
            firestore.collection(SscAdminConfig.COLLECTION_MCQS).document(mcqId).delete().await()
            true
        }
    }

    suspend fun upsertNews(record: CustomNewsRecord, isOnline: Boolean): Result<Boolean> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(SecurityException("Sign in as Admin required."))
        if (!SscAdminConfig.isAuthorizedAdmin(false, user.email, user.isEmailVerified)) {
            return Result.failure(SecurityException("Only the verified Admin account can publish updates."))
        }
        val clean = sanitizeNews(record)
        val updatedList = (_customNews.value.filterNot { it.id == clean.id } + clean)
            .sortedByDescending { it.updatedAtMillis }
        saveNews(updatedList)

        if (!isOnline) return Result.success(false)

        return runCatching {
            val payload = hashMapOf<String, Any>(
                "id" to clean.id,
                "category" to clean.category.name,
                "badgeEn" to clean.badgeEn,
                "badgeBn" to clean.badgeBn,
                "titleEn" to clean.titleEn,
                "titleBn" to clean.titleBn,
                "summaryEn" to clean.summaryEn,
                "summaryBn" to clean.summaryBn,
                "actionTipEn" to clean.actionTipEn,
                "actionTipBn" to clean.actionTipBn,
                "updatedBy" to user.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection(SscAdminConfig.COLLECTION_NEWS)
                .document(clean.id)
                .set(payload)
                .await()
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST_SYNC, now).apply()
            _lastSyncMillis.value = now
            true
        }
    }

    suspend fun deleteNews(newsId: String, isOnline: Boolean): Result<Boolean> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(SecurityException("Sign in as Admin required."))
        if (!SscAdminConfig.isAuthorizedAdmin(false, user.email, user.isEmailVerified)) {
            return Result.failure(SecurityException("Only the verified Admin account can delete items."))
        }
        saveNews(_customNews.value.filterNot { it.id == newsId })
        if (!isOnline) return Result.success(false)
        return runCatching {
            firestore.collection(SscAdminConfig.COLLECTION_NEWS).document(newsId).delete().await()
            true
        }
    }

    private fun saveMcqs(list: List<CustomMcqRecord>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("subjectId", m.subjectId)
                    put("chapterId", m.chapterId)
                    put("questionEn", m.questionEn)
                    put("questionBn", m.questionBn)
                    put("optionsEn", JSONArray(m.optionsEn))
                    put("optionsBn", JSONArray(m.optionsBn))
                    put("correctIndex", m.correctIndex)
                    put("explanationEn", m.explanationEn)
                    put("explanationBn", m.explanationBn)
                    put("difficulty", m.difficulty.name)
                    put("board", m.board.name)
                    if (m.boardYear != null) put("boardYear", m.boardYear)
                    put("isHighYield", m.isHighYield)
                    put("detailedNoteEn", m.detailedNoteEn)
                    put("detailedNoteBn", m.detailedNoteBn)
                    put("updatedAtMillis", m.updatedAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_MCQS, arr.toString()).apply()
        _customMcqs.value = list
        SscCurriculumRepository.setCustomMcqs(list)
    }

    private fun loadMcqs(): List<CustomMcqRecord> {
        val raw = prefs.getString(KEY_MCQS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val optsEn = obj.optJSONArray("optionsEn")?.toStringList() ?: return@mapNotNull null
                val optsBn = obj.optJSONArray("optionsBn")?.toStringList() ?: optsEn
                if (optsEn.size != 4) return@mapNotNull null
                CustomMcqRecord(
                    id = obj.optString("id"),
                    subjectId = obj.optString("subjectId"),
                    chapterId = obj.optString("chapterId"),
                    questionEn = obj.optString("questionEn"),
                    questionBn = obj.optString("questionBn").ifBlank { obj.optString("questionEn") },
                    optionsEn = optsEn,
                    optionsBn = if (optsBn.size == 4) optsBn else optsEn,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                    explanationEn = obj.optString("explanationEn"),
                    explanationBn = obj.optString("explanationBn"),
                    difficulty = McqDifficulty.entries.firstOrNull { it.name == obj.optString("difficulty") } ?: McqDifficulty.MEDIUM,
                    board = EducationBoard.entries.firstOrNull { it.name == obj.optString("board") } ?: EducationBoard.DHAKA,
                    boardYear = if (obj.has("boardYear")) obj.optInt("boardYear") else null,
                    isHighYield = obj.optBoolean("isHighYield", true),
                    detailedNoteEn = obj.optString("detailedNoteEn"),
                    detailedNoteBn = obj.optString("detailedNoteBn"),
                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                ).takeIf { it.id.isNotBlank() && it.questionEn.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveNews(list: List<CustomNewsRecord>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("category", n.category.name)
                    put("badgeEn", n.badgeEn)
                    put("badgeBn", n.badgeBn)
                    put("titleEn", n.titleEn)
                    put("titleBn", n.titleBn)
                    put("summaryEn", n.summaryEn)
                    put("summaryBn", n.summaryBn)
                    put("actionTipEn", n.actionTipEn)
                    put("actionTipBn", n.actionTipBn)
                    put("updatedAtMillis", n.updatedAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_NEWS, arr.toString()).apply()
        _customNews.value = list
    }

    private fun loadNews(): List<CustomNewsRecord> {
        val raw = prefs.getString(KEY_NEWS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                CustomNewsRecord(
                    id = obj.optString("id"),
                    category = NewsCategory.entries.firstOrNull { it.name == obj.optString("category") } ?: NewsCategory.SYLLABUS,
                    badgeEn = obj.optString("badgeEn").ifBlank { "Update" },
                    badgeBn = obj.optString("badgeBn").ifBlank { "আপডেট" },
                    titleEn = obj.optString("titleEn"),
                    titleBn = obj.optString("titleBn").ifBlank { obj.optString("titleEn") },
                    summaryEn = obj.optString("summaryEn"),
                    summaryBn = obj.optString("summaryBn").ifBlank { obj.optString("summaryEn") },
                    actionTipEn = obj.optString("actionTipEn"),
                    actionTipBn = obj.optString("actionTipBn"),
                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                ).takeIf { it.id.isNotBlank() && it.titleEn.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseFirestoreMcq(docId: String, data: Map<String, Any>): CustomMcqRecord? {
        val optsEn = (data["optionsEn"] as? List<*>)?.map { it.toString() }.orEmpty()
        val optsBn = (data["optionsBn"] as? List<*>)?.map { it.toString() }.orEmpty()
        if (optsEn.size != 4) return null
        val qEn = data["questionEn"] as? String ?: return null
        val updatedTs = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
        return CustomMcqRecord(
            id = docId,
            subjectId = (data["subjectId"] as? String).orEmpty(),
            chapterId = (data["chapterId"] as? String).orEmpty(),
            questionEn = qEn,
            questionBn = (data["questionBn"] as? String).orEmpty().ifBlank { qEn },
            optionsEn = optsEn,
            optionsBn = if (optsBn.size == 4) optsBn else optsEn,
            correctIndex = ((data["correctIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
            explanationEn = (data["explanationEn"] as? String).orEmpty(),
            explanationBn = (data["explanationBn"] as? String).orEmpty(),
            difficulty = McqDifficulty.entries.firstOrNull { it.name == data["difficulty"] as? String } ?: McqDifficulty.MEDIUM,
            board = EducationBoard.entries.firstOrNull { it.name == data["board"] as? String } ?: EducationBoard.DHAKA,
            boardYear = (data["boardYear"] as? Number)?.toInt(),
            isHighYield = data["isHighYield"] as? Boolean ?: true,
            detailedNoteEn = (data["detailedNoteEn"] as? String).orEmpty(),
            detailedNoteBn = (data["detailedNoteBn"] as? String).orEmpty(),
            updatedAtMillis = updatedTs
        )
    }

    private fun parseFirestoreNews(docId: String, data: Map<String, Any>): CustomNewsRecord? {
        val titleEn = data["titleEn"] as? String ?: return null
        val summaryEn = data["summaryEn"] as? String ?: return null
        val updatedTs = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
        return CustomNewsRecord(
            id = docId,
            category = NewsCategory.entries.firstOrNull { it.name == data["category"] as? String } ?: NewsCategory.SYLLABUS,
            badgeEn = (data["badgeEn"] as? String).orEmpty().ifBlank { "Update" },
            badgeBn = (data["badgeBn"] as? String).orEmpty().ifBlank { "আপডেট" },
            titleEn = titleEn,
            titleBn = (data["titleBn"] as? String).orEmpty().ifBlank { titleEn },
            summaryEn = summaryEn,
            summaryBn = (data["summaryBn"] as? String).orEmpty().ifBlank { summaryEn },
            actionTipEn = (data["actionTipEn"] as? String).orEmpty(),
            actionTipBn = (data["actionTipBn"] as? String).orEmpty(),
            updatedAtMillis = updatedTs
        )
    }

    private fun sanitizeMcq(r: CustomMcqRecord): CustomMcqRecord {
        val qEn = r.questionEn.trim().take(400)
        val qBn = r.questionBn.trim().ifBlank { qEn }.take(400)
        val oEn = r.optionsEn.map { it.trim().take(120) }
        val oBn = if (r.optionsBn.size == 4 && r.optionsBn.all { it.isNotBlank() }) {
            r.optionsBn.map { it.trim().take(120) }
        } else oEn
        return r.copy(
            id = r.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120),
            questionEn = qEn,
            questionBn = qBn,
            optionsEn = oEn,
            optionsBn = oBn,
            correctIndex = r.correctIndex.coerceIn(0, 3),
            explanationEn = r.explanationEn.trim().take(500),
            explanationBn = r.explanationBn.trim().ifBlank { r.explanationEn.trim() }.take(500),
            detailedNoteEn = r.detailedNoteEn.trim().take(500),
            detailedNoteBn = r.detailedNoteBn.trim().ifBlank { r.detailedNoteEn.trim() }.take(500),
            boardYear = r.boardYear?.coerceIn(2015, 2030),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun sanitizeNews(r: CustomNewsRecord): CustomNewsRecord {
        val tEn = r.titleEn.trim().take(140)
        val tBn = r.titleBn.trim().ifBlank { tEn }.take(180)
        val sEn = r.summaryEn.trim().take(600)
        val sBn = r.summaryBn.trim().ifBlank { sEn }.take(800)
        return r.copy(
            id = r.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120),
            badgeEn = r.badgeEn.trim().ifBlank { "Update" }.take(30),
            badgeBn = r.badgeBn.trim().ifBlank { "আপডেট" }.take(40),
            titleEn = tEn,
            titleBn = tBn,
            summaryEn = sEn,
            summaryBn = sBn,
            actionTipEn = r.actionTipEn.trim().take(300),
            actionTipBn = r.actionTipBn.trim().ifBlank { r.actionTipEn.trim() }.take(400),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun <T> mergeById(
        local: List<T>,
        remote: List<T>,
        keyAndTime: (T) -> Pair<String, Long>
    ): List<T> {
        val map = linkedMapOf<String, T>()
        local.forEach { item -> map[keyAndTime(item).first] = item }
        remote.forEach { item ->
            val (id, ts) = keyAndTime(item)
            val prev = map[id]
            if (prev == null || ts >= keyAndTime(prev).second) {
                map[id] = item
            }
        }
        return map.values.sortedByDescending { keyAndTime(it).second }
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).map { optString(it) }

    companion object {
        private const val PREFS_NAME = "ssc_admin_content_prefs"
        private const val KEY_MCQS = "custom_mcqs_json"
        private const val KEY_NEWS = "custom_news_json"
        private const val KEY_LAST_SYNC = "last_cloud_sync_millis"
    }
}
