package br.com.ftrybe.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import br.com.ftrybe.presentation.antifraud.AntifraudConsentSettingRoute
import br.com.ftrybe.presentation.explore.ExploreRoute
import br.com.ftrybe.presentation.home.HomeRoute
import br.com.ftrybe.presentation.profile.ProfileRoute

/** Grafo de navegação principal com rotas tipadas e suporte a deep links básicos. */
@Composable
fun FTrybeNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    startDestination: AppRoute = AppRoute.Home,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable<AppRoute.Home>(
            deepLinks = listOf(navDeepLink<AppRoute.Home>(basePath = AppDeepLinks.HOME)),
        ) {
            HomeRoute()
        }
        composable<AppRoute.Explore>(
            deepLinks = listOf(navDeepLink<AppRoute.Explore>(basePath = AppDeepLinks.EXPLORE)),
        ) {
            ExploreRoute()
        }
        composable<AppRoute.Profile>(
            deepLinks = listOf(navDeepLink<AppRoute.Profile>(basePath = AppDeepLinks.PROFILE)),
        ) {
            // O perfil não conhece a feature de antifraude: o :app injeta o consentimento (FTR-46) no slot.
            ProfileRoute(privacySection = { AntifraudConsentSettingRoute() })
        }
    }
}

/** Navega entre abas de topo preservando e restaurando o estado de cada destino. */
fun NavHostController.navigateToTopLevel(route: AppRoute) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
