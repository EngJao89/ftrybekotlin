package br.com.ftrybe.presentation.explore

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.testing.TestData
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExploreScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun show(state: ExploreUiState, onEvent: (ExploreUiEvent) -> Unit = {}) {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) { ExploreScreen(state = state, onEvent = onEvent) }
        }
    }

    @Test
    fun loading_showsProgress() {
        show(ExploreUiState(LoadState.Loading))

        composeTestRule.onNodeWithTag(TestTags.LOADING).assertIsDisplayed()
    }

    @Test
    fun success_showsCategoriesWithPluralizedCount() {
        show(ExploreUiState(LoadState.Success(TestData.categories)))

        composeTestRule.onNodeWithTag(TestTags.EXPLORE_LIST).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.exploreItem("1"))
            .assertIsDisplayed()
            .assertTextContains("Novidades")
            .assertTextContains("12 itens")
        composeTestRule.onNodeWithTag(TestTags.exploreItem("2"))
            .assertTextContains("1 item")
    }

    @Test
    fun empty_showsEmptyMessage() {
        show(ExploreUiState(LoadState.Success(emptyList())))

        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun error_showsRetry_andRetryClickSendsEvent() {
        val events = mutableListOf<ExploreUiEvent>()
        show(ExploreUiState(LoadState.Error), onEvent = events::add)

        composeTestRule.onNodeWithTag(TestTags.ERROR).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.RETRY_BUTTON).performClick()

        assertEquals(listOf<ExploreUiEvent>(ExploreUiEvent.Retry), events)
    }
}
