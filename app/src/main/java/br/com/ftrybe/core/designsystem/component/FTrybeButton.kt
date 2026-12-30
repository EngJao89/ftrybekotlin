package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/** Hierarquia visual do botão: ação principal, secundária ou de baixa ênfase. */
enum class FTrybeButtonVariant { Primary, Secondary, Text }

/**
 * Botão padrão do app. A altura mínima de 48dp (acessibilidade) é garantida pelos botões Material.
 *
 * @param leadingIcon ícone decorativo opcional; o [text] já descreve a ação para leitores de tela.
 */
@Composable
fun FTrybeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: FTrybeButtonVariant = FTrybeButtonVariant.Primary,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val content: @Composable RowScope.() -> Unit = { ButtonContent(text, leadingIcon) }
    when (variant) {
        FTrybeButtonVariant.Primary ->
            Button(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        FTrybeButtonVariant.Secondary ->
            OutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
        FTrybeButtonVariant.Text ->
            TextButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }
}

@Composable
private fun ButtonContent(text: String, leadingIcon: ImageVector?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(FTrybeTheme.sizes.iconSmall),
            )
            Spacer(Modifier.width(FTrybeTheme.spacing.xs))
        }
        Text(text = text)
    }
}

@FTrybePreviews
@Composable
private fun FTrybeButtonPreview() {
    FTrybeTheme(dynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(FTrybeTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(FTrybeTheme.spacing.xs),
            ) {
                FTrybeButton(text = "Primário", onClick = {})
                FTrybeButton(text = "Secundário", onClick = {}, variant = FTrybeButtonVariant.Secondary)
                FTrybeButton(text = "Texto", onClick = {}, variant = FTrybeButtonVariant.Text)
                FTrybeButton(text = "Com ícone", onClick = {}, leadingIcon = Icons.Default.Refresh)
                FTrybeButton(text = "Desabilitado", onClick = {}, enabled = false)
            }
        }
    }
}
