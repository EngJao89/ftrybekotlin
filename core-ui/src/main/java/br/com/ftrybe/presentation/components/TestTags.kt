package br.com.ftrybe.presentation.components

import br.com.ftrybe.core.designsystem.component.FTrybeTestTags

/**
 * Identificadores estáveis (`Modifier.testTag`) dos elementos-chave da UI, usados pelos testes de
 * Compose (`androidTest`). Preferir tags a textos evita testes frágeis a mudanças de copy/idioma.
 * As tags nunca carregam dados do usuário.
 */
object TestTags {
    // Estados comuns (componentes do design system usados por LoadStateContent)
    const val LOADING = FTrybeTestTags.LOADING
    const val ERROR = FTrybeTestTags.ERROR
    const val RETRY_BUTTON = FTrybeTestTags.RETRY_BUTTON
    const val EMPTY = FTrybeTestTags.EMPTY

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
    const val SECURITY_WARNING_CONFIRM = FTrybeTestTags.DIALOG_CONFIRM
    const val INTEGRITY_NOTICE = "integrity_notice"
    const val INTEGRITY_NOTICE_CONFIRM = FTrybeTestTags.DIALOG_CONFIRM

    // Antifraude (consentimento)
    const val ANTIFRAUD_CONSENT_PROMPT = "antifraud_consent_prompt"
    const val ANTIFRAUD_CONSENT_ACCEPT = FTrybeTestTags.DIALOG_CONFIRM
    const val ANTIFRAUD_CONSENT_DECLINE = FTrybeTestTags.DIALOG_DISMISS
    const val ANTIFRAUD_CONSENT_SETTING = "antifraud_consent_setting"
    const val ANTIFRAUD_CONSENT_TOGGLE = "antifraud_consent_toggle"

    fun homeItem(id: String) = "$HOME_ITEM_PREFIX$id"

    fun exploreItem(id: String) = "$EXPLORE_ITEM_PREFIX$id"
}
