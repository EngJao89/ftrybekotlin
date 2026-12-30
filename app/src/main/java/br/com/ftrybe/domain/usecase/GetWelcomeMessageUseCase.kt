package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.domain.repository.WelcomeRepository
import kotlinx.coroutines.flow.Flow

class GetWelcomeMessageUseCase(private val repository: WelcomeRepository) {
    operator fun invoke(): Flow<Result<WelcomeMessage>> = repository.getWelcomeMessage()
}
