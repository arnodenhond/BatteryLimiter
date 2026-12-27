package com.arnodenhond.batterylimiter

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.arnodenhond.batterylimiter.shared.Thresholds
import org.junit.Assert.assertEquals
import androidx.compose.ui.semantics.SemanticsActions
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

    @Test fun accessibilityActionsUseWholePercentSteps() {
        val edits = mutableListOf<Int>()
        compose.setContent {
            SettingsScreen(Thresholds(), false, null, { edits.add(it) }, { edits.add(it) }) {}
        }
        compose.onNodeWithText("Notification settings").assertDoesNotExist()
        compose.onNodeWithContentDescription("Minimum").performSemanticsAction(SemanticsActions.SetProgress) { check(it(0f)) }
        compose.onNodeWithContentDescription("Maximum").performSemanticsAction(SemanticsActions.SetProgress) { check(it(100f)) }
        compose.onNodeWithText("0%").assertExists()
        compose.onNodeWithText("100%").assertExists()
        compose.runOnIdle { assertEquals(listOf(0, 100), edits) }
    }
}
