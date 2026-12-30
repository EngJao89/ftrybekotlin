package br.com.ftrybe.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ftrybe.R
import br.com.ftrybe.core.designsystem.component.FTrybeAvatar
import br.com.ftrybe.core.designsystem.component.FTrybeTopBar
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme
import br.com.ftrybe.core.performance.PerformanceTraces
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.components.LoadStateContent
import br.com.ftrybe.presentation.components.TestTags
import br.com.ftrybe.presentation.components.TraceScreenLoad
import org.koin.compose.viewmodel.koinViewModel

/**
 * [privacySection] é um slot preenchido pela navegação (hoje, o consentimento antifraude): o perfil
 * não importa o pacote de antifraude.
 */
@Composable
fun ProfileRoute(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = koinViewModel(),
    privacySection: @Composable () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TraceScreenLoad(PerformanceTraces.SCREEN_PROFILE, ready = state.content !is LoadState.Loading)
    ProfileScreen(
        state = state,
        onEvent = { event ->
            when (event) {
                ProfileUiEvent.Retry -> viewModel.process(ProfileIntent.Retry)
            }
        },
        modifier = modifier,
        privacySection = privacySection,
    )
}

/** [privacySection] é exibida abaixo dos dados do perfil (ex.: consentimento antifraude, fornecido pelo `:app`). */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    privacySection: @Composable () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize()) {
        FTrybeTopBar(title = stringResource(R.string.profile_title), windowInsets = WindowInsets(0))
        LoadStateContent(
            state = state.content,
            onRetry = { onEvent(ProfileUiEvent.Retry) },
            isEmpty = { it.name.isBlank() },
            emptyMessage = stringResource(R.string.profile_empty),
        ) { profile ->
            ProfileContent(profile, privacySection)
        }
    }
}

@Composable
private fun ProfileContent(
    profile: UserProfile,
    privacySection: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(FTrybeTheme.spacing.lg)
            .testTag(TestTags.PROFILE_CONTENT),
        verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FTrybeAvatar(
            name = profile.name,
            contentDescription = stringResource(R.string.profile_avatar_description, profile.name),
        )
        Text(
            text = profile.name,
            style = FTrybeTheme.typography.titleLarge,
            modifier = Modifier.testTag(TestTags.PROFILE_NAME),
        )
        Text(
            text = profile.email,
            style = FTrybeTheme.typography.bodyMedium,
            color = FTrybeTheme.colors.onSurfaceVariant,
            modifier = Modifier.testTag(TestTags.PROFILE_EMAIL),
        )
        Text(
            text = profile.bio,
            style = FTrybeTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(TestTags.PROFILE_BIO),
        )
        Spacer(Modifier.height(FTrybeTheme.spacing.lg))
        privacySection()
    }
}

private val previewProfile = UserProfile(
    name = "Usuário FTrybe",
    email = "usuario@ftrybe.com.br",
    bio = "Perfil de exemplo até a integração com a API.",
)

@FTrybePreviews
@Composable
private fun ProfileScreenLoadingPreview() {
    FTrybeTheme(dynamicColor = false) { ProfileScreen(ProfileUiState(LoadState.Loading), onEvent = {}) }
}

@FTrybePreviews
@Composable
private fun ProfileScreenErrorPreview() {
    FTrybeTheme(dynamicColor = false) { ProfileScreen(ProfileUiState(LoadState.Error), onEvent = {}) }
}

@FTrybePreviews
@Composable
private fun ProfileScreenEmptyPreview() {
    FTrybeTheme(dynamicColor = false) {
        ProfileScreen(ProfileUiState(LoadState.Success(UserProfile("", "", ""))), onEvent = {})
    }
}

@FTrybePreviews
@Composable
private fun ProfileScreenContentPreview() {
    FTrybeTheme(dynamicColor = false) {
        ProfileScreen(ProfileUiState(LoadState.Success(previewProfile)), onEvent = {})
    }
}
