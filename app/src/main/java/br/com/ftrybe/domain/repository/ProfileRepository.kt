package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.UserProfile

interface ProfileRepository {
    suspend fun getProfile(): Result<UserProfile>
}
