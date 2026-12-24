package br.com.ftrybe.data.datasource

import br.com.ftrybe.data.model.WelcomeMessageDto

interface WelcomeDataSource {
    suspend fun fetchWelcomeMessage(): WelcomeMessageDto
}
