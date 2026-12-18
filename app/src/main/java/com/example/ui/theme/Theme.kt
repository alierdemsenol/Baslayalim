/*
 * Başlayalım
 * Copyright (C) 2026 Ali Erdem Şenol
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalAnimationsEnabled = staticCompositionLocalOf { true }
val LocalUserTrack = staticCompositionLocalOf { "" }

private val LightColorScheme = lightColorScheme(
    primary = MinimalPrimary,
    onPrimary = MinimalOnPrimary,
    primaryContainer = MinimalPrimaryContainer,
    onPrimaryContainer = MinimalOnPrimaryContainer,
    secondary = MinimalSecondary,
    onSecondary = MinimalOnSecondary,
    secondaryContainer = MinimalSecondaryContainer,
    onSecondaryContainer = MinimalOnSecondaryContainer,
    tertiary = MinimalTertiary,
    onTertiary = MinimalOnTertiary,
    tertiaryContainer = MinimalTertiaryContainer,
    onTertiaryContainer = MinimalOnTertiaryContainer,
    background = MinimalBackground,
    onBackground = MinimalOnSurface,
    surface = MinimalSurface,
    onSurface = MinimalOnSurface,
    surfaceVariant = MinimalSurfaceVariant,
    onSurfaceVariant = MinimalOnSurfaceVariant,
    outline = MinimalOutline,
    outlineVariant = MinimalOutlineVariant,
    error = MinimalError,
    onError = MinimalOnError,
    errorContainer = MinimalErrorContainer,
    onErrorContainer = MinimalOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = MinimalDarkPrimary,
    onPrimary = MinimalDarkOnPrimary,
    primaryContainer = MinimalDarkPrimaryContainer,
    onPrimaryContainer = MinimalDarkOnPrimaryContainer,
    secondary = MinimalDarkSecondary,
    onSecondary = MinimalDarkOnSecondary,
    secondaryContainer = MinimalDarkSecondaryContainer,
    onSecondaryContainer = MinimalDarkOnSecondaryContainer,
    tertiary = MinimalDarkTertiary,
    onTertiary = MinimalDarkOnTertiary,
    tertiaryContainer = MinimalDarkTertiaryContainer,
    onTertiaryContainer = MinimalDarkOnTertiaryContainer,
    background = MinimalDarkBackground,
    onBackground = MinimalDarkOnSurface,
    surface = MinimalDarkSurface,
    onSurface = MinimalDarkOnSurface,
    surfaceVariant = MinimalDarkSurfaceVariant,
    onSurfaceVariant = MinimalDarkOnSurfaceVariant,
    outline = MinimalDarkOutline,
    outlineVariant = MinimalDarkOutlineVariant,
    error = Color(0xFFFF5252),
    onError = Color.White,
    errorContainer = Color(0xFF5C0E14),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val PitchBlackColorScheme = darkColorScheme(
    primary = MinimalDarkPrimary,
    onPrimary = MinimalDarkOnPrimary,
    primaryContainer = MinimalPitchBlackPrimaryContainer,
    onPrimaryContainer = MinimalDarkOnPrimaryContainer,
    secondary = MinimalDarkSecondary,
    onSecondary = MinimalDarkOnSecondary,
    secondaryContainer = MinimalPitchBlackSecondaryContainer,
    onSecondaryContainer = MinimalDarkOnSecondaryContainer,
    tertiary = MinimalDarkTertiary,
    onTertiary = MinimalDarkOnTertiary,
    tertiaryContainer = MinimalPitchBlackTertiaryContainer,
    onTertiaryContainer = MinimalDarkOnTertiaryContainer,
    background = MinimalPitchBlackBackground,
    onBackground = MinimalPitchBlackOnSurface,
    surface = MinimalPitchBlackSurface,
    onSurface = MinimalPitchBlackOnSurface,
    surfaceVariant = MinimalPitchBlackSurfaceVariant,
    onSurfaceVariant = MinimalPitchBlackOnSurfaceVariant,
    outline = MinimalDarkOutline,
    outlineVariant = MinimalPitchBlackOutlineVariant,
    error = Color(0xFFFF5252),
    onError = Color.White,
    errorContainer = Color(0xFF4D080D),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun YKSOdakTheme(
    themeMode: String = "SYSTEM",
    accentColorHex: String = "#FF2D75",
    pitchBlackDark: Boolean = false,
    animationsEnabled: Boolean = true,
    userTrack: String = "",
    darkTheme: Boolean = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    },
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = androidx.compose.runtime.remember(darkTheme, dynamicColor, pitchBlackDark, accentColorHex) {
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> null
            darkTheme && pitchBlackDark -> PitchBlackColorScheme
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }
    } ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalAnimationsEnabled provides animationsEnabled,
        LocalUserTrack provides userTrack
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
