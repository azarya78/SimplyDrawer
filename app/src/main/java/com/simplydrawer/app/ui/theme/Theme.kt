package com.simplydrawer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.simplydrawer.app.data.AccentPreset

@Composable
fun SimplyDrawerTheme(
    accentPreset: AccentPreset,
    content: @Composable () -> Unit
) {
    val accentColor = Color(accentPreset.colorHex)
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color(0xFF0A0D12),
        background = Color.Transparent,
        surface = Color(0xFF101319),
        surfaceVariant = Color(0xFF1A1F29),
        onSurface = Color(0xFFF3F4F6),
        onSurfaceVariant = Color(0xFF9CA3AF),
        outline = Color(0x26FFFFFF)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
