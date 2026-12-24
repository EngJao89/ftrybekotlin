package br.com.ftrybe.data.model

import br.com.ftrybe.domain.model.Category

data class CategoryDto(
    val id: String,
    val name: String,
    val itemCount: Int,
)

fun CategoryDto.toDomain(): Category = Category(id = id, name = name, itemCount = itemCount)
