package com.example

import com.example.data.admin.AnnouncementPriority
import com.example.data.admin.AppAdminConfigRepository
import com.example.data.admin.AppAdminConfigState
import com.example.data.admin.AppAnnouncement
import com.example.data.admin.AppModuleKey
import com.example.data.admin.AppReleaseConfig
import com.example.data.admin.CustomFeatureFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppAdminConfigTest {

    @Test
    fun defaultConfigEnablesAllBuiltInModulesAndNoMaintenance() {
        val state = AppAdminConfigState()
        assertFalse(state.maintenanceMode)
        assertEquals(AppModuleKey.entries.size, state.activeBuiltInModuleCount())
        AppModuleKey.entries.forEach { module ->
            assertTrue("Expected ${module.key} enabled by default", state.isModuleEnabled(module))
        }
        assertFalse(state.hasUpdateAvailable(currentVersionCode = 1))
        assertFalse(state.announcement.isVisible())
    }

    @Test
    fun moduleToggleAndUpdatePromptLogicWorkAccurately() {
        val state = AppAdminConfigState(
            disabledModules = setOf(AppModuleKey.AI_COACH.key, AppModuleKey.WEAR_SYNC.key),
            release = AppReleaseConfig(
                latestVersionCode = 3,
                latestVersionName = "1.2",
                releaseNoteEn = "Added new modules.",
                promptUpdate = true
            ),
            announcement = AppAnnouncement(
                enabled = true,
                priority = AnnouncementPriority.UPDATE,
                titleEn = "Big Update",
                messageEn = "Check out the new SSC 2027 tools."
            )
        )
        assertFalse(state.isModuleEnabled(AppModuleKey.AI_COACH))
        assertFalse(state.isModuleEnabled(AppModuleKey.WEAR_SYNC))
        assertTrue(state.isModuleEnabled(AppModuleKey.STUDY_HUB))
        assertEquals(AppModuleKey.entries.size - 2, state.activeBuiltInModuleCount())
        assertTrue(state.hasUpdateAvailable(currentVersionCode = 1))
        assertFalse(state.hasUpdateAvailable(currentVersionCode = 3))
        assertTrue(state.announcement.isVisible())
    }

    @Test
    fun customFlagsSanitizeKeysDeduplicateAndRoundTripJson() {
        val dirtyState = AppAdminConfigState(
            disabledModules = setOf(AppModuleKey.NUTRITION.key, "invalid_unknown_module"),
            release = AppReleaseConfig(latestVersionCode = 999999, latestVersionName = "9.9"),
            customFeatureFlags = listOf(
                CustomFeatureFlag(
                    key = "  PDF Export! ",
                    labelEn = "PDF Export",
                    labelBn = "পিডিএফ এক্সপোর্ট",
                    description = "Export reports as PDF.",
                    enabled = true,
                    badge = "invalid_badge"
                ),
                CustomFeatureFlag(
                    key = "pdf_export",
                    labelEn = "Duplicate Key Should Drop",
                    enabled = false
                ),
                CustomFeatureFlag(
                    key = "   ",
                    labelEn = "Blank Key Drops",
                    enabled = true
                )
            )
        )
        val clean = AppAdminConfigRepository.sanitizeConfig(dirtyState)
        assertEquals(setOf(AppModuleKey.NUTRITION.key), clean.disabledModules)
        assertEquals(9999, clean.release.latestVersionCode)
        assertEquals(1, clean.customFeatureFlags.size)
        assertEquals("pdf_export", clean.customFeatureFlags.first().key)
        assertEquals("NEW", clean.customFeatureFlags.first().badge)
        assertTrue(clean.isCustomFeatureEnabled("PDF Export!"))
        assertFalse(clean.isCustomFeatureEnabled("nonexistent_flag"))

        val json = AppAdminConfigRepository.encodeCustomFlagsJson(clean.customFeatureFlags)
        val decoded = AppAdminConfigRepository.decodeCustomFlagsJson(json)
        assertEquals(1, decoded.size)
        assertEquals("pdf_export", decoded.first().key)
        assertEquals("PDF Export", decoded.first().labelEn)
        assertTrue(decoded.first().enabled)
    }
}
