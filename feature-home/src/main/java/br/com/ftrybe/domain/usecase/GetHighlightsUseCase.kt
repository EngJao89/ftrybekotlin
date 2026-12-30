package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.repository.HighlightRepository
import kotlinx.coroutines.flow.Flow

class GetHighlightsUseCase(private val repository: HighlightRepository) {
    operator fun invoke(): Flow<Result<List<Highlight>>> = repository.getHighlights()
}
