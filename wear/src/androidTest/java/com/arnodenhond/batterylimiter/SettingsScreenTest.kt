package com.arnodenhond.batterylimiter

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.arnodenhond.batterylimiter.shared.Thresholds
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun blockedShowsRecoveryAndNeverEditsThresholds() {
        var opened = 0
        compose.setContent {
            SettingsScreen(Thresholds(), true, null, { error("Unexpected edit") },
                { error("Unexpected edit") }) { opened++ }
        }
        compose.onNodeWithText("Notifications are blocked", substring = true).assertExists()
        compose.onNodeWithText("Notification settings").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }

    @Test fun pickerGroupsExposeValuesAndChangeFocus() {
        var value = 66
        compose.setContent {
            SettingsScreen(Thresholds(), false, null, {}, { value = it }) {}
        }
        compose.onNodeWithContentDescription("Minimum, 33%").assertExists()
        compose.onNodeWithContentDescription("Maximum, 66%").performClick()
        compose.onNodeWithContentDescription("Maximum, 66%").performScrollToIndex(49)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Maximum, 100%").assertExists()
        compose.runOnIdle { assertEquals(100, value) }
    }
}
