package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/**
 * Avatar circular com a inicial do [name].
 *
 * @param contentDescription descrição para leitores de tela (ex.: "Avatar de Maria").
 */
@Composable
fun FTrybeAvatar(
    name: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = FTrybeTheme.sizes.avatar,
) {
    Surface(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        color = FTrybeTheme.colors.primaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = name.take(1).uppercase(),
                style = FTrybeTheme.typography.headlineLarge,
                color = FTrybeTheme.colors.onPrimaryContainer,
            )
        }
    }
}

@FTrybePreviews
@Composable
private fun FTrybeAvatarPreview() {
    FTrybeTheme(dynamicColor = false) {
        FTrybeAvatar(name = "Usuário FTrybe", contentDescription = "Avatar de Usuário FTrybe")
    }
}
