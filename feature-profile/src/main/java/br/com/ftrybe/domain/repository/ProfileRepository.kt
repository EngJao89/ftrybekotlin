package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun getProfile(): Flow<Result<UserProfile>>
}
