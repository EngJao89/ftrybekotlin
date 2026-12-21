package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/** Card padrão com padding interno do tema. Clicável quando [onClick] é informado. */
@Composable
fun FTrybeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(FTrybeTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.xxs),
            content = content,
        )
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = FTrybeTheme.shapes.medium, content = body)
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = FTrybeTheme.shapes.medium, content = body)
    }
}

/** Atalho para o caso mais comum: título + descrição opcional. */
@Composable
fun FTrybeCard(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: (() -> Unit)? = null,
) {
    FTrybeCard(modifier = modifier, onClick = onClick) {
        Text(text = title, style = FTrybeTheme.typography.titleMedium)
        if (description != null) {
            Text(text = description, style = FTrybeTheme.typography.bodyMedium)
        }
    }
}

@FTrybePreviews
@Composable
private fun FTrybeCardPreview() {
    FTrybeTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(FTrybeTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.sm),
            ) {
                FTrybeCard(title = "Bem-vindo ao FTrybe", description = "Conheça as novidades do app.")
                FTrybeCard(title = "Card clicável", onClick = {})
                FTrybeCard {
                    Text(text = "Conteúdo livre", style = FTrybeTheme.typography.titleMedium)
                    Text(text = "Use o slot para layouts próprios.", style = FTrybeTheme.typography.bodyMedium)
                }
            }
        }
    }
}
