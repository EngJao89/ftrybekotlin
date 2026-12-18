package br.com.ftrybe.domain.model

/** Modelo de domínio da feature de exemplo. Kotlin puro: sem dependência de Android ou da camada data. */
data class WelcomeMessage(
    val title: String,
    val description: String,
)
