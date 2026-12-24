package br.com.ftrybe.data.repository

import br.com.ftrybe.core.common.runCatchingCancellable
import br.com.ftrybe.data.datasource.ProfileDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.ProfileRepository

class ProfileRepositoryImpl(
    private val dataSource: ProfileDataSource,
) : ProfileRepository {

    override suspend fun getProfile(): Result<UserProfile> = runCatchingCancellable {
        dataSource.fetchProfile().toDomain()
    }
}
