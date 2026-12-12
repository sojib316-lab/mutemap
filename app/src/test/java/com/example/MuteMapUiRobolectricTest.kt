package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MuteMapUiRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `dashboard empty state navigates to add place and saves location`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("dashboard_add_first_place_button"))
        composeRule.onNodeWithTag("dashboard_add_first_place_button")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        // Fill in name and save
        composeRule.onNodeWithTag("location_name_input").performTextInput("Masjid Al-Noor")
        composeRule.onNodeWithTag("add_edit_list")
            .performScrollToNode(hasTestTag("save_location_button"))
        composeRule.onNodeWithTag("save_location_button").performClick()

        // Wait for async Room save & navigation back to Dashboard
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_places").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_places").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Masjid Al-Noor").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Masjid Al-Noor").assertIsDisplayed()
    }

    @Test
    fun `settings screen switches between dark and light themes`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("theme_chip_dark"))
        composeRule.onNodeWithTag("theme_chip_dark").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("theme_chip_light"))
        composeRule.onNodeWithTag("theme_chip_light").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("settings_privacy_row"))
        composeRule.onNodeWithTag("settings_privacy_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("100% On-Device Privacy").assertIsDisplayed()
    }
}
