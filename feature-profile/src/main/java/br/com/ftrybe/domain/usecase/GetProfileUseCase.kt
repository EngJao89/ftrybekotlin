package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.ProfileRepository

class GetProfileUseCase(
    private val repository: ProfileRepository,
) {
    suspend operator fun invoke(): Result<UserProfile> = repository.getProfile()
}
