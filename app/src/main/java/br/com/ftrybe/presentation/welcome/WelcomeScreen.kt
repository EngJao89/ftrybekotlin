package br.com.ftrybe.presentation.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.ui.theme.FtrybekotlinTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WelcomeRoute(
    modifier: Modifier = Modifier,
    viewModel: WelcomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WelcomeUiEffect.ShowLoadError ->
                    snackbarHostState.showSnackbar("Não foi possível carregar.")
            }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        WelcomeScreen(
            state = state,
            onEvent = viewModel::onEvent,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
fun WelcomeScreen(
    state: WelcomeUiState,
    onEvent: (WelcomeUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            state.isLoading -> CircularProgressIndicator()
            state.message != null -> {
                Text(text = state.message.title, style = MaterialTheme.typography.headlineMedium)
                Text(text = state.message.description, style = MaterialTheme.typography.bodyLarge)
            }
            state.hasError -> {
                Text(text = "Algo deu errado.", style = MaterialTheme.typography.bodyLarge)
                Button(onClick = { onEvent(WelcomeUiEvent.Retry) }) {
                    Text("Tentar novamente")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WelcomeScreenPreview() {
    FtrybekotlinTheme {
        WelcomeScreen(
            state = WelcomeUiState(
                message = WelcomeMessage(
                    title = "Bem-vindo ao FTrybe",
                    description = "Arquitetura base com MVVM + Clean Architecture.",
                ),
            ),
            onEvent = {},
        )
    }
}
