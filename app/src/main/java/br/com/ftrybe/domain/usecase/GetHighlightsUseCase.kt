package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.repository.HighlightRepository

class GetHighlightsUseCase(
    private val repository: HighlightRepository,
) {
    suspend operator fun invoke(): Result<List<Highlight>> = repository.getHighlights()
}
