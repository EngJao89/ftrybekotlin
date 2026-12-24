package br.com.ftrybe.data.storage

import kotlinx.serialization.Serializable

/** Conteúdo do armazenamento seguro; só existe em memória ou criptografado em disco. */
@Serializable
data class SecureStoreDto(
    val entries: Map<String, String> = emptyMap(),
)
