package com.example.data.admin

/**
 * Built-in modules across LifeSync AI that the verified Admin can enable or pause remotely.
 */
enum class AppModuleKey(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val descriptionEn: String,
    val descriptionBn: String
) {
    STUDY_HUB(
        key = "study_hub",
        labelEn = "SSC 2027 Study Hub",
        labelBn = "এসএসসি ২০২৭ স্টাডি হাব",
        descriptionEn = "Lessons, MCQ exams, mistakes, routine, and board analysis.",
        descriptionBn = "পাঠ, MCQ পরীক্ষা, ভুল ব্যাংক, রুটিন ও বোর্ড বিশ্লেষণ।"
    ),
    SLEEP_TRACKER(
        key = "sleep_tracker",
        labelEn = "Sleep Tracker & Stats",
        labelBn = "ঘুম ট্র্যাকার ও পরিসংখ্যান",
        descriptionEn = "Live sleep timer, bedtime logs, and sleep analytics.",
        descriptionBn = "লাইভ স্লিপ টাইমার, ঘুমের লগ ও পরিসংখ্যান।"
    ),
    STREAK_SYSTEM(
        key = "streak_system",
        labelEn = "Streaks & No-Fap Tracker",
        labelBn = "স্ট্রিক ও প্রাইভেট ট্র্যাকার",
        descriptionEn = "Daily wellness streaks and private focus streak card.",
        descriptionBn = "দৈনিক স্ট্রিক ও ব্যক্তিগত ফোকাস ট্র্যাকার।"
    ),
    NUTRITION(
        key = "nutrition",
        labelEn = "Nutrition & Food Scanner",
        labelBn = "পুষ্টি ও ফুড স্ক্যানার",
        descriptionEn = "Meals, hydration logging, and camera food scan.",
        descriptionBn = "খাবার, পানি লগিং ও ফুড স্ক্যানার।"
    ),
    ACTIVITY(
        key = "activity",
        labelEn = "Activity & Workouts",
        labelBn = "কার্যক্রম ও ব্যায়াম",
        descriptionEn = "Steps, workouts, duration, and distance tracking.",
        descriptionBn = "পদক্ষেপ, ব্যায়াম ও দূরত্ব ট্র্যাকিং।"
    ),
    AI_COACH(
        key = "ai_coach",
        labelEn = "AI Wellness Coach",
        labelBn = "এআই ওয়েলনেস কোচ",
        descriptionEn = "Guided wellness Q&A grounded in your records.",
        descriptionBn = "আপনার রেকর্ডের ভিত্তিতে স্বাস্থ্য পরামর্শ।"
    ),
    BACKUP_RECOVERY(
        key = "backup_recovery",
        labelEn = "Cloud Backup & Recovery",
        labelBn = "ক্লাউড ব্যাকআপ ও রিকভারি",
        descriptionEn = "Manual/auto backups, restore, migration, and export.",
        descriptionBn = "ব্যাকআপ, রিস্টোর, ডিভাইস মাইগ্রেশন ও এক্সপোর্ট।"
    ),
    WEAR_SYNC(
        key = "wear_sync",
        labelEn = "Wear OS Watch Sync",
        labelBn = "ওয়্যার ওএস ওয়াচ সিঙ্ক",
        descriptionEn = "Companion watch status and settings sync.",
        descriptionBn = "কম্প্যানিয়ন ওয়াচ স্ট্যাটাস ও সেটিংস সিঙ্ক।"
    );

    fun label(isBangla: Boolean): String = if (isBangla) labelBn else labelEn
    fun description(isBangla: Boolean): String = if (isBangla) descriptionBn else descriptionEn

    companion object {
        fun fromKey(key: String): AppModuleKey? = entries.firstOrNull { it.key == key }
    }
}

enum class AnnouncementPriority {
    INFO,
    UPDATE,
    ALERT
}

data class AppAnnouncement(
    val enabled: Boolean = false,
    val priority: AnnouncementPriority = AnnouncementPriority.INFO,
    val titleEn: String = "",
    val titleBn: String = "",
    val messageEn: String = "",
    val messageBn: String = ""
) {
    fun displayTitle(isBangla: Boolean): String =
        if (isBangla) titleBn.ifBlank { titleEn } else titleEn.ifBlank { titleBn }

    fun displayMessage(isBangla: Boolean): String =
        if (isBangla) messageBn.ifBlank { messageEn } else messageEn.ifBlank { messageBn }

    fun isVisible(): Boolean = enabled && (titleEn.isNotBlank() || messageEn.isNotBlank())
}

data class AppReleaseConfig(
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val releaseNoteEn: String = "",
    val releaseNoteBn: String = "",
    val promptUpdate: Boolean = false
) {
    fun displayNote(isBangla: Boolean): String =
        if (isBangla) releaseNoteBn.ifBlank { releaseNoteEn } else releaseNoteEn.ifBlank { releaseNoteBn }
}

/**
 * Extensible feature flag entry so new app features can be registered, toggled, and labeled
 * directly from the Admin Panel without changing security rules or rebuilding the database schema.
 */
data class CustomFeatureFlag(
    val key: String,
    val labelEn: String,
    val labelBn: String = "",
    val description: String = "",
    val enabled: Boolean = false,
    val badge: String = "NEW"
) {
    fun displayLabel(isBangla: Boolean): String =
        if (isBangla) labelBn.ifBlank { labelEn } else labelEn.ifBlank { labelBn }

    companion object {
        val ALLOWED_BADGES = listOf("NEW", "BETA", "SOON", "LIVE")

        fun sanitizeKey(raw: String): String =
            raw.trim()
                .lowercase()
                .replace(Regex("[^a-z0-9_]+"), "_")
                .trim('_')
                .take(40)
    }
}

data class AppAdminConfigState(
    val maintenanceMode: Boolean = false,
    val maintenanceTitleEn: String = "Scheduled Maintenance",
    val maintenanceTitleBn: String = "রক্ষণাবেক্ষণ চলছে",
    val maintenanceMessageEn: String = "LifeSync AI is being updated with new features. Please check back shortly.",
    val maintenanceMessageBn: String = "নতুন ফিচার যুক্ত করার জন্য লাইফসিঙ্ক এআই আপডেট হচ্ছে। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।",
    val disabledModules: Set<String> = emptySet(),
    val announcement: AppAnnouncement = AppAnnouncement(),
    val release: AppReleaseConfig = AppReleaseConfig(),
    val customFeatureFlags: List<CustomFeatureFlag> = emptyList(),
    val updatedAtMillis: Long = 0L
) {
    fun isModuleEnabled(module: AppModuleKey): Boolean = !disabledModules.contains(module.key)

    fun isCustomFeatureEnabled(key: String, default: Boolean = false): Boolean {
        val normalized = CustomFeatureFlag.sanitizeKey(key)
        return customFeatureFlags.firstOrNull { it.key == normalized }?.enabled ?: default
    }

    fun activeBuiltInModuleCount(): Int =
        AppModuleKey.entries.count { isModuleEnabled(it) }

    fun hasUpdateAvailable(currentVersionCode: Int): Boolean =
        release.promptUpdate && release.latestVersionCode > currentVersionCode

    fun displayMaintenanceTitle(isBangla: Boolean): String =
        if (isBangla) maintenanceTitleBn.ifBlank { maintenanceTitleEn } else maintenanceTitleEn

    fun displayMaintenanceMessage(isBangla: Boolean): String =
        if (isBangla) maintenanceMessageBn.ifBlank { maintenanceMessageEn } else maintenanceMessageEn

    fun announcementFingerprint(): String =
        "${announcement.priority.name}|${announcement.titleEn}|${announcement.messageEn}"
}
