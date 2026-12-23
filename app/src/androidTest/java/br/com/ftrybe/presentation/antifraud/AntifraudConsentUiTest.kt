package br.com.ftrybe.presentation.antifraud

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.presentation.components.TestTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AntifraudConsentUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun prompt_hidden_whenNotVisible() {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                AntifraudConsentPrompt(visible = false, onAccept = {}, onDecline = {})
            }
        }

        composeTestRule.onNodeWithTag(TestTags.ANTIFRAUD_CONSENT_PROMPT).assertDoesNotExist()
    }

    @Test
    fun prompt_acceptAndDeclineReportTheDecision() {
        var accepted = 0
        var declined = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                AntifraudConsentPrompt(visible = true, onAccept = { accepted++ }, onDecline = { declined++ })
            }
        }

        composeTestRule.onNodeWithTag(TestTags.ANTIFRAUD_CONSENT_PROMPT).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.ANTIFRAUD_CONSENT_ACCEPT).performClick()
        composeTestRule.onNodeWithTag(TestTags.ANTIFRAUD_CONSENT_DECLINE).performClick()

        assertEquals(1, accepted)
        assertEquals(1, declined)
    }

    @Test
    fun setting_hidden_untilConsentIsLoaded() {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                AntifraudConsentSetting(status = null, onGrant = {}, onRevoke = {})
            }
        }

        composeTestRule.onNodeWithTag(TestTags.ANTIFRAUD_CONSENT_SETTING).assertDoesNotExist()
    }

    @Test
    fun setting_whenGranted_offersRevocation() {
        var revoked = 0
        var granted = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                AntifraudConsentSetting(
                    status = ConsentStatus.GRANTED,
                    onGrant = { granted++ },
                    onRevoke = { revoked++ },
                )
            }
        }

        composeTestRule.onNodeWithTag(TestTags.ANTIFRAUD_CONSENT_TOGGLE).performClick()

        assertEquals(1, revoked)
        assertEquals(0, granted)
    }

    @Test
    fun setting_whenDenied_offersGrant() {
        var revoked = 0
        var granted = 0
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) {
                AntifraudConsentSetting(
                    status = ConsentStatus.DENIED,
                    onGrant = { granted++ },
                    onRevoke = { revoked++ },
                )
            }
        }

        composeTestRule.onNodeWithTag(TestTags.ANTIFRAUD_CONSENT_TOGGLE).performClick()

        assertEquals(1, granted)
        assertEquals(0, revoked)
    }
}
