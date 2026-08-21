package com.camera.qrscanner.barcode.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// App luôn chạy Fixed Dark Mode theo docs/03_STYLE_APP.md §0 — không đổi theo hệ thống.
private val AppColors = darkColorScheme(
    primary = PrimaryAccent,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    secondary = TransferOrange,
    tertiary = BalanceBlue,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = DividerColor,
    outlineVariant = DividerColor,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = AppTypography,
        content = content,
    )
}
