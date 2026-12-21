package br.com.ftrybe.presentation.explore

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.R
import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.LoadStateContent
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.ui.theme.FTrybeTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ExploreRoute(
    modifier: Modifier = Modifier,
    viewModel: ExploreViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExploreScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun ExploreScreen(
    state: ExploreUiState,
    onEvent: (ExploreUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.explore_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
                .semantics { heading() },
        )
        LoadStateContent(
            state = state.content,
            onRetry = { onEvent(ExploreUiEvent.Retry) },
            isEmpty = { it.isEmpty() },
            emptyMessage = stringResource(R.string.explore_empty),
        ) { categories ->
            LazyColumn(modifier = Modifier.fillMaxSize().testTag(TestTags.EXPLORE_LIST)) {
                items(categories, key = { it.id }) { category ->
                    ListItem(
                        modifier = Modifier.testTag(TestTags.exploreItem(category.id)),
                        headlineContent = { Text(category.name) },
                        supportingContent = {
                            Text(pluralStringResource(R.plurals.explore_item_count, category.itemCount, category.itemCount))
                        },
                    )
                    HorizontalDivider()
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

@Preview(showBackground = true, name = "Explore - Loading")
@Composable
private fun ExploreScreenLoadingPreview() {
    FTrybeTheme(dynamicColor = false) { ExploreScreen(ExploreUiState(LoadState.Loading), onEvent = {}) }
}

@Preview(showBackground = true, name = "Explore - Error")
@Composable
private fun ExploreScreenErrorPreview() {
    FTrybeTheme(dynamicColor = false) { ExploreScreen(ExploreUiState(LoadState.Error), onEvent = {}) }
}

@Preview(showBackground = true, name = "Explore - Empty")
@Composable
private fun ExploreScreenEmptyPreview() {
    FTrybeTheme(dynamicColor = false) {
        ExploreScreen(ExploreUiState(LoadState.Success(emptyList())), onEvent = {})
    }
}

@Preview(showBackground = true, name = "Explore - Content")
@Composable
private fun ExploreScreenContentPreview() {
    FTrybeTheme(dynamicColor = false) {
        ExploreScreen(ExploreUiState(LoadState.Success(previewCategories)), onEvent = {})
    }
}
