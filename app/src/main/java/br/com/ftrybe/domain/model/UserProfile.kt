package br.com.ftrybe.domain.model

/** Dados do usuário exibidos na tela de perfil. */
data class UserProfile(
    val name: String,
    val email: String,
    val bio: String,
)
