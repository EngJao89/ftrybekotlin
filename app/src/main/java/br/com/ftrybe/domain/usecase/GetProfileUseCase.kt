package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow

class GetProfileUseCase(private val repository: ProfileRepository) {
    operator fun invoke(): Flow<Result<UserProfile>> = repository.getProfile()
}
