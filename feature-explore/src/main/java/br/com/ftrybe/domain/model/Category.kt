package br.com.ftrybe.domain.model

/** Categoria navegável na tela de exploração. */
data class Category(
    val id: String,
    val name: String,
    val itemCount: Int,
)
