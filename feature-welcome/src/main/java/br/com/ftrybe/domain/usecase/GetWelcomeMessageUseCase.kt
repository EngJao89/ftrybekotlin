package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.domain.repository.WelcomeRepository

class GetWelcomeMessageUseCase(
    private val repository: WelcomeRepository,
) {
    suspend operator fun invoke(): Result<WelcomeMessage> = repository.getWelcomeMessage()
}
