package br.com.ftrybe.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.R
import br.com.ftrybe.core.designsystem.component.FTrybeCard
import br.com.ftrybe.core.designsystem.component.FTrybeTopBar
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.core.performance.PerformanceTraces
import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.LoadStateContent
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.presentation.components.TraceScreenLoad
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeRoute(modifier: Modifier = Modifier, viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TraceScreenLoad(PerformanceTraces.SCREEN_HOME, ready = state.content !is LoadState.Loading)
    HomeScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun HomeScreen(state: HomeUiState, onEvent: (HomeUiEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        FTrybeTopBar(title = stringResource(R.string.home_title), windowInsets = WindowInsets(0))
        LoadStateContent(
            state = state.content,
            onRetry = { onEvent(HomeUiEvent.Retry) },
            isEmpty = { it.isEmpty() },
            emptyMessage = stringResource(R.string.home_empty),
        ) { highlights ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(TestTags.HOME_LIST),
                contentPadding = PaddingValues(FTrybeTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.sm),
            ) {
                items(highlights, key = { it.id }) { highlight ->
                    FTrybeCard(
                        title = highlight.title,
                        description = highlight.description,
                        modifier = Modifier.testTag(TestTags.homeItem(highlight.id)),
                    )
                }
            }
        }
    }
}

private val previewHighlights = listOf(
    Highlight("1", "Bem-vindo ao FTrybe", "Conheça as principais novidades do app."),
    Highlight("2", "Arquitetura base", "MVVM + Clean Architecture com Koin."),
)

@FTrybePreviews
@Composable
private fun HomeScreenLoadingPreview() {
    FTrybeTheme(dynamicColor = false) { HomeScreen(HomeUiState(LoadState.Loading), onEvent = {}) }
}

@FTrybePreviews
@Composable
private fun HomeScreenErrorPreview() {
    FTrybeTheme(dynamicColor = false) { HomeScreen(HomeUiState(LoadState.Error), onEvent = {}) }
}

@FTrybePreviews
@Composable
private fun HomeScreenEmptyPreview() {
    FTrybeTheme(dynamicColor = false) {
        HomeScreen(HomeUiState(LoadState.Success(emptyList())), onEvent = {})
    }
}

@FTrybePreviews
@Composable
private fun HomeScreenContentPreview() {
    FTrybeTheme(dynamicColor = false) {
        HomeScreen(HomeUiState(LoadState.Success(previewHighlights)), onEvent = {})
    }
}
