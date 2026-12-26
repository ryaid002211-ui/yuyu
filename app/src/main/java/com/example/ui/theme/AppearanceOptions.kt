package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AppColorSwatch(
    val hex: String,
    val name: String
)

val APP_PRIMARY_SWATCHES = listOf(
    AppColorSwatch("#07549B", "أزرق ملكي"),
    AppColorSwatch("#102F83", "كحلي عميق"),
    AppColorSwatch("#1D4ED8", "أزرق زاهي"),
    AppColorSwatch("#0284C7", "سماوي محيطي"),
    AppColorSwatch("#0891B2", "فيروزي داكن"),
    AppColorSwatch("#0F766E", "أزرق مخضر"),
    AppColorSwatch("#16845B", "زمردي"),
    AppColorSwatch("#15803D", "أخضر غابات"),
    AppColorSwatch("#4D7C0F", "زيتوني ملكي"),
    AppColorSwatch("#A16207", "ذهبي داكن"),
    AppColorSwatch("#D97706", "كهرماني"),
    AppColorSwatch("#EA580C", "برتقالي محروق"),
    AppColorSwatch("#C2410C", "نحاسي"),
    AppColorSwatch("#7A3F17", "بني قات"),
    AppColorSwatch("#5D4037", "بني شوكولاتة"),
    AppColorSwatch("#9D2025", "عنابي ملكي"),
    AppColorSwatch("#DC2626", "أحمر قرمزي"),
    AppColorSwatch("#BE123C", "أحمر توتي"),
    AppColorSwatch("#DB2777", "وردي غامق"),
    AppColorSwatch("#9333EA", "بنفسجي زاهي"),
    AppColorSwatch("#6B21A8", "بنفسجي ملكي"),
    AppColorSwatch("#4338CA", "نيلي"),
    AppColorSwatch("#334155", "رمادي أردوازي"),
    AppColorSwatch("#18181B", "أسود فحمي")
)

val APP_BACKGROUND_SWATCHES = listOf(
    AppColorSwatch("", "تلقائي"),
    AppColorSwatch("#FFFFFF", "أبيض فاقع"),
    AppColorSwatch("#F8FAFC", "أبيض ثلجي"),
    AppColorSwatch("#FFFDF7", "عاجي نقي"),
    AppColorSwatch("#F8F4EA", "كريمي دافئ"),
    AppColorSwatch("#F1F5F9", "رمادي لؤلؤي"),
    AppColorSwatch("#E2E8F0", "رمادي هادئ"),
    AppColorSwatch("#EFF6FF", "أزرق سماوي"),
    AppColorSwatch("#ECFEFF", "جليدي"),
    AppColorSwatch("#ECFDF5", "نعناعي فاتح"),
    AppColorSwatch("#F0FDF4", "أخضر مريمي"),
    AppColorSwatch("#F4F6EE", "زيتوني ناعم"),
    AppColorSwatch("#FEFCE8", "ليموني فاتح"),
    AppColorSwatch("#FEF9E7", "ذهبي فاتح"),
    AppColorSwatch("#F5EFE6", "بيج رملي"),
    AppColorSwatch("#FFF7ED", "مشمشي ناعم"),
    AppColorSwatch("#FEF2F2", "أحمر وردي"),
    AppColorSwatch("#FDF2F8", "وردي فاتح"),
    AppColorSwatch("#F5F3FF", "لافندر"),
    AppColorSwatch("#EEF2FF", "نيلي فاتح"),
    AppColorSwatch("#1E293B", "رمادي ليلي"),
    AppColorSwatch("#0F172A", "كحلي ليلي"),
    AppColorSwatch("#0B1F1A", "زيتي ليلي"),
    AppColorSwatch("#1F0D14", "عنابي ليلي"),
    AppColorSwatch("#000000", "أسود نقي")
)

enum class AppHeaderMode {
    GRADIENT, FLAT, ROYAL, GLASS, DARK, NEOBRUTAL
}

data class AppDesignStyle(
    val key: String,
    val label: String,
    val arabicHint: String,
    val cornerRadius: Dp,
    val borderWidth: Dp,
    val borderAlpha: Float,
    val elevation: Dp,
    val headerMode: AppHeaderMode = AppHeaderMode.GRADIENT,
    val surfaceWarmth: Color = Color.Transparent,
    val surfaceWarmthAlpha: Float = 0f,
    val cardAlpha: Float = 1f
)

val APP_DESIGN_STYLES = listOf(
    AppDesignStyle(
        key = "material",
        label = "Material Design",
        arabicHint = "قياسي متوازن",
        cornerRadius = 15.dp,
        borderWidth = 1.dp,
        borderAlpha = 0.28f,
        elevation = 4.dp,
        headerMode = AppHeaderMode.GRADIENT
    ),
    AppDesignStyle(
        key = "luxury",
        label = "Luxury UI",
        arabicHint = "فاخر بلمسة ذهبية",
        cornerRadius = 18.dp,
        borderWidth = 1.8.dp,
        borderAlpha = 0.72f,
        elevation = 8.dp,
        headerMode = AppHeaderMode.ROYAL,
        surfaceWarmth = Color(0xFFFFF8E7),
        surfaceWarmthAlpha = 0.35f
    ),
    AppDesignStyle(
        key = "bento",
        label = "Bento Grid",
        arabicHint = "بطاقات شبكية ناعمة",
        cornerRadius = 22.dp,
        borderWidth = 1.2.dp,
        borderAlpha = 0.22f,
        elevation = 2.dp,
        headerMode = AppHeaderMode.GRADIENT
    ),
    AppDesignStyle(
        key = "glass",
        label = "Glassmorphism",
        arabicHint = "زجاجي شفاف",
        cornerRadius = 20.dp,
        borderWidth = 1.2.dp,
        borderAlpha = 0.45f,
        elevation = 3.dp,
        headerMode = AppHeaderMode.GLASS,
        cardAlpha = 0.86f
    ),
    AppDesignStyle(
        key = "neumorphism",
        label = "Neumorphism",
        arabicHint = "بارز ناعم",
        cornerRadius = 18.dp,
        borderWidth = 1.dp,
        borderAlpha = 0.16f,
        elevation = 7.dp,
        headerMode = AppHeaderMode.GRADIENT
    ),
    AppDesignStyle(
        key = "minimal",
        label = "Minimalist",
        arabicHint = "بسيط ونظيف",
        cornerRadius = 10.dp,
        borderWidth = 0.8.dp,
        borderAlpha = 0.18f,
        elevation = 0.dp,
        headerMode = AppHeaderMode.FLAT
    ),
    AppDesignStyle(
        key = "classic",
        label = "Classic Pro",
        arabicHint = "كلاسيكي رسمي",
        cornerRadius = 8.dp,
        borderWidth = 1.5.dp,
        borderAlpha = 0.55f,
        elevation = 3.dp,
        headerMode = AppHeaderMode.GRADIENT
    ),
    AppDesignStyle(
        key = "corporate",
        label = "Corporate",
        arabicHint = "مؤسسي دقيق",
        cornerRadius = 6.dp,
        borderWidth = 1.2.dp,
        borderAlpha = 0.40f,
        elevation = 2.dp,
        headerMode = AppHeaderMode.DARK
    ),
    AppDesignStyle(
        key = "flat",
        label = "Flat Design",
        arabicHint = "مسطح بدون ظلال",
        cornerRadius = 12.dp,
        borderWidth = 1.dp,
        borderAlpha = 0.25f,
        elevation = 0.dp,
        headerMode = AppHeaderMode.FLAT
    ),
    AppDesignStyle(
        key = "soft",
        label = "Soft Pastel",
        arabicHint = "ناعم ومريح",
        cornerRadius = 24.dp,
        borderWidth = 1.dp,
        borderAlpha = 0.20f,
        elevation = 2.dp,
        headerMode = AppHeaderMode.GLASS
    ),
    AppDesignStyle(
        key = "brutal",
        label = "Neobrutalism",
        arabicHint = "جريء بحدود واضحة",
        cornerRadius = 4.dp,
        borderWidth = 2.6.dp,
        borderAlpha = 0.95f,
        elevation = 0.dp,
        headerMode = AppHeaderMode.NEOBRUTAL
    ),
    AppDesignStyle(
        key = "executive",
        label = "Executive",
        arabicHint = "تنفيذي عالي التباين",
        cornerRadius = 14.dp,
        borderWidth = 1.6.dp,
        borderAlpha = 0.65f,
        elevation = 6.dp,
        headerMode = AppHeaderMode.DARK
    ),
    AppDesignStyle(
        key = "royal",
        label = "Royal Heritage",
        arabicHint = "ملكي تراثي دافئ",
        cornerRadius = 16.dp,
        borderWidth = 2.dp,
        borderAlpha = 0.78f,
        elevation = 5.dp,
        headerMode = AppHeaderMode.ROYAL,
        surfaceWarmth = Color(0xFFF8F0DB),
        surfaceWarmthAlpha = 0.45f
    ),
    AppDesignStyle(
        key = "nordic",
        label = "Nordic Clean",
        arabicHint = "إسكندنافي هادئ",
        cornerRadius = 14.dp,
        borderWidth = 1.dp,
        borderAlpha = 0.14f,
        elevation = 1.dp,
        headerMode = AppHeaderMode.FLAT
    ),
    AppDesignStyle(
        key = "futuristic",
        label = "Futuristic",
        arabicHint = "مستقبلي حاد وأنيق",
        cornerRadius = 10.dp,
        borderWidth = 1.5.dp,
        borderAlpha = 0.80f,
        elevation = 6.dp,
        headerMode = AppHeaderMode.GLASS
    )
)

fun designStyleByKey(key: String): AppDesignStyle =
    APP_DESIGN_STYLES.find { it.key.equals(key, ignoreCase = true) } ?: APP_DESIGN_STYLES.first()

val LocalDesignStyleSpec = staticCompositionLocalOf { APP_DESIGN_STYLES.first() }
