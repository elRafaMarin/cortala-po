package cl.raphology.cortala.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = ShieldPrimaryLight,
    onPrimary = ShieldOnPrimaryLight,
    primaryContainer = ShieldPrimaryContainerLight,
    onPrimaryContainer = ShieldOnPrimaryContainerLight,
    secondary = ShieldSecondaryLight,
    onSecondary = ShieldOnSecondaryLight,
    secondaryContainer = ShieldSecondaryContainerLight,
    onSecondaryContainer = ShieldOnSecondaryContainerLight,
    tertiary = ShieldTertiaryLight,
    onTertiary = ShieldOnTertiaryLight,
    tertiaryContainer = ShieldTertiaryContainerLight,
    onTertiaryContainer = ShieldOnTertiaryContainerLight,
    background = ShieldBackgroundLight,
    onBackground = ShieldOnBackgroundLight,
    surface = ShieldSurfaceLight,
    onSurface = ShieldOnSurfaceLight,
    surfaceVariant = ShieldSurfaceVariantLight,
    onSurfaceVariant = ShieldOnSurfaceVariantLight,
    outline = ShieldOutlineLight,
    outlineVariant = ShieldOutlineVariantLight,
    error = ShieldErrorLight,
    onError = ShieldOnErrorLight,
    errorContainer = ShieldErrorContainerLight,
    onErrorContainer = ShieldOnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = ShieldPrimaryDark,
    onPrimary = ShieldOnPrimaryDark,
    primaryContainer = ShieldPrimaryContainerDark,
    onPrimaryContainer = ShieldOnPrimaryContainerDark,
    secondary = ShieldSecondaryDark,
    onSecondary = ShieldOnSecondaryDark,
    secondaryContainer = ShieldSecondaryContainerDark,
    onSecondaryContainer = ShieldOnSecondaryContainerDark,
    tertiary = ShieldTertiaryDark,
    onTertiary = ShieldOnTertiaryDark,
    tertiaryContainer = ShieldTertiaryContainerDark,
    onTertiaryContainer = ShieldOnTertiaryContainerDark,
    background = ShieldBackgroundDark,
    onBackground = ShieldOnBackgroundDark,
    surface = ShieldSurfaceDark,
    onSurface = ShieldOnSurfaceDark,
    surfaceVariant = ShieldSurfaceVariantDark,
    onSurfaceVariant = ShieldOnSurfaceVariantDark,
    outline = ShieldOutlineDark,
    outlineVariant = ShieldOutlineVariantDark,
    error = ShieldErrorDark,
    onError = ShieldOnErrorDark,
    errorContainer = ShieldErrorContainerDark,
    onErrorContainer = ShieldOnErrorContainerDark
)

@Composable
fun CortalaPoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CortalaTypography,
        content = content
    )
}
