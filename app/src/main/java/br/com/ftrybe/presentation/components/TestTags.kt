package br.com.ftrybe.presentation.components

/**
 * Identificadores estáveis (`Modifier.testTag`) dos elementos-chave da UI, usados pelos testes de
 * Compose (`androidTest`). Preferir tags a textos evita testes frágeis a mudanças de copy/idioma.
 * As tags nunca carregam dados do usuário.
 */
object TestTags {
    // Estados comuns (LoadStateContent)
    const val LOADING = "state_loading"
    const val ERROR = "state_error"
    const val RETRY_BUTTON = "state_retry"
    const val EMPTY = "state_empty"

    // Navegação principal
    const val NAV_HOME = "nav_home"
    const val NAV_EXPLORE = "nav_explore"
    const val NAV_PROFILE = "nav_profile"

    // Início
    const val HOME_LIST = "home_list"
    const val HOME_ITEM_PREFIX = "home_item_"

    // Explorar
    const val EXPLORE_LIST = "explore_list"
    const val EXPLORE_ITEM_PREFIX = "explore_item_"

    // Perfil
    const val PROFILE_CONTENT = "profile_content"
    const val PROFILE_NAME = "profile_name"
    const val PROFILE_EMAIL = "profile_email"
    const val PROFILE_BIO = "profile_bio"

    // Segurança
    const val SECURITY_WARNING = "security_warning"
    const val SECURITY_WARNING_CONFIRM = "security_warning_confirm"

    fun homeItem(id: String) = "$HOME_ITEM_PREFIX$id"

    fun exploreItem(id: String) = "$EXPLORE_ITEM_PREFIX$id"
}
