package br.com.ftrybe.presentation.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.R
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.presentation.main.MainRoute
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FTrybeNavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var navController: TestNavHostController

    @Before
    fun setUp() {
        composeTestRule.setContent {
            val context = LocalContext.current
            navController = TestNavHostController(context).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            FTrybeTheme(dynamicColor = false) {
                MainRoute(navController = navController)
            }
        }
    }

    @Test
    fun startDestinationIsHome_andNavigatesBetweenTabs() {
        assertTrue(navController.currentDestination?.hasRoute<AppRoute.Home>() == true)

        val context = navController.context
        composeTestRule.onNodeWithText(context.getString(R.string.nav_explore)).performClick()
        assertTrue(navController.currentDestination?.hasRoute<AppRoute.Explore>() == true)

        composeTestRule.onNodeWithText(context.getString(R.string.nav_profile)).performClick()
        assertTrue(navController.currentDestination?.hasRoute<AppRoute.Profile>() == true)
    }

    @Test
    fun deepLinkNavigatesToTargetDestination() {
        composeTestRule.runOnUiThread {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AppDeepLinks.PROFILE))
            navController.handleDeepLink(intent)
        }
        composeTestRule.waitForIdle()

        assertTrue(navController.currentDestination?.hasRoute<AppRoute.Profile>() == true)
    }
}
