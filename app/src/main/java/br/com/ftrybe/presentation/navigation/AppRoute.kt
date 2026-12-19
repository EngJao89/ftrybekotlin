package br.com.ftrybe.presentation.navigation

import kotlinx.serialization.Serializable

/**
 * Rotas tipadas do grafo de navegação principal.
 *
 * Toda rota precisa declarar explicitamente [requiresSecureScreen] (sem valor padrão, de
 * propósito): o compilador obriga a decidir se a tela exibe dados sensíveis. Quando `true`, o
 * `MainRoute` aplica `FLAG_SECURE` enquanto a rota estiver visível. Novas rotas também devem entrar
 * em [AppRoute.all].
 */
sealed interface AppRoute {
    val requiresSecureScreen: Boolean

    @Serializable
    data object Home : AppRoute {
        override val requiresSecureScreen: Boolean get() = false
    }

    @Serializable
    data object Explore : AppRoute {
        override val requiresSecureScreen: Boolean get() = false
    }

    /** Dados pessoais do usuário: bloqueia captura de tela. */
    @Serializable
    data object Profile : AppRoute {
        override val requiresSecureScreen: Boolean get() = true
    }

    companion object {
        /** Todas as rotas do app (verificado por `SecurityHardeningRulesTest`). */
        val all: List<AppRoute> = listOf(Home, Explore, Profile)
    }
}

/** Esquema e URIs base dos deep links internos do app. */
object AppDeepLinks {
    const val SCHEME = "ftrybe"
    const val HOME = "$SCHEME://home"
    const val EXPLORE = "$SCHEME://explore"
    const val PROFILE = "$SCHEME://profile"
}
