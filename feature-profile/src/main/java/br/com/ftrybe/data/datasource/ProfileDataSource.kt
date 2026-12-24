package br.com.ftrybe.data.datasource

import br.com.ftrybe.data.model.UserProfileDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

interface ProfileDataSource {
    suspend fun fetchProfile(): UserProfileDto
}

/** Fonte em memória, usada até existir uma API real. */
class LocalProfileDataSource(
    private val ioDispatcher: CoroutineDispatcher,
) : ProfileDataSource {

    override suspend fun fetchProfile(): UserProfileDto = withContext(ioDispatcher) {
        delay(SIMULATED_LATENCY_MS)
        UserProfileDto(
            name = "Usuário FTrybe",
            email = "usuario@ftrybe.com.br",
            bio = "Perfil de exemplo até a integração com a API.",
        )
    }

    private companion object {
        const val SIMULATED_LATENCY_MS = 500L
    }
}
