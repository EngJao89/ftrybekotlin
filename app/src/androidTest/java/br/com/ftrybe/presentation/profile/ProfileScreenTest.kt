package br.com.ftrybe.presentation.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.testing.TestData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun show(state: ProfileUiState, onEvent: (ProfileUiEvent) -> Unit = {}) {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) { ProfileScreen(state = state, onEvent = onEvent) }
        }
    }

    @Test
    fun loading_showsProgress() {
        show(ProfileUiState(LoadState.Loading))

        composeTestRule.onNodeWithTag(TestTags.LOADING).assertIsDisplayed()
    }

    @Test
    fun success_showsProfileData() {
        show(ProfileUiState(LoadState.Success(TestData.profile)))

        composeTestRule.onNodeWithTag(TestTags.PROFILE_CONTENT).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.PROFILE_NAME).assertTextEquals(TestData.profile.name)
        composeTestRule.onNodeWithTag(TestTags.PROFILE_EMAIL).assertTextEquals(TestData.profile.email)
        composeTestRule.onNodeWithTag(TestTags.PROFILE_BIO).assertTextEquals(TestData.profile.bio)
    }

    @Test
    fun blankName_showsEmptyMessage() {
        show(ProfileUiState(LoadState.Success(UserProfile("", "", ""))))

        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun error_showsRetry_andRetryClickSendsEvent() {
        val events = mutableListOf<ProfileUiEvent>()
        show(ProfileUiState(LoadState.Error), onEvent = events::add)

        composeTestRule.onNodeWithTag(TestTags.ERROR).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.RETRY_BUTTON).performClick()

        assertEquals(listOf<ProfileUiEvent>(ProfileUiEvent.Retry), events)
    }
}
