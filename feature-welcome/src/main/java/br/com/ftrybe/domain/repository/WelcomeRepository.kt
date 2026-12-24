package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.WelcomeMessage

/** Contrato definido no domain e implementado na camada data (inversão de dependência). */
interface WelcomeRepository {
    suspend fun getWelcomeMessage(): Result<WelcomeMessage>
}
