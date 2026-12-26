package com.netglass.android.ui.theme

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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppThemeId(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val swatchBg: Color,
    val swatch1: Color,
    val swatch2: Color,
) {
    AUTO_SYSTEM("auto_system", "تلقائي (النظام)", "Auto (System)", Color(0xFF070B14), Color(0xFF00E5FF), Color(0xFF9333EA)),
    GLASS_AURORA("glass_aurora", "أورورا زجاجي", "Glass Aurora", Color(0xFF070B14), Color(0xFF00E5FF), Color(0xFF9333EA)),
    GLASS_DAYLIGHT("glass_daylight", "زجاجي نهاري", "Glass Daylight", Color(0xFFEFF4FB), Color(0xFF0284C7), Color(0xFF7C3AED)),
    OBSIDIAN("obsidian", "أوبسيديان OLED", "Obsidian OLED", Color(0xFF000000), Color(0xFF0A84FF), Color(0xFF30D158)),
    DAYLIGHT("daylight", "نهاري نقي", "Daylight Clean", Color(0xFFF4F6FA), Color(0xFF2563EB), Color(0xFF0D9488)),
    BENTO("bento", "زمردي", "Emerald", Color(0xFF061110), Color(0xFF2DD4BF), Color(0xFF10B981)),
    TELEMETRY("telemetry", "رادار تقني", "Telemetry", Color(0xFF0A0D0F), Color(0xFF10B981), Color(0xFFF59E0B)),
    SUNSET("sunset", "غروب", "Sunset", Color(0xFF120D14), Color(0xFFFB923C), Color(0xFFF43F5E)),
    MATERIAL_YOU("material_you", "Material You تلقائي", "Material You", Color(0xFF141218), Color(0xFFD0BCFF), Color(0xFF6750A4));

    companion object {
        fun fromId(id: String): AppThemeId = when (id) {
            "aurora" -> GLASS_AURORA
            "you_dark", "you_light" -> MATERIAL_YOU
            else -> entries.find { it.id == id } ?: AUTO_SYSTEM
        }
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
    val dlGradEnd: Color = dlColor,
    val ulGradEnd: Color = ulColor,
    val accent: Color,
    val accentText: Color,
    val bgGlow1: Color = Color.Transparent,
    val bgGlow2: Color = Color.Transparent,
    val useGlowStyle: Boolean = false,
    val green: Color = Color(0xFF10B981),
    val amber: Color = Color(0xFFF59E0B),
    val danger: Color = Color(0xFFEF4444),
    val pink: Color = Color(0xFFEC4899),
    val cardRadiusDp: Float = 16f,
    val barRadiusDp: Float = 5f,
    val isLight: Boolean = false,
)

val LocalNetGlassPalette = staticCompositionLocalOf {
    NetGlassPalette(
        bg = Color(0xFF070B14),
        elev = Color(0xFF0E1629),
        card = Color(0xCC111C33),
        cardBorder = Color(0xFF263554),
        text = Color(0xFFF1F5F9),
        textDim = Color(0xFF94A3B8),
        dlColor = Color(0xFF38BDF8),
        ulColor = Color(0xFF9333EA),
        dlGradEnd = Color(0xFF6366F1),
        ulGradEnd = Color(0xFF00E5FF),
        accent = Color(0xFF00E5FF),
        accentText = Color(0xFF04131D),
        bgGlow1 = Color(0x2800E5FF),
        bgGlow2 = Color(0x246366F1),
        useGlowStyle = true,
    )
}

@Composable
fun NetGlassTheme(
    themeId: AppThemeId,
    onEffectiveLightChanged: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val systemDark = isSystemInDarkTheme()
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val resolved = when (themeId) {
        AppThemeId.AUTO_SYSTEM -> if (systemDark) AppThemeId.GLASS_AURORA else AppThemeId.GLASS_DAYLIGHT
        else -> themeId
    }

    val (m3Scheme, palette) = when (resolved) {
        AppThemeId.GLASS_AURORA, AppThemeId.AUTO_SYSTEM -> {
            val p = NetGlassPalette(
                bg = Color(0xFF070C17),
                elev = Color(0xFF0E1526),
                card = Color(0xFF111B2E),
                cardBorder = Color(0xFF24334E),
                text = Color(0xFFF1F5F9),
                textDim = Color(0xFF94A3B8),
                dlColor = Color(0xFF4F8DFF),
                ulColor = Color(0xFFA855F7),
                dlGradEnd = Color(0xFF7C3AED),
                ulGradEnd = Color(0xFF00E5FF),
                accent = Color(0xFF38BDF8),
                accentText = Color(0xFF04131D),
                bgGlow1 = Color(0x2B00E5FF),
                bgGlow2 = Color(0x297C3AED),
                useGlowStyle = true,
                cardRadiusDp = 18f,
                barRadiusDp = 5f,
                isLight = false,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
                outlineVariant = p.cardBorder,
            ) to p
        }

        AppThemeId.GLASS_DAYLIGHT -> {
            val p = NetGlassPalette(
                bg = Color(0xFFEFF4FB),
                elev = Color(0xFFFFFFFF),
                card = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFD5E1F0),
                text = Color(0xFF0F172A),
                textDim = Color(0xFF475569),
                dlColor = Color(0xFF2563EB),
                ulColor = Color(0xFF7C3AED),
                dlGradEnd = Color(0xFF6366F1),
                ulGradEnd = Color(0xFF06B6D4),
                accent = Color(0xFF0284C7),
                accentText = Color.White,
                bgGlow1 = Color(0x220284C7),
                bgGlow2 = Color(0x1C7C3AED),
                useGlowStyle = true,
                cardRadiusDp = 18f,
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
                outlineVariant = p.cardBorder,
            ) to p
        }

        AppThemeId.OBSIDIAN -> {
            val p = NetGlassPalette(
                bg = Color(0xFF000000),
                elev = Color(0xFF0D0E11),
                card = Color(0xFF141417),
                cardBorder = Color(0xFF26262A),
                text = Color(0xFFF5F5F7),
                textDim = Color(0xFFA1A1AA),
                dlColor = Color(0xFF0A84FF),
                ulColor = Color(0xFF30D158),
                accent = Color(0xFF0A84FF),
                accentText = Color.White,
                useGlowStyle = false,
                cardRadiusDp = 18f,
                barRadiusDp = 4f,
                isLight = false,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
                outlineVariant = p.cardBorder,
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
                useGlowStyle = false,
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
                outlineVariant = p.cardBorder,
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
                useGlowStyle = false,
                cardRadiusDp = 20f,
                barRadiusDp = 12f,
                isLight = false,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
                outlineVariant = p.cardBorder,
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
                useGlowStyle = false,
                cardRadiusDp = 10f,
                barRadiusDp = 2f,
                isLight = false,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
                outlineVariant = p.cardBorder,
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
                useGlowStyle = false,
                cardRadiusDp = 18f,
                barRadiusDp = 6f,
                isLight = false,
            )
            darkColorScheme(
                primary = p.accent,
                onPrimary = p.accentText,
                secondary = p.ulColor,
                background = p.bg,
                surface = p.card,
                onBackground = p.text,
                onSurface = p.text,
                outlineVariant = p.cardBorder,
            ) to p
        }

        AppThemeId.MATERIAL_YOU -> {
            val cs = if (supportsDynamic) {
                if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (systemDark) darkColorScheme() else lightColorScheme()
            }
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
                useGlowStyle = false,
                cardRadiusDp = 18f,
                barRadiusDp = 6f,
                isLight = !systemDark,
            )
            cs to p
        }
    }

    SideEffect {
        onEffectiveLightChanged(palette.isLight)
        val activity = view.context as? Activity
        if (activity != null && !view.isInEditMode) {
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = palette.isLight
                isAppearanceLightNavigationBars = palette.isLight
            }
        }
    }

    CompositionLocalProvider(LocalNetGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content,
        )
    }
}
