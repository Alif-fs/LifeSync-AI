package com.example.data.admin

import android.content.Context
import com.example.data.study.SscAdminConfig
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
 * Manages whole-app remote configuration (module toggles, maintenance mode, announcements,
 * APK release prompts, and extensible future feature flags) with local caching and
 * Firestore security-rule enforcement for verified Admin writes.
 */
class AppAdminConfigRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val firestore by lazy { Firebase.firestore }

    private val _config = MutableStateFlow(loadLocalConfig())
    val config: StateFlow<AppAdminConfigState> = _config.asStateFlow()

    suspend fun pullFromCloudIfSignedIn(): Result<AppAdminConfigState> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Sign in required to sync app config."))
        return runCatching {
            val snap = firestore.collection(COLLECTION_CONFIG)
                .document(DOC_GLOBAL)
                .get()
                .await()
            user.uid // confirm active auth session
            val data = snap.data
            if (data != null) {
                val parsed = parseFirestoreConfig(data)
                persistLocal(parsed)
                parsed
            } else {
                _config.value
            }
        }
    }

    suspend fun saveConfig(
        next: AppAdminConfigState,
        isOnline: Boolean
    ): Result<Boolean> {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(SecurityException("Sign in as Admin required."))
        if (!SscAdminConfig.isAuthorizedAdmin(false, user.email, user.isEmailVerified)) {
            return Result.failure(SecurityException("Only the verified Admin account can update app settings."))
        }

        val clean = sanitizeConfig(next)
        persistLocal(clean)

        if (!isOnline) return Result.success(false)

        return runCatching {
            val payload = hashMapOf<String, Any>(
                "maintenanceMode" to clean.maintenanceMode,
                "maintenanceTitleEn" to clean.maintenanceTitleEn,
                "maintenanceTitleBn" to clean.maintenanceTitleBn,
                "maintenanceMessageEn" to clean.maintenanceMessageEn,
                "maintenanceMessageBn" to clean.maintenanceMessageBn,
                "disabledModules" to clean.disabledModules.toList().sorted(),
                "announcementEnabled" to clean.announcement.enabled,
                "announcementPriority" to clean.announcement.priority.name,
                "announcementTitleEn" to clean.announcement.titleEn,
                "announcementTitleBn" to clean.announcement.titleBn,
                "announcementMessageEn" to clean.announcement.messageEn,
                "announcementMessageBn" to clean.announcement.messageBn,
                "latestVersionCode" to clean.release.latestVersionCode,
                "latestVersionName" to clean.release.latestVersionName,
                "releaseNoteEn" to clean.release.releaseNoteEn,
                "releaseNoteBn" to clean.release.releaseNoteBn,
                "promptUpdate" to clean.release.promptUpdate,
                "customFlagsJson" to encodeCustomFlagsJson(clean.customFeatureFlags),
                "updatedBy" to user.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection(COLLECTION_CONFIG)
                .document(DOC_GLOBAL)
                .set(payload)
                .await()
            true
        }
    }

    private fun persistLocal(state: AppAdminConfigState) {
        val obj = JSONObject().apply {
            put("maintenanceMode", state.maintenanceMode)
            put("maintenanceTitleEn", state.maintenanceTitleEn)
            put("maintenanceTitleBn", state.maintenanceTitleBn)
            put("maintenanceMessageEn", state.maintenanceMessageEn)
            put("maintenanceMessageBn", state.maintenanceMessageBn)
            put("disabledModules", JSONArray(state.disabledModules.toList().sorted()))
            put("announcementEnabled", state.announcement.enabled)
            put("announcementPriority", state.announcement.priority.name)
            put("announcementTitleEn", state.announcement.titleEn)
            put("announcementTitleBn", state.announcement.titleBn)
            put("announcementMessageEn", state.announcement.messageEn)
            put("announcementMessageBn", state.announcement.messageBn)
            put("latestVersionCode", state.release.latestVersionCode)
            put("latestVersionName", state.release.latestVersionName)
            put("releaseNoteEn", state.release.releaseNoteEn)
            put("releaseNoteBn", state.release.releaseNoteBn)
            put("promptUpdate", state.release.promptUpdate)
            put("customFlagsJson", encodeCustomFlagsJson(state.customFeatureFlags))
            put("updatedAtMillis", state.updatedAtMillis)
        }
        prefs.edit().putString(KEY_CONFIG_JSON, obj.toString()).apply()
        _config.value = state
    }

    private fun loadLocalConfig(): AppAdminConfigState {
        val raw = prefs.getString(KEY_CONFIG_JSON, null) ?: return AppAdminConfigState()
        return runCatching {
            val obj = JSONObject(raw)
            val disabledArr = obj.optJSONArray("disabledModules")
            val disabledSet = buildSet {
                if (disabledArr != null) {
                    for (i in 0 until disabledArr.length()) {
                        val key = disabledArr.optString(i)
                        if (AppModuleKey.fromKey(key) != null) add(key)
                    }
                }
            }
            AppAdminConfigState(
                maintenanceMode = obj.optBoolean("maintenanceMode", false),
                maintenanceTitleEn = obj.optString("maintenanceTitleEn", "Scheduled Maintenance"),
                maintenanceTitleBn = obj.optString("maintenanceTitleBn", "রক্ষণাবেক্ষণ চলছে"),
                maintenanceMessageEn = obj.optString(
                    "maintenanceMessageEn",
                    "LifeSync AI is being updated with new features. Please check back shortly."
                ),
                maintenanceMessageBn = obj.optString(
                    "maintenanceMessageBn",
                    "নতুন ফিচার যুক্ত করার জন্য লাইফসিঙ্ক এআই আপডেট হচ্ছে। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
                ),
                disabledModules = disabledSet,
                announcement = AppAnnouncement(
                    enabled = obj.optBoolean("announcementEnabled", false),
                    priority = AnnouncementPriority.entries.firstOrNull {
                        it.name == obj.optString("announcementPriority")
                    } ?: AnnouncementPriority.INFO,
                    titleEn = obj.optString("announcementTitleEn"),
                    titleBn = obj.optString("announcementTitleBn"),
                    messageEn = obj.optString("announcementMessageEn"),
                    messageBn = obj.optString("announcementMessageBn")
                ),
                release = AppReleaseConfig(
                    latestVersionCode = obj.optInt("latestVersionCode", 1).coerceIn(1, 9999),
                    latestVersionName = obj.optString("latestVersionName", "1.0").ifBlank { "1.0" },
                    releaseNoteEn = obj.optString("releaseNoteEn"),
                    releaseNoteBn = obj.optString("releaseNoteBn"),
                    promptUpdate = obj.optBoolean("promptUpdate", false)
                ),
                customFeatureFlags = decodeCustomFlagsJson(obj.optString("customFlagsJson", "[]")),
                updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
            )
        }.getOrDefault(AppAdminConfigState())
    }

    private fun parseFirestoreConfig(data: Map<String, Any>): AppAdminConfigState {
        val validModuleKeys = AppModuleKey.entries.map { it.key }.toSet()
        val disabledSet = (data["disabledModules"] as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf { k -> k in validModuleKeys } }
            ?.toSet()
            .orEmpty()
        val tsMillis = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
        return sanitizeConfig(
            AppAdminConfigState(
                maintenanceMode = data["maintenanceMode"] as? Boolean ?: false,
                maintenanceTitleEn = (data["maintenanceTitleEn"] as? String).orEmpty().ifBlank { "Scheduled Maintenance" },
                maintenanceTitleBn = (data["maintenanceTitleBn"] as? String).orEmpty().ifBlank { "রক্ষণাবেক্ষণ চলছে" },
                maintenanceMessageEn = (data["maintenanceMessageEn"] as? String).orEmpty(),
                maintenanceMessageBn = (data["maintenanceMessageBn"] as? String).orEmpty(),
                disabledModules = disabledSet,
                announcement = AppAnnouncement(
                    enabled = data["announcementEnabled"] as? Boolean ?: false,
                    priority = AnnouncementPriority.entries.firstOrNull {
                        it.name == data["announcementPriority"] as? String
                    } ?: AnnouncementPriority.INFO,
                    titleEn = (data["announcementTitleEn"] as? String).orEmpty(),
                    titleBn = (data["announcementTitleBn"] as? String).orEmpty(),
                    messageEn = (data["announcementMessageEn"] as? String).orEmpty(),
                    messageBn = (data["announcementMessageBn"] as? String).orEmpty()
                ),
                release = AppReleaseConfig(
                    latestVersionCode = ((data["latestVersionCode"] as? Number)?.toInt() ?: 1).coerceIn(1, 9999),
                    latestVersionName = (data["latestVersionName"] as? String).orEmpty().ifBlank { "1.0" },
                    releaseNoteEn = (data["releaseNoteEn"] as? String).orEmpty(),
                    releaseNoteBn = (data["releaseNoteBn"] as? String).orEmpty(),
                    promptUpdate = data["promptUpdate"] as? Boolean ?: false
                ),
                customFeatureFlags = decodeCustomFlagsJson((data["customFlagsJson"] as? String).orEmpty()),
                updatedAtMillis = tsMillis
            )
        )
    }

    companion object {
        const val COLLECTION_CONFIG = "app_admin_config"
        const val DOC_GLOBAL = "global"
        private const val PREFS_NAME = "app_admin_config_prefs"
        private const val KEY_CONFIG_JSON = "global_config_json"
        const val MAX_CUSTOM_FLAGS = 40
        const val MAX_FLAGS_JSON_LENGTH = 8000

        fun sanitizeConfig(raw: AppAdminConfigState): AppAdminConfigState {
            val validKeys = AppModuleKey.entries.map { it.key }.toSet()
            val cleanFlags = raw.customFeatureFlags
                .mapNotNull { flag ->
                    val k = CustomFeatureFlag.sanitizeKey(flag.key)
                    if (k.isBlank() || flag.labelEn.isBlank()) null
                    else flag.copy(
                        key = k,
                        labelEn = flag.labelEn.trim().take(48),
                        labelBn = flag.labelBn.trim().take(60),
                        description = flag.description.trim().take(160),
                        badge = flag.badge.trim().uppercase().takeIf { it in CustomFeatureFlag.ALLOWED_BADGES } ?: "NEW"
                    )
                }
                .distinctBy { it.key }
                .take(MAX_CUSTOM_FLAGS)

            val titleEn = raw.announcement.titleEn.trim().take(100)
            val titleBn = raw.announcement.titleBn.trim().take(120)
            val msgEn = raw.announcement.messageEn.trim().take(400)
            val msgBn = raw.announcement.messageBn.trim().take(500)

            return AppAdminConfigState(
                maintenanceMode = raw.maintenanceMode,
                maintenanceTitleEn = raw.maintenanceTitleEn.trim().ifBlank { "Scheduled Maintenance" }.take(80),
                maintenanceTitleBn = raw.maintenanceTitleBn.trim().ifBlank { "রক্ষণাবেক্ষণ চলছে" }.take(100),
                maintenanceMessageEn = raw.maintenanceMessageEn.trim().take(320),
                maintenanceMessageBn = raw.maintenanceMessageBn.trim().take(420),
                disabledModules = raw.disabledModules.filter { it in validKeys }.toSet(),
                announcement = AppAnnouncement(
                    enabled = raw.announcement.enabled,
                    priority = raw.announcement.priority,
                    titleEn = titleEn,
                    titleBn = titleBn,
                    messageEn = msgEn,
                    messageBn = msgBn
                ),
                release = AppReleaseConfig(
                    latestVersionCode = raw.release.latestVersionCode.coerceIn(1, 9999),
                    latestVersionName = raw.release.latestVersionName.trim().ifBlank { "1.0" }.take(24),
                    releaseNoteEn = raw.release.releaseNoteEn.trim().take(400),
                    releaseNoteBn = raw.release.releaseNoteBn.trim().take(500),
                    promptUpdate = raw.release.promptUpdate
                ),
                customFeatureFlags = cleanFlags,
                updatedAtMillis = System.currentTimeMillis()
            )
        }

        fun encodeCustomFlagsJson(flags: List<CustomFeatureFlag>): String {
            val arr = JSONArray()
            flags.take(MAX_CUSTOM_FLAGS).forEach { flag ->
                val obj = JSONObject().apply {
                    put("key", CustomFeatureFlag.sanitizeKey(flag.key))
                    put("labelEn", flag.labelEn.trim().take(48))
                    put("labelBn", flag.labelBn.trim().take(60))
                    put("description", flag.description.trim().take(160))
                    put("enabled", flag.enabled)
                    put("badge", flag.badge.takeIf { it in CustomFeatureFlag.ALLOWED_BADGES } ?: "NEW")
                }
                val candidate = JSONArray(arr.toString()).put(obj).toString()
                if (candidate.length <= MAX_FLAGS_JSON_LENGTH) {
                    arr.put(obj)
                }
            }
            return arr.toString().take(MAX_FLAGS_JSON_LENGTH)
        }

        fun decodeCustomFlagsJson(raw: String): List<CustomFeatureFlag> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { idx ->
                    val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val key = CustomFeatureFlag.sanitizeKey(obj.optString("key"))
                    val labelEn = obj.optString("labelEn").trim()
                    if (key.isBlank() || labelEn.isBlank()) return@mapNotNull null
                    val badge = obj.optString("badge", "NEW").uppercase()
                    CustomFeatureFlag(
                        key = key,
                        labelEn = labelEn.take(48),
                        labelBn = obj.optString("labelBn").trim().take(60),
                        description = obj.optString("description").trim().take(160),
                        enabled = obj.optBoolean("enabled", false),
                        badge = badge.takeIf { it in CustomFeatureFlag.ALLOWED_BADGES } ?: "NEW"
                    )
                }.distinctBy { it.key }.take(MAX_CUSTOM_FLAGS)
            }.getOrDefault(emptyList())
        }
    }
}
