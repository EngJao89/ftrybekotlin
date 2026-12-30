package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/**
 * Linha de lista padrão (título + apoio opcional), com divisor inferior opcional.
 * O [modifier] é aplicado à linha (não ao divisor), que agrupa seus textos para leitores de tela.
 */
@Composable
fun FTrybeListItem(
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
) {
    Column {
        ListItem(
            modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
            headlineContent = { Text(headline) },
            supportingContent = supporting?.let { { Text(it) } },
            leadingContent = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        )
        if (showDivider) HorizontalDivider()
    }
}

@FTrybePreviews
@Composable
private fun FTrybeListItemPreview() {
    FTrybeTheme(dynamicColor = false) {
        Surface {
            Column {
                FTrybeListItem(headline = "Novidades", supporting = "12 itens")
                FTrybeListItem(headline = "Populares", supporting = "1 item", leadingIcon = Icons.Default.Star)
                FTrybeListItem(headline = "Sem apoio", onClick = {}, showDivider = false)
            }
        }
    }
}
