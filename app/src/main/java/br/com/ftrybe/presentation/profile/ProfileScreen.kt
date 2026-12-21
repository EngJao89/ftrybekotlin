package br.com.ftrybe.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.R
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.LoadStateContent
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.ui.theme.FTrybeTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileRoute(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
                .semantics { heading() },
        )
        LoadStateContent(
            state = state.content,
            onRetry = { onEvent(ProfileUiEvent.Retry) },
            isEmpty = { it.name.isBlank() },
            emptyMessage = stringResource(R.string.profile_empty),
        ) { profile ->
            ProfileContent(profile)
        }
    }
}

@Composable
private fun ProfileContent(profile: UserProfile, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag(TestTags.PROFILE_CONTENT),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val avatarDescription = stringResource(R.string.profile_avatar_description, profile.name)
        Surface(
            modifier = Modifier
                .size(96.dp)
                .semantics { contentDescription = avatarDescription },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = profile.name.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Text(
            text = profile.name,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag(TestTags.PROFILE_NAME),
        )
        Text(
            text = profile.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(TestTags.PROFILE_EMAIL),
        )
        Text(
            text = profile.bio,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(TestTags.PROFILE_BIO),
        )
    }
}

private val previewProfile = UserProfile(
    name = "Usuário FTrybe",
    email = "usuario@ftrybe.com.br",
    bio = "Perfil de exemplo até a integração com a API.",
)

@Preview(showBackground = true, name = "Profile - Loading")
@Composable
private fun ProfileScreenLoadingPreview() {
    FTrybeTheme(dynamicColor = false) { ProfileScreen(ProfileUiState(LoadState.Loading), onEvent = {}) }
}

@Preview(showBackground = true, name = "Profile - Error")
@Composable
private fun ProfileScreenErrorPreview() {
    FTrybeTheme(dynamicColor = false) { ProfileScreen(ProfileUiState(LoadState.Error), onEvent = {}) }
}

@Preview(showBackground = true, name = "Profile - Empty")
@Composable
private fun ProfileScreenEmptyPreview() {
    FTrybeTheme(dynamicColor = false) {
        ProfileScreen(ProfileUiState(LoadState.Success(UserProfile("", "", ""))), onEvent = {})
    }
}

@Preview(showBackground = true, name = "Profile - Content")
@Composable
private fun ProfileScreenContentPreview() {
    FTrybeTheme(dynamicColor = false) {
        ProfileScreen(ProfileUiState(LoadState.Success(previewProfile)), onEvent = {})
    }
}
