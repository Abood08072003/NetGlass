package com.netglass.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class AppThemeId(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val swatchBg: Color,
    val swatch1: Color,
    val swatch2: Color,
) {
    AURORA("aurora", "أورورا", "Aurora", Color(0xFF070B14), Color(0xFF38BDF8), Color(0xFF6366F1)),
    OBSIDIAN("obsidian", "أوبسيديان", "Obsidian", Color(0xFF000000), Color(0xFF0A84FF), Color(0xFF30D158)),
    TELEMETRY("telemetry", "رادار تقني", "Telemetry", Color(0xFF0A0D0F), Color(0xFF10B981), Color(0xFFF59E0B)),
    DAYLIGHT("daylight", "نهاري", "Daylight", Color(0xFFF4F6FA), Color(0xFF2563EB), Color(0xFF0D9488)),
    SUNSET("sunset", "غروب", "Sunset", Color(0xFF120D14), Color(0xFFFB923C), Color(0xFFF43F5E)),
    BENTO("bento", "بنتو زمردي", "Bento", Color(0xFF061110), Color(0xFF2DD4BF), Color(0xFF10B981)),
    MATERIAL_YOU_DARK("you_dark", "Material You ليلي", "You Dark", Color(0xFF141218), Color(0xFFD0BCFF), Color(0xFFCCC2DC)),
    MATERIAL_YOU_LIGHT("you_light", "Material You نهاري", "You Light", Color(0xFFFEF7FF), Color(0xFF6750A4), Color(0xFF625B71));

    companion object {
        fun fromId(id: String): AppThemeId = entries.find { it.id == id } ?: AURORA
    }
}

@Immutable
data class NetGlassPalette(
    val bg: Color,
    val elev: Color,
    val card: Color,
    val cardBorder: Color,
    val text: Color,
    val textDim: Color,
    val dlColor: Color,
    val ulColor: Color,
    val accent: Color,
    val accentText: Color,
    val green: Color = Color(0xFF10B981),
    val amber: Color = Color(0xFFF59E0B),
    val danger: Color = Color(0xFFEF4444),
    val cardRadiusDp: Float = 16f,
    val barRadiusDp: Float = 5f,
    val isLight: Boolean = false,
)

val LocalNetGlassPalette = staticCompositionLocalOf {
    NetGlassPalette(
        bg = Color(0xFF070B14),
        elev = Color(0xFF0F172A),
        card = Color(0xFF121C30),
        cardBorder = Color(0x2E94A3B8),
        text = Color(0xFFF1F5F9),
        textDim = Color(0xFF94A3B8),
        dlColor = Color(0xFF6366F1),
        ulColor = Color(0xFF38BDF8),
        accent = Color(0xFF38BDF8),
        accentText = Color.White,
    )
}

@Composable
fun NetGlassTheme(
    themeId: AppThemeId,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val (m3Scheme, palette) = when (themeId) {
        AppThemeId.AURORA -> {
            val p = NetGlassPalette(
                bg = Color(0xFF070B14),
                elev = Color(0xFF0F172A),
                card = Color(0xFF111B2E),
                cardBorder = Color(0x2E94A3B8),
                text = Color(0xFFF1F5F9),
                textDim = Color(0xFF94A3B8),
                dlColor = Color(0xFF6366F1),
                ulColor = Color(0xFF38BDF8),
                accent = Color(0xFF38BDF8),
                accentText = Color(0xFF04131D),
                cardRadiusDp = 16f,
                barRadiusDp = 5f,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.dlColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
            ) to p
        }

        AppThemeId.OBSIDIAN -> {
            val p = NetGlassPalette(
                bg = Color(0xFF000000),
                elev = Color(0xFF111113),
                card = Color(0xFF141417),
                cardBorder = Color(0xFF26262A),
                text = Color(0xFFF5F5F7),
                textDim = Color(0xFFA1A1AA),
                dlColor = Color(0xFF0A84FF),
                ulColor = Color(0xFF30D158),
                accent = Color(0xFF0A84FF),
                accentText = Color.White,
                cardRadiusDp = 18f,
                barRadiusDp = 4f,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
            ) to p
        }

        AppThemeId.TELEMETRY -> {
            val p = NetGlassPalette(
                bg = Color(0xFF0A0D0F),
                elev = Color(0xFF11161B),
                card = Color(0xFF13191F),
                cardBorder = Color(0xFF26323D),
                text = Color(0xFFE2E8F0),
                textDim = Color(0xFF94A3B8),
                dlColor = Color(0xFF10B981),
                ulColor = Color(0xFFF59E0B),
                accent = Color(0xFF10B981),
                accentText = Color(0xFF052E16),
                cardRadiusDp = 8f,
                barRadiusDp = 2f,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
            ) to p
        }

        AppThemeId.DAYLIGHT -> {
            val p = NetGlassPalette(
                bg = Color(0xFFF4F6FA),
                elev = Color(0xFFFFFFFF),
                card = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE2E8F0),
                text = Color(0xFF0F172A),
                textDim = Color(0xFF475569),
                dlColor = Color(0xFF2563EB),
                ulColor = Color(0xFF0D9488),
                accent = Color(0xFF2563EB),
                accentText = Color.White,
                cardRadiusDp = 16f,
                barRadiusDp = 5f,
                isLight = true,
            )
            lightColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
            ) to p
        }

        AppThemeId.SUNSET -> {
            val p = NetGlassPalette(
                bg = Color(0xFF120D14),
                elev = Color(0xFF1B131F),
                card = Color(0xFF1E1522),
                cardBorder = Color(0x33FB923C),
                text = Color(0xFFFAF5F2),
                textDim = Color(0xFFC4B5B0),
                dlColor = Color(0xFFF97316),
                ulColor = Color(0xFFF43F5E),
                accent = Color(0xFFFB923C),
                accentText = Color(0xFF250B02),
                cardRadiusDp = 18f,
                barRadiusDp = 6f,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
            ) to p
        }

        AppThemeId.BENTO -> {
            val p = NetGlassPalette(
                bg = Color(0xFF061110),
                elev = Color(0xFF0B1A18),
                card = Color(0xFF0D1F1D),
                cardBorder = Color(0xFF193B36),
                text = Color(0xFFECFDF5),
                textDim = Color(0xFF99D5C9),
                dlColor = Color(0xFF14B8A6),
                ulColor = Color(0xFF34D399),
                accent = Color(0xFF2DD4BF),
                accentText = Color(0xFF042F2E),
                cardRadiusDp = 20f,
                barRadiusDp = 12f,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
            ) to p
        }

        AppThemeId.MATERIAL_YOU_DARK -> {
            val cs = if (supportsDynamic) dynamicDarkColorScheme(context) else darkColorScheme()
            val p = NetGlassPalette(
                bg = cs.background,
                elev = cs.surfaceContainer,
                card = cs.surfaceContainerHigh,
                cardBorder = cs.outlineVariant,
                text = cs.onSurface,
                textDim = cs.onSurfaceVariant,
                dlColor = cs.primary,
                ulColor = cs.tertiary,
                accent = cs.primary,
                accentText = cs.onPrimary,
                cardRadiusDp = 18f,
                barRadiusDp = 6f,
            )
            cs to p
        }

        AppThemeId.MATERIAL_YOU_LIGHT -> {
            val cs = if (supportsDynamic) dynamicLightColorScheme(context) else lightColorScheme()
            val p = NetGlassPalette(
                bg = cs.background,
                elev = cs.surfaceContainerLowest,
                card = cs.surfaceContainerLow,
                cardBorder = cs.outlineVariant,
                text = cs.onSurface,
                textDim = cs.onSurfaceVariant,
                dlColor = cs.primary,
                ulColor = cs.tertiary,
                accent = cs.primary,
                accentText = cs.onPrimary,
                cardRadiusDp = 18f,
                barRadiusDp = 6f,
                isLight = true,
            )
            cs to p
        }
    }

    val _unused = isSystemInDarkTheme()
    CompositionLocalProvider(LocalNetGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content,
        )
    }
}
