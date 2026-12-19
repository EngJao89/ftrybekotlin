package br.com.ftrybe.presentation.navigation

import br.com.ftrybe.presentation.main.MainDestination
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRouteTest {

    @Test
    fun `typed routes are serializable`() {
        assertEquals(AppRoute.Home, Json.decodeFromString<AppRoute.Home>(Json.encodeToString(AppRoute.Home)))
        assertEquals(AppRoute.Explore, Json.decodeFromString<AppRoute.Explore>(Json.encodeToString(AppRoute.Explore)))
        assertEquals(AppRoute.Profile, Json.decodeFromString<AppRoute.Profile>(Json.encodeToString(AppRoute.Profile)))
    }

    @Test
    fun `main destinations cover all top level routes in order`() {
        val routes = MainDestination.entries.map { it.route }
        assertEquals(listOf(AppRoute.Home, AppRoute.Explore, AppRoute.Profile), routes)
    }

    @Test
    fun `deep links use ftrybe custom scheme`() {
        val links = listOf(AppDeepLinks.HOME, AppDeepLinks.EXPLORE, AppDeepLinks.PROFILE)
        assertTrue(links.all { it.startsWith("${AppDeepLinks.SCHEME}://") })
        assertEquals(3, links.toSet().size)
    }
}
