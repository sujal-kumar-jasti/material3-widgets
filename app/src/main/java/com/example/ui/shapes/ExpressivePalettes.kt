package com.example.ui.shapes

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color

data class PixelPalette(
    val id: String,
    val label: String,
    val surface: Color,
    val surfaceAlt: Color,
    val accent: Color,
    val accentSecondary: Color,
    val ink: Color,
    val inkMuted: Color,
    val wallpaperTop: Color,
    val wallpaperMid: Color,
    val wallpaperBottom: Color,
    val sunColor: Color = Color(0xFFFFCA28),
    val cloudColor: Color = Color(0xFFFDFEFE),
)

object PixelPalettes {
    val systemPlaceholder = PixelPalette(
        id = "system",
        label = "System Wallpaper",
        surface = Color(0xFFEAE5F0),
        surfaceAlt = Color(0xFFDAD1E8),
        accent = Color(0xFF6750A4),
        accentSecondary = Color(0xFFD0BCFF),
        ink = Color(0xFF1D1B20),
        inkMuted = Color(0xFF49454F),
        wallpaperTop = Color(0xFFD6CBE6),
        wallpaperMid = Color(0xFFEDE8F2),
        wallpaperBottom = Color(0xFFCDE0DC),
    )

    val pastel = PixelPalette(
        id = "pastel",
        label = "Pixel Pastel",
        surface = Color(0xFFF3ECE6),
        surfaceAlt = Color(0xFFE7DAF2),
        accent = Color(0xFF7B4DA8),
        accentSecondary = Color(0xFFD5EFF2),
        ink = Color(0xFF281D2E),
        inkMuted = Color(0xFF63546B),
        wallpaperTop = Color(0xFFD7C8E8),
        wallpaperMid = Color(0xFFF1DCE2),
        wallpaperBottom = Color(0xFFCDE6E4),
    )

    val cream = PixelPalette(
        id = "cream",
        label = "Soft Cream",
        surface = Color(0xFFF6EFE9),
        surfaceAlt = Color(0xFFEAE0D6),
        accent = Color(0xFF9C4A43),
        accentSecondary = Color(0xFFFFDFC4),
        ink = Color(0xFF3E2926),
        inkMuted = Color(0xFF785E5A),
        wallpaperTop = Color(0xFFEEDCC8),
        wallpaperMid = Color(0xFFF6EFE9),
        wallpaperBottom = Color(0xFFD9E6DC),
    )

    val plum = PixelPalette(
        id = "plum",
        label = "Deep Plum",
        surface = Color(0xFF2C2338),
        surfaceAlt = Color(0xFF3D314D),
        accent = Color(0xFFE1B8FF),
        accentSecondary = Color(0xFF6E4B8E),
        ink = Color(0xFFF7EFFF),
        inkMuted = Color(0xFFC9B4DE),
        wallpaperTop = Color(0xFF473759),
        wallpaperMid = Color(0xFF2A2135),
        wallpaperBottom = Color(0xFF191F2D),
    )

    val sage = PixelPalette(
        id = "sage",
        label = "Mint Sage",
        surface = Color(0xFF1F3834),
        surfaceAlt = Color(0xFF2D5049),
        accent = Color(0xFF8BE8C9),
        accentSecondary = Color(0xFFF6C177),
        ink = Color(0xFFF2FBF7),
        inkMuted = Color(0xFFB3D5CA),
        wallpaperTop = Color(0xFF2C5B52),
        wallpaperMid = Color(0xFF1B3330),
        wallpaperBottom = Color(0xFF102221),
    )

    val obsidian = PixelPalette(
        id = "obsidian",
        label = "Obsidian",
        surface = Color(0xFF1E2228),
        surfaceAlt = Color(0xFF2B313B),
        accent = Color(0xFF7ED6FF),
        accentSecondary = Color(0xFFD0BCFF),
        ink = Color(0xFFF4F7FA),
        inkMuted = Color(0xFFA9B4C2),
        wallpaperTop = Color(0xFF27303F),
        wallpaperMid = Color(0xFF181C22),
        wallpaperBottom = Color(0xFF0E1318),
    )

    val all: List<PixelPalette> = listOf(systemPlaceholder, pastel, cream, plum, sage, obsidian)

    /**
     * Reads live Material You colors extracted from the user's current Android wallpaper (API 31+).
     * Falls back gracefully to pastel/plum based on night mode on API < 31.
     */
    fun fromSystemDynamic(context: Context): PixelPalette {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scheme = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            val surface = runCatching {
                Color(androidx.core.content.ContextCompat.getColor(context, com.example.R.color.widget_sys_surface))
            }.getOrDefault(scheme.secondaryContainer)
            val surfaceAlt = runCatching {
                Color(androidx.core.content.ContextCompat.getColor(context, com.example.R.color.widget_sys_surface_alt))
            }.getOrDefault(scheme.tertiaryContainer)
            val accent = runCatching {
                Color(androidx.core.content.ContextCompat.getColor(context, com.example.R.color.widget_sys_accent))
            }.getOrDefault(scheme.primary)
            val accentSecondary = runCatching {
                Color(androidx.core.content.ContextCompat.getColor(context, com.example.R.color.widget_sys_accent_secondary))
            }.getOrDefault(scheme.tertiary)
            val ink = runCatching {
                Color(androidx.core.content.ContextCompat.getColor(context, com.example.R.color.widget_sys_ink))
            }.getOrDefault(scheme.onSecondaryContainer)
            val inkMuted = runCatching {
                Color(androidx.core.content.ContextCompat.getColor(context, com.example.R.color.widget_sys_ink_muted))
            }.getOrDefault(scheme.onSurfaceVariant)
            return PixelPalette(
                id = "system",
                label = "System Wallpaper",
                surface = surface,
                surfaceAlt = surfaceAlt,
                accent = accent,
                accentSecondary = accentSecondary,
                ink = ink,
                inkMuted = inkMuted,
                wallpaperTop = scheme.primaryContainer.copy(alpha = 0.82f),
                wallpaperMid = scheme.surfaceContainerHigh,
                wallpaperBottom = scheme.tertiaryContainer.copy(alpha = 0.85f),
            )
        }
        return (if (isDark) plum else pastel).copy(id = "system", label = "System Wallpaper")
    }

    fun resolve(id: String?, context: Context? = null): PixelPalette {
        val normalized = id?.lowercase()?.takeIf { it.isNotBlank() } ?: "system"
        if (normalized == "system" && context != null) {
            return fromSystemDynamic(context)
        }
        return all.firstOrNull { it.id.equals(normalized, ignoreCase = true) }
            ?: if (context != null) fromSystemDynamic(context) else systemPlaceholder
    }

    fun byId(id: String?): PixelPalette =
        all.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: systemPlaceholder
}
