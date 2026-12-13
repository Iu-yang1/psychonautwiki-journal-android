/*
 * Copyright (c) 2022. Isaak Hanimann.
 * This file is part of PsychonautWiki Journal.
 *
 * PsychonautWiki Journal is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at
 * your option) any later version.
 *
 * PsychonautWiki Journal is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with PsychonautWiki Journal.  If not, see https://www.gnu.org/licenses/gpl-3.0.en.html.
 */

package com.isaakhanimann.journal.ui.theme


import android.app.ActivityManager
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp


private val LightColors = lightColorScheme(
    primary = Color(0xFF006B68),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCBECE7),
    onPrimaryContainer = Color(0xFF004D49),
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    errorContainer = md_theme_light_errorContainer,
    onError = md_theme_light_onError,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = Color(0xFFF5F8F7),
    onBackground = Color(0xFF182525),
    surface = Color.White,
    onSurface = Color(0xFF182525),
    surfaceVariant = Color(0xFFDFE9E6),
    onSurfaceVariant = Color(0xFF405450),
    outline = Color(0xFF6D827E),
    inverseOnSurface = md_theme_light_inverseOnSurface,
    inverseSurface = md_theme_light_inverseSurface,
    inversePrimary = md_theme_light_inversePrimary,
    surfaceTint = Color(0xFF006B68),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F8F7),
    surfaceContainer = Color(0xFFEBF1EF),
    surfaceContainerHigh = Color(0xFFE5EDEA),
    surfaceContainerHighest = Color(0xFFDFE9E6),
    outlineVariant = Color(0xFFC8D7D3),
    scrim = md_theme_light_scrim,
)


private val DarkColors = darkColorScheme(
    primary = Color(0xFF79D9CA),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF174D47),
    onPrimaryContainer = Color(0xFFB2F0E7),
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error = md_theme_dark_error,
    errorContainer = md_theme_dark_errorContainer,
    onError = md_theme_dark_onError,
    onErrorContainer = md_theme_dark_onErrorContainer,
    background = Color(0xFF101918),
    onBackground = Color(0xFFE1EAE8),
    surface = Color(0xFF15201F),
    onSurface = Color(0xFFE1EAE8),
    surfaceVariant = Color(0xFF293B38),
    onSurfaceVariant = Color(0xFFB9CCC7),
    outline = Color(0xFF8DA7A1),
    inverseOnSurface = md_theme_dark_inverseOnSurface,
    inverseSurface = md_theme_dark_inverseSurface,
    inversePrimary = md_theme_dark_inversePrimary,
    surfaceTint = Color(0xFF79D9CA),
    surfaceContainerLowest = Color(0xFF101918),
    surfaceContainerLow = Color(0xFF192624),
    surfaceContainer = Color(0xFF1E2C2A),
    surfaceContainerHigh = Color(0xFF243432),
    surfaceContainerHighest = Color(0xFF293B38),
    outlineVariant = Color(0xFF405653),
    scrim = md_theme_dark_scrim,
)

val horizontalPadding = 16.dp
val verticalPaddingCards = 6.dp
val minimumTouchTargetHeight = 48.dp

private val defaultTypography = Typography()
private val journalTypography = defaultTypography.copy(
    titleLarge = defaultTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = defaultTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = defaultTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = defaultTypography.labelMedium.copy(fontFeatureSettings = "tnum"),
    labelSmall = defaultTypography.labelSmall.copy(fontFeatureSettings = "tnum")
)
private val journalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

internal val LocalJournalReducedMotion = staticCompositionLocalOf { false }
internal const val JournalPressMillis = 100
internal const val JournalTabMillis = 140
internal const val JournalPageMillis = 220
internal const val JournalHighlightMillis = 240

@Composable
fun JournalTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        context.getSystemService(ActivityManager::class.java)?.isLowRamDevice == true
    }
    val isDarkTheme = isSystemInDarkTheme()
    val useDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = if (useDynamic) {
        if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (isDarkTheme) DarkColors else LightColors
    }
    CompositionLocalProvider(LocalJournalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = journalTypography,
            shapes = journalShapes,
            content = content
        )
    }
}
