package br.com.ftrybe.presentation.explore

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.R
import br.com.ftrybe.core.designsystem.component.FTrybeListItem
import br.com.ftrybe.core.designsystem.component.FTrybeTopBar
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.core.performance.PerformanceTraces
import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.LoadStateContent
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.presentation.components.TraceScreenLoad
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExploreRoute(modifier: Modifier = Modifier, viewModel: ExploreViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TraceScreenLoad(PerformanceTraces.SCREEN_EXPLORE, ready = state.content !is LoadState.Loading)
    ExploreScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun ExploreScreen(state: ExploreUiState, onEvent: (ExploreUiEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        FTrybeTopBar(title = stringResource(R.string.explore_title), windowInsets = WindowInsets(0))
        LoadStateContent(
            state = state.content,
            onRetry = { onEvent(ExploreUiEvent.Retry) },
            isEmpty = { it.isEmpty() },
            emptyMessage = stringResource(R.string.explore_empty),
        ) { categories ->
            LazyColumn(modifier = Modifier.fillMaxSize().testTag(TestTags.EXPLORE_LIST)) {
                items(categories, key = { it.id }) { category ->
                    FTrybeListItem(
                        headline = category.name,
                        supporting = pluralStringResource(
                            R.plurals.explore_item_count,
                            category.itemCount,
                            category.itemCount,
                        ),
                        modifier = Modifier.testTag(TestTags.exploreItem(category.id)),
                    )
                }
            }
        }
    }
}

private val previewCategories = listOf(
    Category("1", "Novidades", 12),
    Category("2", "Populares", 1),
    Category("3", "Recomendados", 5),
)

@FTrybePreviews
@Composable
private fun ExploreScreenLoadingPreview() {
    FTrybeTheme(dynamicColor = false) { ExploreScreen(ExploreUiState(LoadState.Loading), onEvent = {}) }
}

@FTrybePreviews
@Composable
private fun ExploreScreenErrorPreview() {
    FTrybeTheme(dynamicColor = false) { ExploreScreen(ExploreUiState(LoadState.Error), onEvent = {}) }
}

@FTrybePreviews
@Composable
private fun ExploreScreenEmptyPreview() {
    FTrybeTheme(dynamicColor = false) {
        ExploreScreen(ExploreUiState(LoadState.Success(emptyList())), onEvent = {})
    }
}

@FTrybePreviews
@Composable
private fun ExploreScreenContentPreview() {
    FTrybeTheme(dynamicColor = false) {
        ExploreScreen(ExploreUiState(LoadState.Success(previewCategories)), onEvent = {})
    }
}
