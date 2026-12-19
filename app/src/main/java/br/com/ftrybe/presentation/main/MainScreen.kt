package br.com.ftrybe.presentation.main

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import br.com.ftrybe.R
import br.com.ftrybe.presentation.explore.ExploreRoute
import br.com.ftrybe.presentation.home.HomeRoute
import br.com.ftrybe.presentation.profile.ProfileRoute
import br.com.ftrybe.ui.theme.FtrybekotlinTheme

enum class MainDestination(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Home(R.string.nav_home, Icons.Default.Home),
    Explore(R.string.nav_explore, Icons.Default.Search),
    Profile(R.string.nav_profile, Icons.Default.Person),
}

/** Casca de navegação com as telas principais. Os ViewModels ficam escopados à Activity. */
@Composable
fun MainRoute(modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf(MainDestination.Home) }

    MainScreen(
        selected = selected,
        onDestinationSelected = { selected = it },
        modifier = modifier,
    ) { destination, contentModifier ->
        when (destination) {
            MainDestination.Home -> HomeRoute(modifier = contentModifier)
            MainDestination.Explore -> ExploreRoute(modifier = contentModifier)
            MainDestination.Profile -> ProfileRoute(modifier = contentModifier)
        }
    }
}

@Composable
fun MainScreen(
    selected: MainDestination,
    onDestinationSelected: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (MainDestination, Modifier) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            NavigationBar {
                MainDestination.entries.forEach { destination ->
                    val label = stringResource(destination.labelRes)
                    NavigationBarItem(
                        selected = destination == selected,
                        onClick = { onDestinationSelected(destination) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        content(selected, Modifier.padding(innerPadding))
    }
}

@Preview(showBackground = true, name = "Main - Navigation")
@Composable
private fun MainScreenPreview() {
    FtrybekotlinTheme(dynamicColor = false) {
        MainScreen(selected = MainDestination.Home, onDestinationSelected = {}) { destination, contentModifier ->
            Text(text = destination.name, modifier = contentModifier)
        }
    }
}
