package com.oddrelay.altitude.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = AuroraPrimaryDark,
    onPrimary = AuroraOnPrimaryDark,
    primaryContainer = AuroraPrimaryContainerDark,
    onPrimaryContainer = AuroraOnPrimaryContainerDark,
    secondary = AuroraSecondaryDark,
    onSecondary = AuroraOnSecondaryDark,
    secondaryContainer = AuroraSecondaryContainerDark,
    onSecondaryContainer = AuroraOnSecondaryContainerDark,
    tertiary = AuroraTertiaryDark,
    onTertiary = AuroraOnTertiaryDark,
    tertiaryContainer = AuroraTertiaryContainerDark,
    onTertiaryContainer = AuroraOnTertiaryContainerDark,
    background = AuroraBackgroundDark,
    onBackground = AuroraOnBackgroundDark,
    surface = AuroraSurfaceDark,
    onSurface = AuroraOnSurfaceDark,
    surfaceVariant = AuroraSurfaceVariantDark,
    onSurfaceVariant = AuroraOnSurfaceVariantDark,
    surfaceContainerLowest = AuroraSurfaceContainerLowestDark,
    surfaceContainerLow = AuroraSurfaceContainerLowDark,
    surfaceContainer = AuroraSurfaceContainerDark,
    surfaceContainerHigh = AuroraSurfaceContainerHighDark,
    surfaceContainerHighest = AuroraSurfaceContainerHighestDark,
    outline = AuroraOutlineDark,
    outlineVariant = AuroraOutlineVariantDark,
    error = AuroraError,
    onError = AuroraOnError,
    errorContainer = AuroraErrorContainer,
    onErrorContainer = AuroraOnErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = AuroraPrimaryLight,
    onPrimary = AuroraOnPrimaryLight,
    primaryContainer = AuroraPrimaryContainerLight,
    onPrimaryContainer = AuroraOnPrimaryContainerLight,
    secondary = AuroraSecondaryLight,
    onSecondary = AuroraOnSecondaryLight,
    secondaryContainer = AuroraSecondaryContainerLight,
    onSecondaryContainer = AuroraOnSecondaryContainerLight,
    tertiary = AuroraTertiaryLight,
    onTertiary = AuroraOnTertiaryLight,
    tertiaryContainer = AuroraTertiaryContainerLight,
    onTertiaryContainer = AuroraOnTertiaryContainerLight,
    background = AuroraBackgroundLight,
    onBackground = AuroraOnBackgroundLight,
    surface = AuroraSurfaceLight,
    onSurface = AuroraOnSurfaceLight,
    surfaceVariant = AuroraSurfaceVariantLight,
    onSurfaceVariant = AuroraOnSurfaceVariantLight,
    surfaceContainerLowest = AuroraSurfaceContainerLowestLight,
    surfaceContainerLow = AuroraSurfaceContainerLowLight,
    surfaceContainer = AuroraSurfaceContainerLight,
    surfaceContainerHigh = AuroraSurfaceContainerHighLight,
    surfaceContainerHighest = AuroraSurfaceContainerHighestLight,
    outline = AuroraOutlineLight,
    outlineVariant = AuroraOutlineVariantLight,
    error = AuroraErrorLight,
    onError = AuroraOnErrorLight,
    errorContainer = AuroraErrorContainerLight,
    onErrorContainer = AuroraOnErrorContainerLight
)

@Composable
fun AltitudeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

