package br.com.ftrybe.core.designsystem.theme

import org.junit.Assert.assertNotEquals
import org.junit.Test

class FTrybeThemeColorSchemeTest {

    @Test
    fun `light and dark color schemes define distinct palettes`() {
        assertNotEquals(LightColorScheme.primary, DarkColorScheme.primary)
        assertNotEquals(LightColorScheme.background, DarkColorScheme.background)
        assertNotEquals(LightColorScheme.surface, DarkColorScheme.surface)
    }

    @Test
    fun `foreground colors contrast against their containers in both schemes`() {
        assertNotEquals(LightColorScheme.primary, LightColorScheme.onPrimary)
        assertNotEquals(LightColorScheme.background, LightColorScheme.onBackground)
        assertNotEquals(DarkColorScheme.primary, DarkColorScheme.onPrimary)
        assertNotEquals(DarkColorScheme.background, DarkColorScheme.onBackground)
    }
}
