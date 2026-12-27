package com.example.data.backup

import com.example.data.local.entity.ActivityLogEntity
import com.example.data.local.entity.AiMessageEntity
import com.example.data.local.entity.DeviceInfoEntity
import com.example.data.local.entity.HealthMetricEntity
import com.example.data.local.entity.NutritionLogEntity
import com.example.data.local.entity.SyncStatus
import com.example.data.local.entity.UserSettingsEntity
import com.example.data.remote.ActivityLogDto
import com.example.data.remote.ActivityType
import com.example.data.remote.DataSource
import com.example.data.remote.HealthMetricDto
import com.example.data.remote.HealthMetricType
import com.example.data.remote.MealType
import com.example.data.remote.NutritionLogDto
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure, deterministic core engine for LifeSync AI backup, restore, duplicate prevention,
 * ownership enforcement, private-photo consent gating, safe deletion guards, and portable
 * personal data export/import.
 */
object BackupEngine {

    /** Strict ownership invariant: only records owned by the authenticated UID may be backed up or restored. */
    fun isRecordOwnedByUser(recordUserId: String, authenticatedUid: String): Boolean {
        return authenticatedUid.isNotBlank() && recordUserId == authenticatedUid
    }

    /**
     * Private photographs are NEVER uploaded without explicit user consent AND available encrypted cloud storage.
     */
    fun shouldUploadPrivatePhotos(
        userConsented: Boolean,
        cloudPhotoStorageAvailable: Boolean
    ): Boolean = userConsented && cloudPhotoStorageAvailable

    /**
     * Hard safety invariant: local records must never be wiped while any record is still pending or failed backup.
     */
    fun canSafelyDeleteLocalAfterBackup(pendingCount: Int, failedCount: Int): Boolean {
        return pendingCount == 0 && failedCount == 0
    }

    /**
     * Deduplicates and ownership-filters local records before uploading to cloud backup.
     * Preserves original record IDs and timestamps.
     */
    fun <T> planBackupRecords(
        localRecords: List<T>,
        authenticatedUid: String,
        idOf: (T) -> String,
        ownerOf: (T) -> String,
        syncStatusOf: (T) -> String,
        alreadyQueuedOrUploadedIds: Set<String> = emptySet(),
        forceIncludeSynced: Boolean = false
    ): BackupPlan<T> {
        val seenIds = hashSetOf<String>()
        val toUpload = mutableListOf<T>()
        var skippedUnauthorized = 0
        var skippedDuplicates = 0

        for (record in localRecords) {
            val owner = ownerOf(record)
            if (!isRecordOwnedByUser(owner, authenticatedUid)) {
                skippedUnauthorized += 1
                continue
            }
            val id = idOf(record).trim()
            if (id.isEmpty() || !seenIds.add(id)) {
                skippedDuplicates += 1
                continue
            }
            val status = syncStatusOf(record)
            if (!forceIncludeSynced && status == SyncStatus.SYNCED && id !in alreadyQueuedOrUploadedIds) {
                skippedDuplicates += 1
                continue
            }
            toUpload.add(record)
        }

        return BackupPlan(
            toUpload = toUpload,
            skippedUnauthorized = skippedUnauthorized,
            skippedDuplicateIds = skippedDuplicates
        )
    }

    /**
     * Plans a safe cloud-to-local restore merge:
     * - Rejects any record not owned by [authenticatedUid].
     * - Skips duplicates whose UUID already exists locally as SYNCED with identical core fields/timestamp.
     * - NEVER overwrites unsynced local records (PENDING / FAILED).
     */
    fun <R, L> planRestoreMerge(
        remoteRecords: List<R>,
        localRecords: List<L>,
        authenticatedUid: String,
        remoteIdOf: (R) -> String,
        remoteOwnerOf: (R) -> String,
        localIdOf: (L) -> String,
        localSyncStatusOf: (L) -> String,
        pendingDeleteIds: Set<String> = emptySet(),
        isSameContent: (R, L) -> Boolean,
        toLocalEntity: (R) -> L
    ): RestoreMergePlan<L> {
        val localById = localRecords.associateBy(localIdOf)
        val seenRemoteIds = hashSetOf<String>()
        val toInsert = mutableListOf<L>()
        var duplicatesSkipped = 0
        var preservedUnsynced = 0
        var unauthorizedSkipped = 0

        for (remote in remoteRecords) {
            if (!isRecordOwnedByUser(remoteOwnerOf(remote), authenticatedUid)) {
                unauthorizedSkipped += 1
                continue
            }
            val id = remoteIdOf(remote).trim()
            if (id.isEmpty() || !seenRemoteIds.add(id)) {
                duplicatesSkipped += 1
                continue
            }
            if (id in pendingDeleteIds) {
                preservedUnsynced += 1
                continue
            }
            val existing = localById[id]
            if (existing != null) {
                val status = localSyncStatusOf(existing)
                if (status != SyncStatus.SYNCED) {
                    preservedUnsynced += 1
                    continue
                }
                if (isSameContent(remote, existing)) {
                    duplicatesSkipped += 1
                    continue
                }
            }
            toInsert.add(toLocalEntity(remote))
        }

        return RestoreMergePlan(
            toInsertLocally = toInsert,
            duplicatesSkipped = duplicatesSkipped,
            preservedUnsyncedLocal = preservedUnsynced,
            unauthorizedSkipped = unauthorizedSkipped
        )
    }

    fun isSameHealth(dto: HealthMetricDto, local: HealthMetricEntity): Boolean {
        return dto.metricType == local.metricType &&
            dto.value == local.value &&
            dto.secondaryValue == local.secondaryValue &&
            dto.note == local.note &&
            dto.source == local.source
    }

    fun isSameNutrition(dto: NutritionLogDto, local: NutritionLogEntity): Boolean {
        return dto.title == local.title &&
            dto.mealType == local.mealType &&
            dto.calories == local.calories &&
            dto.proteinGrams == local.proteinGrams &&
            dto.carbsGrams == local.carbsGrams &&
            dto.fatGrams == local.fatGrams &&
            dto.fiberGrams == local.fiberGrams &&
            dto.servingSize == local.servingSize &&
            dto.waterMl == local.waterMl &&
            dto.note == local.note
    }

    fun isSameActivity(dto: ActivityLogDto, local: ActivityLogEntity): Boolean {
        return dto.title == local.title &&
            dto.activityType == local.activityType &&
            dto.durationMinutes == local.durationMinutes &&
            dto.steps == local.steps &&
            dto.distanceKm == local.distanceKm &&
            dto.caloriesBurned == local.caloriesBurned &&
            dto.source == local.source &&
            dto.note == local.note
    }

    /**
     * Builds a portable, strictly schema-versioned personal data backup JSON document.
     * Explicitly marks `privatePhotosIncluded = false` and never includes secrets or tokens.
     */
    fun buildPersonalDataJson(bundle: PersonalDataBundle): String {
        val root = JSONObject().apply {
            put("app", "LifeSync AI")
            put("schemaVersion", bundle.schemaVersion)
            put("exportedAtMillis", bundle.exportedAtMillis)
            put("appVersion", bundle.appVersion)
            put("deviceLabel", bundle.deviceLabel)
            put("privatePhotosIncluded", false)
            put("privatePhotosNotice", "Private food photos are never included in cloud backups or exports without explicit consent.")

            bundle.userSettings?.let { s ->
                put(
                    "settings",
                    JSONObject().apply {
                        put("displayName", s.displayName)
                        put("preferredLanguage", s.preferredLanguage)
                        put("themeMode", s.themeMode)
                        put("unitSystem", s.unitSystem)
                        put("updatedAtMillis", s.updatedAtMillis)
                    }
                )
            }

            put(
                "healthMetrics",
                JSONArray().apply {
                    bundle.healthMetrics.forEach { m ->
                        put(
                            JSONObject().apply {
                                put("id", m.id)
                                put("metricType", m.metricType)
                                put("value", m.value)
                                if (m.secondaryValue != null) put("secondaryValue", m.secondaryValue)
                                put("unit", m.unit)
                                if (m.note != null) put("note", m.note)
                                put("source", m.source)
                                put("recordedAtMillis", m.recordedAtMillis)
                            }
                        )
                    }
                }
            )

            put(
                "nutritionLogs",
                JSONArray().apply {
                    bundle.nutritionLogs.forEach { n ->
                        put(
                            JSONObject().apply {
                                put("id", n.id)
                                put("title", n.title)
                                put("mealType", n.mealType)
                                put("calories", n.calories)
                                if (n.proteinGrams != null) put("proteinGrams", n.proteinGrams)
                                if (n.carbsGrams != null) put("carbsGrams", n.carbsGrams)
                                if (n.fatGrams != null) put("fatGrams", n.fatGrams)
                                if (n.fiberGrams != null) put("fiberGrams", n.fiberGrams)
                                if (n.servingSize != null) put("servingSize", n.servingSize)
                                if (n.waterMl != null) put("waterMl", n.waterMl)
                                if (n.note != null) put("note", n.note)
                                put("recordedAtMillis", n.recordedAtMillis)
                            }
                        )
                    }
                }
            )

            put(
                "activityLogs",
                JSONArray().apply {
                    bundle.activityLogs.forEach { a ->
                        put(
                            JSONObject().apply {
                                put("id", a.id)
                                put("title", a.title)
                                put("activityType", a.activityType)
                                put("durationMinutes", a.durationMinutes)
                                if (a.steps != null) put("steps", a.steps)
                                if (a.distanceKm != null) put("distanceKm", a.distanceKm)
                                if (a.caloriesBurned != null) put("caloriesBurned", a.caloriesBurned)
                                put("source", a.source)
                                if (a.note != null) put("note", a.note)
                                put("recordedAtMillis", a.recordedAtMillis)
                            }
                        )
                    }
                }
            )

            put(
                "devices",
                JSONArray().apply {
                    bundle.devices.forEach { d ->
                        put(
                            JSONObject().apply {
                                put("deviceId", d.deviceId)
                                put("manufacturer", d.manufacturer)
                                put("model", d.model)
                                put("osVersion", d.osVersion)
                                put("appVersion", d.appVersion)
                                put("deviceType", d.deviceType)
                                put("lastActiveAtMillis", d.lastActiveAtMillis)
                            }
                        )
                    }
                }
            )

            put(
                "aiMessages",
                JSONArray().apply {
                    bundle.aiMessages.forEach { msg ->
                        put(
                            JSONObject().apply {
                                put("id", msg.id)
                                put("role", msg.role)
                                put("content", msg.content)
                                put("createdAtMillis", msg.createdAtMillis)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    /**
     * Parses and strictly validates an imported LifeSync AI backup JSON file, binding every imported
     * record exclusively to [targetUserId] so imported files can never inject cross-account records.
     */
    fun parsePersonalDataJson(rawJson: String, targetUserId: String): Result<PersonalDataBundle> {
        return try {
            require(targetUserId.isNotBlank()) { "Target user ID is required." }
            require(rawJson.isNotBlank()) { "Backup file is empty." }
            require(rawJson.length <= MAX_IMPORT_CHARS) { "Backup file exceeds maximum supported size." }

            val root = JSONObject(rawJson)
            val appName = root.optString("app")
            require(appName == "LifeSync AI") { "Unsupported backup file format." }
            val schemaVersion = root.optInt("schemaVersion", 0)
            require(schemaVersion in 1..PersonalDataBundle.CURRENT_SCHEMA_VERSION) {
                "Unsupported backup schema version: $schemaVersion"
            }

            val settingsObj = root.optJSONObject("settings")
            val parsedSettings = settingsObj?.let { s ->
                val displayName = s.optString("displayName").trim().ifBlank { "LifeSync User" }.take(50)
                UserSettingsEntity(
                    userId = targetUserId,
                    displayName = displayName,
                    preferredLanguage = s.optString("preferredLanguage", "en").takeIf { it in setOf("en", "bn") } ?: "en",
                    themeMode = s.optString("themeMode", "LIGHT").takeIf { it in setOf("SYSTEM", "LIGHT", "DARK") } ?: "LIGHT",
                    unitSystem = s.optString("unitSystem", "METRIC").takeIf { it in setOf("METRIC", "IMPERIAL") } ?: "METRIC",
                    syncStatus = SyncStatus.PENDING,
                    updatedAtMillis = s.optLong("updatedAtMillis", System.currentTimeMillis()).coerceAtLeast(1L)
                )
            }

            val healthList = mutableListOf<HealthMetricEntity>()
            val healthArr = root.optJSONArray("healthMetrics") ?: JSONArray()
            for (i in 0 until healthArr.length()) {
                val o = healthArr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val value = o.optDouble("value", Double.NaN)
                if (id.isEmpty() || id.length > 128 || value.isNaN() || value <= 0.0 || value > 500.0) continue
                val metricType = HealthMetricType.fromRaw(o.optString("metricType"))
                val secondary = o.optDoubleOrNull("secondaryValue")?.takeIf { it > 0.0 && it <= 300.0 }
                healthList.add(
                    HealthMetricEntity(
                        id = id,
                        userId = targetUserId,
                        metricType = metricType.name,
                        value = value,
                        secondaryValue = secondary,
                        unit = o.optString("unit", metricType.unitLabel).take(20),
                        note = o.optStringOrNull("note")?.take(200),
                        source = DataSource.fromRaw(o.optString("source")).name,
                        syncStatus = SyncStatus.PENDING,
                        recordedAtMillis = safePastTimestamp(o.optLong("recordedAtMillis", System.currentTimeMillis()))
                    )
                )
            }

            val nutritionList = mutableListOf<NutritionLogEntity>()
            val nutritionArr = root.optJSONArray("nutritionLogs") ?: JSONArray()
            for (i in 0 until nutritionArr.length()) {
                val o = nutritionArr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val title = o.optString("title").trim().take(80)
                val calories = o.optDouble("calories", Double.NaN)
                if (id.isEmpty() || id.length > 128 || title.isEmpty() || calories.isNaN() || calories < 0.0 || calories > 20000.0) continue
                nutritionList.add(
                    NutritionLogEntity(
                        id = id,
                        userId = targetUserId,
                        title = title,
                        mealType = MealType.fromRaw(o.optString("mealType")).name,
                        calories = calories,
                        proteinGrams = o.optDoubleOrNull("proteinGrams")?.takeIf { it in 0.0..500.0 },
                        carbsGrams = o.optDoubleOrNull("carbsGrams")?.takeIf { it in 0.0..1000.0 },
                        fatGrams = o.optDoubleOrNull("fatGrams")?.takeIf { it in 0.0..500.0 },
                        fiberGrams = o.optDoubleOrNull("fiberGrams")?.takeIf { it in 0.0..500.0 },
                        servingSize = o.optStringOrNull("servingSize")?.take(120),
                        waterMl = o.optDoubleOrNull("waterMl")?.takeIf { it in 0.0..10000.0 },
                        note = o.optStringOrNull("note")?.take(200),
                        syncStatus = SyncStatus.PENDING,
                        recordedAtMillis = safePastTimestamp(o.optLong("recordedAtMillis", System.currentTimeMillis()))
                    )
                )
            }

            val activityList = mutableListOf<ActivityLogEntity>()
            val activityArr = root.optJSONArray("activityLogs") ?: JSONArray()
            for (i in 0 until activityArr.length()) {
                val o = activityArr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val title = o.optString("title").trim().take(80)
                val duration = o.optInt("durationMinutes", -1)
                if (id.isEmpty() || id.length > 128 || title.isEmpty() || duration !in 1..1440) continue
                activityList.add(
                    ActivityLogEntity(
                        id = id,
                        userId = targetUserId,
                        title = title,
                        activityType = ActivityType.fromRaw(o.optString("activityType")).name,
                        durationMinutes = duration,
                        steps = o.optIntOrNull("steps")?.takeIf { it in 0..200000 },
                        distanceKm = o.optDoubleOrNull("distanceKm")?.takeIf { it in 0.0..500.0 },
                        caloriesBurned = o.optDoubleOrNull("caloriesBurned")?.takeIf { it in 0.0..15000.0 },
                        source = DataSource.fromRaw(o.optString("source")).name,
                        note = o.optStringOrNull("note")?.take(200),
                        syncStatus = SyncStatus.PENDING,
                        recordedAtMillis = safePastTimestamp(o.optLong("recordedAtMillis", System.currentTimeMillis()))
                    )
                )
            }

            val aiList = mutableListOf<AiMessageEntity>()
            val aiArr = root.optJSONArray("aiMessages") ?: JSONArray()
            for (i in 0 until aiArr.length()) {
                val o = aiArr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val role = o.optString("role").trim()
                val content = o.optString("content").trim()
                if (id.isEmpty() || role !in setOf("user", "assistant") || content.isEmpty()) continue
                aiList.add(
                    AiMessageEntity(
                        id = id,
                        userId = targetUserId,
                        role = role,
                        content = content.take(8000),
                        createdAtMillis = safePastTimestamp(o.optLong("createdAtMillis", System.currentTimeMillis()))
                    )
                )
            }

            Result.success(
                PersonalDataBundle(
                    schemaVersion = schemaVersion,
                    exportedAtMillis = root.optLong("exportedAtMillis", 0L),
                    appVersion = root.optString("appVersion"),
                    deviceLabel = root.optString("deviceLabel"),
                    privatePhotosIncluded = false,
                    userSettings = parsedSettings,
                    healthMetrics = healthList,
                    nutritionLogs = nutritionList,
                    activityLogs = activityList,
                    aiMessages = aiList
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Exports personal records to RFC-4180 CSV with spreadsheet formula-injection neutralization.
     */
    fun buildPersonalDataCsv(bundle: PersonalDataBundle): String {
        val sb = StringBuilder()
        sb.appendLine("category,id,timestamp_ms,type,title_or_metric,primary_value,secondary_or_unit,steps_or_water,distance_km_or_calories,source,note")

        bundle.healthMetrics.forEach { m ->
            sb.appendLine(
                listOf(
                    "HEALTH",
                    m.id,
                    m.recordedAtMillis.toString(),
                    m.metricType,
                    m.metricType,
                    m.value.toString(),
                    m.secondaryValue?.toString().orEmpty(),
                    "",
                    m.unit,
                    m.source,
                    m.note.orEmpty()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        bundle.nutritionLogs.forEach { n ->
            sb.appendLine(
                listOf(
                    "NUTRITION",
                    n.id,
                    n.recordedAtMillis.toString(),
                    n.mealType,
                    n.title,
                    n.calories.toString(),
                    n.servingSize.orEmpty(),
                    n.waterMl?.toString().orEmpty(),
                    "P:${n.proteinGrams ?: ""}/C:${n.carbsGrams ?: ""}/F:${n.fatGrams ?: ""}/Fb:${n.fiberGrams ?: ""}",
                    "USER",
                    n.note.orEmpty()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        bundle.activityLogs.forEach { a ->
            sb.appendLine(
                listOf(
                    "ACTIVITY",
                    a.id,
                    a.recordedAtMillis.toString(),
                    a.activityType,
                    a.title,
                    a.durationMinutes.toString(),
                    "min",
                    a.steps?.toString().orEmpty(),
                    a.distanceKm?.toString().orEmpty(),
                    a.source,
                    a.note.orEmpty()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    fun csvEscape(raw: String): String {
        val trimmed = raw.replace("\r", " ").replace("\n", " ")
        val neutralized = if (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@', '\t')) {
            "'$trimmed"
        } else {
            trimmed
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun safePastTimestamp(millis: Long): Long {
        val now = System.currentTimeMillis()
        return if (millis in 1L..now) millis else now
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() } else null

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).trim().takeIf { it.isNotEmpty() } else null

    private const val MAX_IMPORT_CHARS = 15_000_000
}
