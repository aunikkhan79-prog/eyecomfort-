package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppModeRuleEntity
import com.example.data.EyeComfortRepository
import com.example.data.EyeMode
import com.example.data.ScheduleType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name and offline bengali strings load properly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Eye Comfort", context.getString(R.string.app_name))
        assertEquals("আই কমফোর্ট", context.getString(R.string.app_name_bn))
        assertTrue(context.getString(R.string.medical_disclaimer_body).contains("প্রতিরোধ করে না"))
    }

    @Test
    fun `repository saves modes, rules, and emergency off resets everything`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = EyeComfortRepository(context)

        // Apply night mode preset
        repo.applyModePreset(EyeMode.NIGHT, turnOnMaster = true)
        repo.updateSettings {
            it.copy(
                scheduleType = ScheduleType.SUNSET_TO_SUNRISE,
                reminder2020Enabled = true,
                reminderWaterEnabled = true,
                usageLimitEnabled = true,
                perAppAutoModeEnabled = true,
            )
        }

        val reloaded = EyeComfortRepository(context).settings.value
        assertTrue(reloaded.masterEnabled)
        assertEquals(EyeMode.NIGHT, reloaded.activeMode)
        assertTrue(reloaded.reminder2020Enabled)

        // Room per-app rule CRUD
        val rule = AppModeRuleEntity(packageName = "com.example.reader", appLabel = "বই পড়া", modeId = EyeMode.READING.id)
        repo.upsertAppRule(rule)
        val rulesAfterInsert = repo.appRules.first()
        assertTrue(rulesAfterInsert.any { it.packageName == "com.example.reader" })
        repo.deleteAppRule("com.example.reader")

        // Emergency turn everything off
        val afterEmergency = repo.emergencyTurnEverythingOff()
        assertFalse(afterEmergency.masterEnabled)
        assertFalse(afterEmergency.extraDimEnabled)
        assertFalse(afterEmergency.blueFilterEnabled)
        assertFalse(afterEmergency.reminder2020Enabled)
        assertFalse(afterEmergency.reminderWaterEnabled)
        assertFalse(afterEmergency.usageLimitEnabled)
        assertFalse(afterEmergency.perAppAutoModeEnabled)
        assertEquals(ScheduleType.OFF, afterEmergency.scheduleType)
    }

    @Test
    fun `user can navigate tabs, select mode, open relax break, and trigger emergency off`() {
        composeTestRule.waitForIdle()

        // Verify Control tab master switch and emergency button
        composeTestRule.onNodeWithTag("master_toggle_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_emergency_off_button").assertIsDisplayed()

        // Switch to Modes tab & tap Night mode
        composeTestRule.onNodeWithTag("nav_tab_modes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mode_card_night").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Switch to Eye Care tab & open Relax Break screen
        composeTestRule.onNodeWithTag("nav_tab_eye_care").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("start_relax_break_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("relax_back_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Switch to Reports tab
        composeTestRule.onNodeWithTag("nav_tab_reports").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reports_screen_list").assertIsDisplayed()

        // Trigger emergency off from top bar and confirm state resets
        composeTestRule.onNodeWithTag("topbar_emergency_off_button").performClick()
        composeTestRule.waitForIdle()
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(EyeComfortRepository(context).settings.value.masterEnabled)
    }
}
