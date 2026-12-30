package br.com.ftrybe.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Escala de espaçamento (grade de 4dp). Use via `FTrybeTheme.spacing` em vez de valores `dp` soltos. */
@Immutable
data class FTrybeSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
)

/** Tamanhos fixos de elementos (ícones, avatar, alvo de toque). Use via `FTrybeTheme.sizes`. */
@Immutable
data class FTrybeSizes(
    val iconSmall: Dp = 20.dp,
    val iconMedium: Dp = 24.dp,
    val iconLarge: Dp = 48.dp,
    val avatar: Dp = 96.dp,
    /** Área de toque mínima recomendada pelas diretrizes de acessibilidade. */
    val minTouchTarget: Dp = 48.dp,
)

internal val FTrybeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

internal val LocalFTrybeSpacing = staticCompositionLocalOf { FTrybeSpacing() }
internal val LocalFTrybeSizes = staticCompositionLocalOf { FTrybeSizes() }
