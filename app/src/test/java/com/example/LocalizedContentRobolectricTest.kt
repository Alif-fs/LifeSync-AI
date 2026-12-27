package com.example

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.core.auth.findActivity
import com.example.core.preferences.AppLanguage
import com.example.data.healthconnect.HealthConnectGateway
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalizedContentRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `LocalizedContent preserves activity owners and supports rememberLauncherForActivityResult`() {
        val languageState = mutableStateOf(AppLanguage.ENGLISH)
        var capturedRegistryOwner: Any? = null
        var capturedBackOwner: Any? = null
        var capturedActivity: Any? = null
        var capturedHomeLabel: String? = null
        var capturedContextHomeLabel: String? = null
        var launcherCreated = false

        composeRule.setContent {
            LocalizedContent(language = languageState.value) {
                capturedRegistryOwner = LocalActivityResultRegistryOwner.current
                capturedBackOwner = LocalOnBackPressedDispatcherOwner.current
                capturedActivity = LocalContext.current.findActivity()
                capturedHomeLabel = stringResource(R.string.nav_home)
                capturedContextHomeLabel = LocalContext.current.getString(R.string.nav_home)
                rememberLauncherForActivityResult(
                    contract = HealthConnectGateway.createRequestPermissionContract()
                ) {}
                launcherCreated = true
                BackHandler(enabled = false) {}
            }
        }

        composeRule.waitForIdle()
        assertNotNull("ActivityResultRegistryOwner must be preserved", capturedRegistryOwner)
        assertSame(composeRule.activity, capturedRegistryOwner)
        assertNotNull("OnBackPressedDispatcherOwner must be preserved", capturedBackOwner)
        assertSame(composeRule.activity, capturedBackOwner)
        assertSame(composeRule.activity, capturedActivity)
        assertEquals(true, launcherCreated)
        assertEquals("Home", capturedContextHomeLabel)
        assertEquals("Home", capturedHomeLabel)

        languageState.value = AppLanguage.BENGALI
        composeRule.waitForIdle()
        assertSame(composeRule.activity, capturedRegistryOwner)
        assertSame(composeRule.activity, capturedBackOwner)
        assertSame(composeRule.activity, capturedActivity)
        assertEquals("হোম", capturedContextHomeLabel)
        assertEquals("হোম", capturedHomeLabel)
    }
}
