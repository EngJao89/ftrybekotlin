package br.com.ftrybe.data.repository

import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.domain.repository.WelcomeRepository
import kotlin.coroutines.cancellation.CancellationException

class WelcomeRepositoryImpl(
    private val dataSource: WelcomeDataSource,
) : WelcomeRepository {

    override suspend fun getWelcomeMessage(): Result<WelcomeMessage> = try {
        Result.success(dataSource.fetchWelcomeMessage().toDomain())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
