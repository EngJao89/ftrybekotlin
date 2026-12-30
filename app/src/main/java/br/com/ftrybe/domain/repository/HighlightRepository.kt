package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.Highlight
import kotlinx.coroutines.flow.Flow

interface HighlightRepository {
    fun getHighlights(): Flow<Result<List<Highlight>>>
}
