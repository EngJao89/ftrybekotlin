package br.com.ftrybe.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.R
import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.LoadStateContent
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.ui.theme.FTrybeTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
                .semantics { heading() },
        )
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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(highlights, key = { it.id }) { HighlightCard(it) }
            }
        }
    }
}

@Composable
private fun HighlightCard(highlight: Highlight, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth().testTag(TestTags.homeItem(highlight.id))) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = highlight.title, style = MaterialTheme.typography.titleMedium)
            Text(text = highlight.description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val previewHighlights = listOf(
    Highlight("1", "Bem-vindo ao FTrybe", "Conheça as principais novidades do app."),
    Highlight("2", "Arquitetura base", "MVVM + Clean Architecture com Koin."),
)

@Preview(showBackground = true, name = "Home - Loading")
@Composable
private fun HomeScreenLoadingPreview() {
    FTrybeTheme(dynamicColor = false) { HomeScreen(HomeUiState(LoadState.Loading), onEvent = {}) }
}

@Preview(showBackground = true, name = "Home - Error")
@Composable
private fun HomeScreenErrorPreview() {
    FTrybeTheme(dynamicColor = false) { HomeScreen(HomeUiState(LoadState.Error), onEvent = {}) }
}

@Preview(showBackground = true, name = "Home - Empty")
@Composable
private fun HomeScreenEmptyPreview() {
    FTrybeTheme(dynamicColor = false) {
        HomeScreen(HomeUiState(LoadState.Success(emptyList())), onEvent = {})
    }
}

@Preview(showBackground = true, name = "Home - Content")
@Composable
private fun HomeScreenContentPreview() {
    FTrybeTheme(dynamicColor = false) {
        HomeScreen(HomeUiState(LoadState.Success(previewHighlights)), onEvent = {})
    }
}
