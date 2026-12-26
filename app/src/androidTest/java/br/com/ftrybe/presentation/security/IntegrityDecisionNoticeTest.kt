package br.com.ftrybe.presentation.security

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.presentation.components.TestTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IntegrityDecisionNoticeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun hidden_whenTheServerAllows() {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) { IntegrityDecisionNotice(IntegrityDecision.ALLOW, onDismiss = {}) }
        }

        composeTestRule.onNodeWithTag(TestTags.INTEGRITY_NOTICE).assertDoesNotExist()
    }

    @Test
    fun block_showsDialog_andConfirmDismisses() {
        var dismissals = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                IntegrityDecisionNotice(IntegrityDecision.BLOCK, onDismiss = { dismissals++ })
            }
        }

        composeTestRule.onNodeWithTag(TestTags.INTEGRITY_NOTICE).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.INTEGRITY_NOTICE_CONFIRM).performClick()

        assertEquals(1, dismissals)
    }
}
