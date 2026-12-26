package com.example.widgets

import android.content.Context
import androidx.glance.unit.ColorProvider
import com.example.R
import com.example.ui.shapes.PixelPalettes

/**
 * Provides resource-backed Glance ColorProviders when a widget uses "system" wallpaper colors
 * so Android 12+ launchers re-tint Glance widgets instantaneously (0 ms delay, zero app wake-up).
 * Falls back to explicit Color values when a user selects a custom per-widget palette.
 */
data class GlanceThemeTokens(
    val surface: ColorProvider,
    val surfaceAlt: ColorProvider,
    val accent: ColorProvider,
    val accentSecondary: ColorProvider,
    val ink: ColorProvider,
    val inkMuted: ColorProvider,
    val isSystem: Boolean,
)

object WidgetColorTokens {
    fun resolve(paletteId: String?, context: Context): GlanceThemeTokens {
        val id = paletteId?.takeIf { it.isNotBlank() } ?: "system"
        return if (id == "system") {
            GlanceThemeTokens(
                surface = ColorProvider(R.color.widget_sys_surface),
                surfaceAlt = ColorProvider(R.color.widget_sys_surface_alt),
                accent = ColorProvider(R.color.widget_sys_accent),
                accentSecondary = ColorProvider(R.color.widget_sys_accent_secondary),
                ink = ColorProvider(R.color.widget_sys_ink),
                inkMuted = ColorProvider(R.color.widget_sys_ink_muted),
                isSystem = true,
            )
        } else {
            val p = PixelPalettes.resolve(id, context)
            GlanceThemeTokens(
                surface = ColorProvider(p.surface),
                surfaceAlt = ColorProvider(p.surfaceAlt),
                accent = ColorProvider(p.accent),
                accentSecondary = ColorProvider(p.accentSecondary),
                ink = ColorProvider(p.ink),
                inkMuted = ColorProvider(p.inkMuted),
                isSystem = false,
            )
        }
    }
}
