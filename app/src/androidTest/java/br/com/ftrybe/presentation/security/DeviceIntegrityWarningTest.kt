package br.com.ftrybe.presentation.security

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.presentation.components.TestTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceIntegrityWarningTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun hidden_whenNotVisible() {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) { DeviceIntegrityWarning(visible = false, onDismiss = {}) }
        }

        composeTestRule.onNodeWithTag(TestTags.SECURITY_WARNING).assertDoesNotExist()
    }

    @Test
    fun visible_showsDialog_andConfirmDismisses() {
        var dismissals = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                DeviceIntegrityWarning(visible = true, onDismiss = { dismissals++ })
            }
        }

        composeTestRule.onNodeWithTag(TestTags.SECURITY_WARNING).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.SECURITY_WARNING_CONFIRM).performClick()

        assertEquals(1, dismissals)
    }
}
