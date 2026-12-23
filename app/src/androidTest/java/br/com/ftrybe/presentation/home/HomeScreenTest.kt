package br.com.ftrybe.presentation.home

import androidx.compose.ui.test.assertIsDisplayed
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
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun show(state: HomeUiState, onEvent: (HomeUiEvent) -> Unit = {}) {
        composeTestRule.setContent {
            FTrybeTheme(dynamicColor = false) { HomeScreen(state = state, onEvent = onEvent) }
        }
    }

    @Test
    fun loading_showsProgress() {
        show(HomeUiState(LoadState.Loading))

        composeTestRule.onNodeWithTag(TestTags.LOADING).assertIsDisplayed()
    }

    @Test
    fun success_showsHighlights() {
        show(HomeUiState(LoadState.Success(TestData.highlights)))

        composeTestRule.onNodeWithTag(TestTags.HOME_LIST).assertIsDisplayed()
        TestData.highlights.forEach { highlight ->
            composeTestRule.onNodeWithTag(TestTags.homeItem(highlight.id)).assertIsDisplayed()
        }
    }

    @Test
    fun empty_showsEmptyMessage() {
        show(HomeUiState(LoadState.Success(emptyList())))

        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun error_showsRetry_andRetryClickSendsEvent() {
        val events = mutableListOf<HomeUiEvent>()
        show(HomeUiState(LoadState.Error), onEvent = events::add)

        composeTestRule.onNodeWithTag(TestTags.ERROR).assertIsDisplayed()
        composeTestRule.onNodeWithTag(TestTags.RETRY_BUTTON).performClick()

        assertEquals(listOf<HomeUiEvent>(HomeUiEvent.Retry), events)
    }
}
