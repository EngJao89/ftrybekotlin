package br.com.ftrybe.presentation.main

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.util.Consumer
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.ftrybe.R
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.presentation.navigation.AppRoute
import br.com.ftrybe.presentation.navigation.FTrybeNavHost
import br.com.ftrybe.presentation.navigation.navigateToTopLevel
import br.com.ftrybe.presentation.security.SecureWindow
import br.com.ftrybe.ui.theme.FTrybeTheme

enum class MainDestination(
    val route: AppRoute,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
) {
    Home(AppRoute.Home, R.string.nav_home, Icons.Default.Home, TestTags.NAV_HOME),
    Explore(AppRoute.Explore, R.string.nav_explore, Icons.Default.Search, TestTags.NAV_EXPLORE),
    Profile(AppRoute.Profile, R.string.nav_profile, Icons.Default.Person, TestTags.NAV_PROFILE),
}

/** Casca de navegação principal ligada ao [NavHostController] e a novos deep links da Activity. */
@Composable
fun MainRoute(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val activity = LocalContext.current.findComponentActivity()
    DisposableEffect(activity, navController) {
        if (activity == null) return@DisposableEffect onDispose {}
        val listener = Consumer<Intent> { intent -> navController.handleDeepLink(intent) }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val selected = backStackEntry?.destination.currentMainDestination()

    // Fail-safe: enquanto a rota atual é desconhecida, a janela permanece protegida.
    SecureWindow(secure = backStackEntry?.destination.currentRoute()?.requiresSecureScreen ?: true)

    MainScreen(
        selected = selected,
        onDestinationSelected = { destination -> navController.navigateToTopLevel(destination.route) },
        modifier = modifier,
    ) { contentModifier ->
        FTrybeNavHost(
            navController = navController,
            modifier = contentModifier,
        )
    }
}

@Composable
fun MainScreen(
    selected: MainDestination?,
    onDestinationSelected: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar {
                MainDestination.entries.forEach { destination ->
                    val label = stringResource(destination.labelRes)
                    NavigationBarItem(
                        modifier = Modifier.testTag(destination.testTag),
                        selected = destination == selected,
                        onClick = { onDestinationSelected(destination) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        content(Modifier.padding(innerPadding))
    }
}

private fun NavDestination?.currentMainDestination(): MainDestination? =
    MainDestination.entries.firstOrNull { destination ->
        this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
    }

private fun NavDestination?.currentRoute(): AppRoute? =
    AppRoute.all.firstOrNull { route ->
        this?.hierarchy?.any { it.hasRoute(route::class) } == true
    }

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

@Preview(showBackground = true, name = "Main - Light")
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    name = "Main - Dark",
)
@Composable
private fun MainScreenPreview() {
    FTrybeTheme(dynamicColor = false) {
        MainScreen(selected = MainDestination.Home, onDestinationSelected = {}) { contentModifier ->
            Text(text = MainDestination.Home.name, modifier = contentModifier)
        }
    }
}
