package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.WelcomeMessage
import kotlinx.coroutines.flow.Flow

/** Contrato definido no domain e implementado na camada data (inversão de dependência). */
interface WelcomeRepository {
    fun getWelcomeMessage(): Flow<Result<WelcomeMessage>>
}
