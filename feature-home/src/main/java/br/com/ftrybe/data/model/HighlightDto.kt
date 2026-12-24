package br.com.ftrybe.data.model

import br.com.ftrybe.domain.model.Highlight

data class HighlightDto(
    val id: String,
    val title: String,
    val description: String,
)

fun HighlightDto.toDomain(): Highlight = Highlight(id = id, title = title, description = description)
