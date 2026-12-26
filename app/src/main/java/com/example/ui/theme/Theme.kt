package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

fun parseHexColor(hex: String, fallback: Color = NavBlue): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = when (clean.length) {
            6 -> "FF$clean".toLong(16)
            8 -> clean.toLong(16)
            else -> return fallback
        }
        Color(value)
    } catch (_: Exception) {
        fallback
    }
}

fun Color.darken(factor: Float = 0.72f): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha
)

fun Color.lighten(factor: Float = 0.16f): Color = lerp(this, Color.White, factor.coerceIn(0f, 1f))

/**
 * Computes a guaranteed high-contrast border/frame color opposite the background color,
 * so borders never disappear even when the chosen primary color matches the background.
 */
fun contrastingBorderColor(
    background: Color,
    preferred: Color? = null,
    alpha: Float = 0.72f
): Color {
    val bgLum = background.luminance()
    val rawInverse = Color(
        red = 1f - background.red,
        green = 1f - background.green,
        blue = 1f - background.blue,
        alpha = 1f
    )
    val anchor = if (bgLum > 0.45f) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    // Preserve opposite hue character while guaranteeing crisp dark-on-light / light-on-dark contrast
    val opposite = lerp(rawInverse, anchor, 0.58f)
    if (preferred == null) return opposite.copy(alpha = alpha)

    val prefLum = preferred.luminance()
    val l1 = maxOf(bgLum, prefLum) + 0.05f
    val l2 = minOf(bgLum, prefLum) + 0.05f
    val contrast = l1 / l2
    return if (contrast >= 3.2f) {
        lerp(preferred, opposite, 0.35f).copy(alpha = alpha.coerceAtLeast(0.62f))
    } else {
        opposite.copy(alpha = alpha.coerceAtLeast(0.82f))
    }
}

@Composable
fun themeHeaderBrush(): Brush {
    val primary = MaterialTheme.colorScheme.primary
    val spec = LocalDesignStyleSpec.current
    return when (spec.headerMode) {
        AppHeaderMode.FLAT -> Brush.verticalGradient(listOf(primary, primary))
        AppHeaderMode.ROYAL -> Brush.verticalGradient(listOf(primary.lighten(0.08f), primary.darken(0.55f)))
        AppHeaderMode.GLASS -> Brush.verticalGradient(listOf(primary.lighten(0.18f), primary.darken(0.84f)))
        AppHeaderMode.DARK -> Brush.verticalGradient(listOf(primary.darken(0.75f), primary.darken(0.45f)))
        AppHeaderMode.NEOBRUTAL -> Brush.verticalGradient(listOf(primary.lighten(0.04f), primary.darken(0.92f)))
        AppHeaderMode.GRADIENT -> Brush.verticalGradient(listOf(primary, primary.darken(0.70f)))
    }
}

@Composable
fun themeHeaderHorizontalBrush(): Brush {
    val primary = MaterialTheme.colorScheme.primary
    val spec = LocalDesignStyleSpec.current
    return when (spec.headerMode) {
        AppHeaderMode.FLAT -> Brush.horizontalGradient(listOf(primary, primary))
        AppHeaderMode.ROYAL -> Brush.horizontalGradient(listOf(primary.lighten(0.08f), primary.darken(0.55f)))
        AppHeaderMode.GLASS -> Brush.horizontalGradient(listOf(primary.lighten(0.18f), primary.darken(0.84f)))
        AppHeaderMode.DARK -> Brush.horizontalGradient(listOf(primary.darken(0.75f), primary.darken(0.45f)))
        AppHeaderMode.NEOBRUTAL -> Brush.horizontalGradient(listOf(primary.lighten(0.04f), primary.darken(0.92f)))
        AppHeaderMode.GRADIENT -> Brush.horizontalGradient(listOf(primary, primary.darken(0.70f)))
    }
}

private fun yafaceLightColors(
    primary: Color,
    customBg: Color?,
    style: AppDesignStyle
) = run {
    val bg = customBg ?: lerp(AppBgLight, primary, 0.09f)
    val bgIsDark = bg.luminance() < 0.35f
    val baseSurface = if (bgIsDark) lerp(SurfaceDark, primary, 0.08f) else SurfaceLight
    val surface = if (style.surfaceWarmthAlpha > 0f && !bgIsDark) {
        lerp(baseSurface, style.surfaceWarmth, style.surfaceWarmthAlpha)
    } else {
        baseSurface.copy(alpha = style.cardAlpha)
    }
    val outlineColor = contrastingBorderColor(bg, alpha = 0.65f)
    val outlineVariantColor = contrastingBorderColor(
        background = bg,
        preferred = primary,
        alpha = (style.borderAlpha + 0.35f).coerceIn(0.55f, 0.94f)
    )
    lightColorScheme(
        primary = primary,
        onPrimary = if (primary.luminance() > 0.65f) TextPrimaryLight else Color.White,
        primaryContainer = lerp(Color.White, primary, 0.16f),
        onPrimaryContainer = primary.darken(0.55f),
        secondary = primary.darken(0.80f),
        onSecondary = Color.White,
        secondaryContainer = lerp(Color.White, primary, 0.12f),
        onSecondaryContainer = primary.darken(0.60f),
        tertiary = GreenSuccess,
        onTertiary = Color.White,
        tertiaryContainer = GreenContainer,
        onTertiaryContainer = GreenSuccess,
        background = bg,
        onBackground = if (bgIsDark) TextPrimaryDark else TextPrimaryLight,
        surface = surface,
        onSurface = if (bgIsDark) TextPrimaryDark else TextPrimaryLight,
        surfaceVariant = if (bgIsDark) lerp(SurfaceMutedDark, primary, 0.15f) else lerp(SurfaceMutedLight, primary, 0.09f),
        onSurfaceVariant = if (bgIsDark) TextMutedDark else TextMutedLight,
        outline = outlineColor,
        outlineVariant = outlineVariantColor,
        error = RedDanger,
        onError = Color.White,
        errorContainer = RedContainer,
        onErrorContainer = RedDanger
    )
}

private fun yafaceDarkColors(
    primary: Color,
    customBg: Color?,
    style: AppDesignStyle
) = run {
    val bg = customBg ?: lerp(AppBgDark, primary, 0.15f)
    val bgIsLight = bg.luminance() > 0.60f
    val outlineColor = contrastingBorderColor(bg, alpha = 0.68f)
    val outlineVariantColor = contrastingBorderColor(
        background = bg,
        preferred = primary,
        alpha = (style.borderAlpha + 0.38f).coerceIn(0.58f, 0.95f)
    )
    darkColorScheme(
        primary = primary,
        onPrimary = if (primary.luminance() > 0.65f) TextPrimaryLight else Color.White,
        primaryContainer = lerp(AppBgDark, primary, 0.34f),
        onPrimaryContainer = Color(0xFFEAF3FF),
        secondary = lerp(Color.White, primary, 0.45f),
        onSecondary = Color(0xFF0F172A),
        secondaryContainer = lerp(SurfaceDark, primary, 0.25f),
        onSecondaryContainer = TextPrimaryDark,
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF064E3B),
        background = bg,
        onBackground = if (bgIsLight) TextPrimaryLight else TextPrimaryDark,
        surface = lerp(SurfaceDark, primary, 0.08f).copy(alpha = style.cardAlpha),
        onSurface = TextPrimaryDark,
        surfaceVariant = lerp(SurfaceMutedDark, primary, 0.15f),
        onSurfaceVariant = TextMutedDark,
        outline = outlineColor,
        outlineVariant = outlineVariantColor,
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A),
        errorContainer = Color(0xFF5A1D22),
        onErrorContainer = Color(0xFFFECACA)
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    primaryHex: String = "#07549B",
    backgroundColorHex: String = "",
    designStyle: String = "material",
    frameShape: String = "rounded",
    language: String = "ar",
    fontFamily: String = "cairo",
    fontWeight: String = "normal",
    content: @Composable () -> Unit
) {
    val primary = parseHexColor(primaryHex, NavBlue)
    val customBg = remember(backgroundColorHex) {
        if (backgroundColorHex.isBlank()) null
        else parseHexColor(backgroundColorHex, Color.Transparent).takeIf { it.alpha > 0f }
    }
    val styleSpec = remember(designStyle) { designStyleByKey(designStyle) }
    val colors = remember(darkTheme, primary, customBg, styleSpec) {
        if (darkTheme) yafaceDarkColors(primary, customBg, styleSpec)
        else yafaceLightColors(primary, customBg, styleSpec)
    }
    val typography = remember(fontFamily, fontWeight) {
        buildYafaceTypography(fontFamily, fontWeight)
    }
    val cornerDp = when (frameShape) {
        "square" -> 4.dp
        "soft" -> 10.dp
        "round" -> 22.dp
        else -> styleSpec.cornerRadius
    }
    val shapes = Shapes(
        small = RoundedCornerShape((cornerDp - 5.dp).coerceAtLeast(2.dp)),
        medium = RoundedCornerShape(cornerDp),
        large = RoundedCornerShape(cornerDp + 3.dp)
    )
    val direction = if (language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalDesignStyleSpec provides styleSpec
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
