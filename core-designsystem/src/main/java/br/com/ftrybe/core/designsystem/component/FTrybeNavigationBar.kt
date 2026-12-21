package br.com.ftrybe.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.ftrybe.core.designsystem.preview.FTrybePreviews
import br.com.ftrybe.core.designsystem.theme.FTrybeTheme

/** Barra de navegação inferior. Preencha com [FTrybeNavigationBarItem]. */
@Composable
fun FTrybeNavigationBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    NavigationBar(modifier = modifier, content = content)
}

/** Item da [FTrybeNavigationBar]. O ícone é decorativo: o [label] descreve o destino. */
@Composable
fun RowScope.FTrybeNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
        modifier = modifier,
    )
}

@FTrybePreviews
@Composable
private fun FTrybeNavigationBarPreview() {
    FTrybeTheme(dynamicColor = false) {
        FTrybeNavigationBar {
            FTrybeNavigationBarItem(selected = true, onClick = {}, icon = Icons.Default.Home, label = "Início")
            FTrybeNavigationBarItem(selected = false, onClick = {}, icon = Icons.Default.Search, label = "Explorar")
            FTrybeNavigationBarItem(selected = false, onClick = {}, icon = Icons.Default.Person, label = "Perfil")
        }
    }
}
