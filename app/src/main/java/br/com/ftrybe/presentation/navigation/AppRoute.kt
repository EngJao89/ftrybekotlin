package br.com.ftrybe.presentation.navigation

import kotlinx.serialization.Serializable

/** Rotas tipadas do grafo de navegação principal. */
sealed interface AppRoute {
    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Explore : AppRoute

    @Serializable
    data object Profile : AppRoute
}

/** Esquema e URIs base dos deep links internos do app. */
object AppDeepLinks {
    const val SCHEME = "ftrybe"
    const val HOME = "$SCHEME://home"
    const val EXPLORE = "$SCHEME://explore"
    const val PROFILE = "$SCHEME://profile"
}
