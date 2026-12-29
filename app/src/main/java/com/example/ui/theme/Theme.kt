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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.preferences.UserPreferences

val LocalAnimationsEnabled = staticCompositionLocalOf { true }
val LocalUserTrack = staticCompositionLocalOf { "" }
val LocalThemePalette = staticCompositionLocalOf { UserPreferences.PALETTE_MATERIAL }
val LocalIsDarkThemeActive = staticCompositionLocalOf { false }

private val MaterialLightColorScheme = lightColorScheme(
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
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF4F7),
    surfaceContainer = Color(0xFFFCEEF2),
    surfaceContainerHigh = Color(0xFFF8E6EC),
    surfaceContainerHighest = Color(0xFFF2DDE5),
    outline = MinimalOutline,
    outlineVariant = MinimalOutlineVariant,
    error = MinimalError,
    onError = MinimalOnError,
    errorContainer = MinimalErrorContainer,
    onErrorContainer = MinimalOnErrorContainer
)

private val MaterialDarkColorScheme = darkColorScheme(
    primary = MinimalDarkPrimary,
    onPrimary = MinimalDarkOnPrimary,
    primaryContainer = MinimalPureBlackPrimaryContainer,
    onPrimaryContainer = MinimalDarkOnPrimaryContainer,
    secondary = MinimalDarkSecondary,
    onSecondary = MinimalDarkOnSecondary,
    secondaryContainer = MinimalPureBlackSecondaryContainer,
    onSecondaryContainer = MinimalDarkOnSecondaryContainer,
    tertiary = MinimalDarkTertiary,
    onTertiary = MinimalDarkOnTertiary,
    tertiaryContainer = MinimalPureBlackTertiaryContainer,
    onTertiaryContainer = MinimalDarkOnTertiaryContainer,
    background = MinimalPureBlackBackground,
    onBackground = MinimalPureBlackOnSurface,
    surface = MinimalPureBlackSurface,
    onSurface = MinimalPureBlackOnSurface,
    surfaceVariant = MinimalPureBlackSurfaceVariant,
    onSurfaceVariant = MinimalPureBlackOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080507),
    surfaceContainer = Color(0xFF100B0E),
    surfaceContainerHigh = Color(0xFF181014),
    surfaceContainerHighest = Color(0xFF22171D),
    outline = MinimalDarkOutline,
    outlineVariant = MinimalPureBlackOutlineVariant,
    error = Color(0xFFFF5252),
    onError = Color.White,
    errorContainer = Color(0xFF4D080D),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val SubyeColorScheme = lightColorScheme(
    primary = SubyePrimary,
    onPrimary = SubyeOnPrimary,
    primaryContainer = SubyePrimaryContainer,
    onPrimaryContainer = SubyeOnPrimaryContainer,
    secondary = SubyeSecondary,
    onSecondary = SubyeOnSecondary,
    secondaryContainer = SubyeSecondaryContainer,
    onSecondaryContainer = SubyeOnSecondaryContainer,
    tertiary = SubyeTertiary,
    onTertiary = SubyeOnTertiary,
    tertiaryContainer = SubyeTertiaryContainer,
    onTertiaryContainer = SubyeOnTertiaryContainer,
    background = SubyeBackground,
    onBackground = SubyeOnSurface,
    surface = SubyeSurface,
    onSurface = SubyeOnSurface,
    surfaceVariant = SubyeSurfaceVariant,
    onSurfaceVariant = SubyeOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFDFBF7),
    surfaceContainerLow = Color(0xFFF6F2EA),
    surfaceContainer = Color(0xFFF2ECE0),
    surfaceContainerHigh = SubyeSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFE9E0D1),
    outline = SubyeOutline,
    outlineVariant = SubyeOutlineVariant,
    error = Color(0xFFB33A2E),
    onError = Color(0xFFFFFBF5),
    errorContainer = Color(0xFFF5D8D3),
    onErrorContainer = Color(0xFF47110B)
)

private val GokceColorScheme = lightColorScheme(
    primary = GokcePrimary,
    onPrimary = GokceOnPrimary,
    primaryContainer = GokcePrimaryContainer,
    onPrimaryContainer = GokceOnPrimaryContainer,
    secondary = GokceSecondary,
    onSecondary = GokceOnSecondary,
    secondaryContainer = GokceSecondaryContainer,
    onSecondaryContainer = GokceOnSecondaryContainer,
    tertiary = GokceTertiary,
    onTertiary = GokceOnTertiary,
    tertiaryContainer = GokceTertiaryContainer,
    onTertiaryContainer = GokceOnTertiaryContainer,
    background = GokceBackground,
    onBackground = GokceOnSurface,
    surface = GokceSurface,
    onSurface = GokceOnSurface,
    surfaceVariant = GokceSurfaceVariant,
    onSurfaceVariant = GokceOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F9FE),
    surfaceContainer = Color(0xFFEDF4FB),
    surfaceContainerHigh = GokceSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFDEEBF7),
    outline = GokceOutline,
    outlineVariant = GokceOutlineVariant,
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val AyderColorScheme = lightColorScheme(
    primary = AyderPrimary,
    onPrimary = AyderOnPrimary,
    primaryContainer = AyderPrimaryContainer,
    onPrimaryContainer = AyderOnPrimaryContainer,
    secondary = AyderSecondary,
    onSecondary = AyderOnSecondary,
    secondaryContainer = AyderSecondaryContainer,
    onSecondaryContainer = AyderOnSecondaryContainer,
    tertiary = AyderTertiary,
    onTertiary = AyderOnTertiary,
    tertiaryContainer = AyderTertiaryContainer,
    onTertiaryContainer = AyderOnTertiaryContainer,
    background = AyderBackground,
    onBackground = AyderOnSurface,
    surface = AyderSurface,
    onSurface = AyderOnSurface,
    surfaceVariant = AyderSurfaceVariant,
    onSurfaceVariant = AyderOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F8F4),
    surfaceContainer = Color(0xFFECF4EE),
    surfaceContainerHigh = AyderSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFDAE9DE),
    outline = AyderOutline,
    outlineVariant = AyderOutlineVariant,
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val BozkirColorScheme = lightColorScheme(
    primary = BozkirPrimary,
    onPrimary = BozkirOnPrimary,
    primaryContainer = BozkirPrimaryContainer,
    onPrimaryContainer = BozkirOnPrimaryContainer,
    secondary = BozkirSecondary,
    onSecondary = BozkirOnSecondary,
    secondaryContainer = BozkirSecondaryContainer,
    onSecondaryContainer = BozkirOnSecondaryContainer,
    tertiary = BozkirTertiary,
    onTertiary = BozkirOnTertiary,
    tertiaryContainer = BozkirTertiaryContainer,
    onTertiaryContainer = BozkirOnTertiaryContainer,
    background = BozkirBackground,
    onBackground = BozkirOnSurface,
    surface = BozkirSurface,
    onSurface = BozkirOnSurface,
    surfaceVariant = BozkirSurfaceVariant,
    onSurfaceVariant = BozkirOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFEFB),
    surfaceContainerLow = Color(0xFFFFF8EC),
    surfaceContainer = Color(0xFFFDF2DE),
    surfaceContainerHigh = BozkirSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFF5E3C2),
    outline = BozkirOutline,
    outlineVariant = BozkirOutlineVariant,
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val SubyeDarkColorScheme = darkColorScheme(
    primary = SubyeDarkPrimary,
    onPrimary = SubyeDarkOnPrimary,
    primaryContainer = Color(0xFF38261B),
    onPrimaryContainer = SubyeDarkOnPrimaryContainer,
    secondary = SubyeDarkSecondary,
    onSecondary = SubyeDarkOnSecondary,
    secondaryContainer = Color(0xFF2D2118),
    onSecondaryContainer = SubyeDarkOnSecondaryContainer,
    tertiary = SubyeDarkTertiary,
    onTertiary = SubyeDarkOnTertiary,
    tertiaryContainer = Color(0xFF291F18),
    onTertiaryContainer = SubyeDarkOnTertiaryContainer,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0A0806),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1A1510),
    onSurfaceVariant = SubyeDarkOnSurfaceVariant,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF070504),
    surfaceContainer = Color(0xFF100C09),
    surfaceContainerHigh = Color(0xFF18130E),
    surfaceContainerHighest = Color(0xFF211A14),
    outline = SubyeDarkOutline,
    outlineVariant = Color(0xFF3A2F27),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF47110B),
    errorContainer = Color(0xFF5C211B),
    onErrorContainer = Color(0xFFF5D8D3)
)

private val GokceDarkColorScheme = darkColorScheme(
    primary = GokceDarkPrimary,
    onPrimary = GokceDarkOnPrimary,
    primaryContainer = Color(0xFF0E2F49),
    onPrimaryContainer = GokceDarkOnPrimaryContainer,
    secondary = GokceDarkSecondary,
    onSecondary = GokceDarkOnSecondary,
    secondaryContainer = Color(0xFF122633),
    onSecondaryContainer = GokceDarkOnSecondaryContainer,
    tertiary = GokceDarkTertiary,
    onTertiary = GokceDarkOnTertiary,
    tertiaryContainer = Color(0xFF102430),
    onTertiaryContainer = GokceDarkOnTertiaryContainer,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF050A0E),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF0F1821),
    onSurfaceVariant = GokceDarkOnSurfaceVariant,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF04070A),
    surfaceContainer = Color(0xFF091017),
    surfaceContainerHigh = Color(0xFF101A24),
    surfaceContainerHighest = Color(0xFF172431),
    outline = GokceDarkOutline,
    outlineVariant = Color(0xFF223545),
    error = Color(0xFFFF5252),
    onError = Color.White,
    errorContainer = Color(0xFF5C0E14),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AyderDarkColorScheme = darkColorScheme(
    primary = AyderDarkPrimary,
    onPrimary = AyderDarkOnPrimary,
    primaryContainer = Color(0xFF123422),
    onPrimaryContainer = AyderDarkOnPrimaryContainer,
    secondary = AyderDarkSecondary,
    onSecondary = AyderDarkOnSecondary,
    secondaryContainer = Color(0xFF15291E),
    onSecondaryContainer = AyderDarkOnSecondaryContainer,
    tertiary = AyderDarkTertiary,
    onTertiary = AyderDarkOnTertiary,
    tertiaryContainer = Color(0xFF102A24),
    onTertiaryContainer = AyderDarkOnTertiaryContainer,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF050A07),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF0F1913),
    onSurfaceVariant = AyderDarkOnSurfaceVariant,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF040705),
    surfaceContainer = Color(0xFF09100C),
    surfaceContainerHigh = Color(0xFF101A14),
    surfaceContainerHighest = Color(0xFF17241C),
    outline = AyderDarkOutline,
    outlineVariant = Color(0xFF22362A),
    error = Color(0xFFFF5252),
    onError = Color.White,
    errorContainer = Color(0xFF5C0E14),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val BozkirDarkColorScheme = darkColorScheme(
    primary = BozkirDarkPrimary,
    onPrimary = BozkirDarkOnPrimary,
    primaryContainer = Color(0xFF42240B),
    onPrimaryContainer = BozkirDarkOnPrimaryContainer,
    secondary = BozkirDarkSecondary,
    onSecondary = BozkirDarkOnSecondary,
    secondaryContainer = Color(0xFF33200B),
    onSecondaryContainer = BozkirDarkOnSecondaryContainer,
    tertiary = BozkirDarkTertiary,
    onTertiary = BozkirDarkOnTertiary,
    tertiaryContainer = Color(0xFF2F200C),
    onTertiaryContainer = BozkirDarkOnTertiaryContainer,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0A0704),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1B140C),
    onSurfaceVariant = BozkirDarkOnSurfaceVariant,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF070503),
    surfaceContainer = Color(0xFF100C07),
    surfaceContainerHigh = Color(0xFF19130B),
    surfaceContainerHighest = Color(0xFF231A0F),
    outline = BozkirDarkOutline,
    outlineVariant = Color(0xFF3C2D1A),
    error = Color(0xFFFF5252),
    onError = Color.White,
    errorContainer = Color(0xFF5C0E14),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun YKSOdakTheme(
    themePalette: String = UserPreferences.PALETTE_MATERIAL,
    themeMode: String = "SYSTEM",
    accentColorHex: String = UserPreferences.UNIFIED_MATERIAL_HEX,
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
    val isEffectiveDark = darkTheme
    val colorScheme = remember(themePalette, isEffectiveDark, dynamicColor, accentColorHex) {
        when (themePalette) {
            UserPreferences.PALETTE_SUBYE -> if (isEffectiveDark) SubyeDarkColorScheme else SubyeColorScheme
            UserPreferences.PALETTE_GOKCE -> if (isEffectiveDark) GokceDarkColorScheme else GokceColorScheme
            UserPreferences.PALETTE_AYDER -> if (isEffectiveDark) AyderDarkColorScheme else AyderColorScheme
            UserPreferences.PALETTE_BOZKIR -> if (isEffectiveDark) BozkirDarkColorScheme else BozkirColorScheme
            else -> when {
                dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> null
                isEffectiveDark -> MaterialDarkColorScheme
                else -> MaterialLightColorScheme
            }
        }
    } ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        if (isEffectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else MaterialLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isEffectiveDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isEffectiveDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAnimationsEnabled provides animationsEnabled,
        LocalUserTrack provides userTrack,
        LocalThemePalette provides themePalette,
        LocalIsDarkThemeActive provides isEffectiveDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
