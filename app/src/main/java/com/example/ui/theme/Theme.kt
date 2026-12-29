package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val KushinagarColorScheme = darkColorScheme(
    primary = SacredGold,
    onPrimary = BanyanDeep,
    primaryContainer = BanyanContainer,
    onPrimaryContainer = SacredGoldLight,
    secondary = SaffronAccent,
    onSecondary = BanyanDeep,
    background = BanyanDeep,
    onBackground = IvoryText,
    surface = BanyanSurface,
    onSurface = IvoryText,
    surfaceVariant = BanyanContainer,
    onSurfaceVariant = IvoryMuted,
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KushinagarColorScheme,
        typography = Typography,
        content = content,
    )
}
