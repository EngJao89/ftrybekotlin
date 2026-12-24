package br.com.ftrybe.data.model

import br.com.ftrybe.domain.model.WelcomeMessage

/** Representação do dado na camada data (ex.: resposta de API ou entidade de banco). */
data class WelcomeMessageDto(
    val title: String,
    val description: String,
)

fun WelcomeMessageDto.toDomain(): WelcomeMessage = WelcomeMessage(
    title = title,
    description = description,
)
