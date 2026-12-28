package id.nido.downloader.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class NidoSemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val isDark: Boolean
)

val LocalNidoSemanticColors = staticCompositionLocalOf {
    NidoSemanticColors(
        success = NidoSuccess,
        successContainer = NidoSuccessContainer,
        onSuccessContainer = NidoOnSuccessContainer,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = NidoPrimary,
    onPrimary = NidoOnPrimary,
    primaryContainer = NidoPrimaryContainer,
    onPrimaryContainer = NidoOnPrimaryContainer,
    secondary = NidoSecondary,
    onSecondary = NidoOnSecondary,
    secondaryContainer = NidoSecondaryContainer,
    onSecondaryContainer = NidoOnSecondaryContainer,
    tertiary = NidoTertiary,
    onTertiary = NidoOnTertiary,
    background = NidoSurface,
    onBackground = NidoOnSurface,
    surface = NidoSurface,
    onSurface = NidoOnSurface,
    surfaceVariant = NidoSurfaceContainerHigh,
    onSurfaceVariant = NidoOnSurfaceVariant,
    surfaceContainerLowest = NidoSurfaceContainer,
    surfaceContainerLow = NidoSurfaceContainer,
    surfaceContainer = NidoSurfaceContainer,
    surfaceContainerHigh = NidoSurfaceContainerHigh,
    surfaceContainerHighest = NidoSurfaceContainerHigh,
    outline = NidoOutline,
    outlineVariant = NidoOutlineVariant,
    error = NidoError,
    onError = NidoOnError,
    errorContainer = NidoErrorContainer,
    onErrorContainer = NidoOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = NidoDarkPrimary,
    onPrimary = NidoDarkOnPrimary,
    primaryContainer = NidoDarkPrimaryContainer,
    onPrimaryContainer = NidoDarkOnPrimaryContainer,
    secondary = NidoDarkSecondary,
    onSecondary = NidoDarkOnSecondary,
    secondaryContainer = NidoDarkSecondaryContainer,
    onSecondaryContainer = NidoDarkOnSecondaryContainer,
    tertiary = NidoDarkTertiary,
    onTertiary = NidoDarkOnTertiary,
    background = NidoDarkSurface,
    onBackground = NidoDarkOnSurface,
    surface = NidoDarkSurface,
    onSurface = NidoDarkOnSurface,
    surfaceVariant = NidoDarkSurfaceContainerHigh,
    onSurfaceVariant = NidoDarkOnSurfaceVariant,
    surfaceContainerLowest = NidoDarkSurface,
    surfaceContainerLow = NidoDarkSurfaceContainer,
    surfaceContainer = NidoDarkSurfaceContainer,
    surfaceContainerHigh = NidoDarkSurfaceContainerHigh,
    surfaceContainerHighest = NidoDarkSurfaceContainerHigh,
    outline = NidoDarkOutline,
    outlineVariant = NidoDarkOutlineVariant,
    error = NidoDarkError,
    onError = NidoDarkOnError,
    errorContainer = NidoDarkErrorContainer,
    onErrorContainer = NidoDarkOnErrorContainer
)

enum class NidoThemePreference {
    SYSTEM, LIGHT, DARK
}

@Composable
fun NidoTheme(
    themePreference: NidoThemePreference = NidoThemePreference.SYSTEM,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themePreference) {
        NidoThemePreference.SYSTEM -> systemDark
        NidoThemePreference.LIGHT -> false
        NidoThemePreference.DARK -> true
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) {
        NidoSemanticColors(
            success = NidoDarkSuccess,
            successContainer = NidoDarkSuccessContainer,
            onSuccessContainer = NidoDarkOnSuccessContainer,
            isDark = true
        )
    } else {
        NidoSemanticColors(
            success = NidoSuccess,
            successContainer = NidoSuccessContainer,
            onSuccessContainer = NidoOnSuccessContainer,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalNidoSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NidoTypography,
            shapes = NidoShapes,
            content = content
        )
    }
}
