package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.Highlight

interface HighlightRepository {
    suspend fun getHighlights(): Result<List<Highlight>>
}
