package br.com.ftrybe.presentation.main

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.security.SecuritySignal
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.presentation.security.DeviceIntegrityWarningRoute
import br.com.ftrybe.testing.KoinTestRule
import br.com.ftrybe.testing.TestData
import br.com.ftrybe.testing.testFailure
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/**
 * Fluxos principais ponta a ponta na casca de navegação (ViewModels e use cases reais, repositórios
 * fake via Koin): listagem, navegação entre abas, erro com nova tentativa e estado vazio.
 *
 * O app ainda não possui tela de login; quando existir, o fluxo deve ser coberto aqui.
 */
@RunWith(AndroidJUnit4::class)
class MainFlowTest {

    private val koinRule = KoinTestRule()
    private val environment get() = koinRule.environment
    private val composeTestRule = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(koinRule).around(composeTestRule)

    private fun launch() {
        composeTestRule.setContent {
            val context = LocalContext.current
            val navController = TestNavHostController(context).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            FTrybeTheme(dynamicColor = false) {
                MainRoute(navController = navController, modifier = Modifier)
                DeviceIntegrityWarningRoute()
            }
        }
    }

    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTagCount(tag) > 0
        }
    }

    private fun ComposeContentTestRule.onAllNodesWithTagCount(tag: String) =
        onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    @Test
    fun home_listsHighlights_onLaunch() {
        launch()

        waitForTag(TestTags.HOME_LIST)
        composeTestRule.onNodeWithTag(TestTags.NAV_HOME).assertIsSelected()
        TestData.highlights.forEach {
            composeTestRule.onNodeWithTag(TestTags.homeItem(it.id)).assertIsDisplayed()
        }
    }

    @Test
    fun navigatesBetweenTabs_showingEachScreenContent() {
        launch()
        waitForTag(TestTags.HOME_LIST)

        composeTestRule.onNodeWithTag(TestTags.NAV_EXPLORE).performClick()
        waitForTag(TestTags.EXPLORE_LIST)
        composeTestRule.onNodeWithTag(TestTags.NAV_EXPLORE).assertIsSelected()
        composeTestRule.onNodeWithTag(TestTags.exploreItem("1")).assertIsDisplayed()

        composeTestRule.onNodeWithTag(TestTags.NAV_PROFILE).performClick()
        waitForTag(TestTags.PROFILE_CONTENT)
        composeTestRule.onNodeWithTag(TestTags.NAV_PROFILE).assertIsSelected()
        composeTestRule.onNodeWithTag(TestTags.PROFILE_NAME).assertTextEquals(TestData.profile.name)

        composeTestRule.onNodeWithTag(TestTags.NAV_HOME).performClick()
        waitForTag(TestTags.HOME_LIST)
        composeTestRule.onNodeWithTag(TestTags.NAV_HOME).assertIsSelected()
    }

    @Test
    fun home_errorThenRetry_recoversContent() {
        environment.highlights.result = Result.failure(testFailure())
        launch()

        waitForTag(TestTags.ERROR)
        composeTestRule.onNodeWithTag(TestTags.ERROR).assertIsDisplayed()

        environment.highlights.result = Result.success(TestData.highlights)
        composeTestRule.onNodeWithTag(TestTags.RETRY_BUTTON).performClick()

        waitForTag(TestTags.HOME_LIST)
        composeTestRule.onNodeWithTag(TestTags.homeItem("1")).assertIsDisplayed()
    }

    @Test
    fun explore_errorThenRetry_recoversContent() {
        environment.categories.result = Result.failure(testFailure())
        launch()
        waitForTag(TestTags.HOME_LIST)

        composeTestRule.onNodeWithTag(TestTags.NAV_EXPLORE).performClick()
        waitForTag(TestTags.ERROR)

        environment.categories.result = Result.success(TestData.categories)
        composeTestRule.onNodeWithTag(TestTags.RETRY_BUTTON).performClick()

        waitForTag(TestTags.EXPLORE_LIST)
        composeTestRule.onNodeWithTag(TestTags.exploreItem("2")).assertIsDisplayed()
    }

    @Test
    fun profile_errorThenRetry_recoversContent() {
        environment.profile.result = Result.failure(testFailure())
        launch()
        waitForTag(TestTags.HOME_LIST)

        composeTestRule.onNodeWithTag(TestTags.NAV_PROFILE).performClick()
        waitForTag(TestTags.ERROR)

        environment.profile.result = Result.success(TestData.profile)
        composeTestRule.onNodeWithTag(TestTags.RETRY_BUTTON).performClick()

        waitForTag(TestTags.PROFILE_CONTENT)
        composeTestRule.onNodeWithTag(TestTags.PROFILE_EMAIL).assertTextEquals(TestData.profile.email)
    }

    @Test
    fun home_emptyList_showsEmptyState() {
        environment.highlights.result = Result.success(emptyList())
        launch()

        waitForTag(TestTags.EMPTY)
        composeTestRule.onNodeWithTag(TestTags.EMPTY).assertIsDisplayed()
    }

    @Test
    fun highRiskDevice_showsWarning_andConfirmDismissesIt() {
        environment.integrity.report = DeviceIntegrityReport(
            setOf(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP),
        )
        launch()

        waitForTag(TestTags.SECURITY_WARNING)
        composeTestRule.onNodeWithTag(TestTags.SECURITY_WARNING_CONFIRM).performClick()

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag(TestTags.SECURITY_WARNING).assertDoesNotExist()
    }

    @Test
    fun cleanDevice_doesNotShowWarning() {
        launch()
        waitForTag(TestTags.HOME_LIST)

        composeTestRule.onNodeWithTag(TestTags.SECURITY_WARNING).assertDoesNotExist()
    }
}
