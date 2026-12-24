package com.example.liuxueba.ui.theme

import androidx.compose.ui.graphics.Color

// Vibrant, fresh, modern study-abroad palette
val BrandPrimary = Color(0xFF2563EB)       // Vibrant Ocean Blue
val OnBrandPrimary = Color(0xFFFFFFFF)
val BrandPrimaryContainer = Color(0xFFDBEAFE)
val OnBrandPrimaryContainer = Color(0xFF1E3A8A)

val BrandSecondary = Color(0xFFEA580C)     // Warm Coral-Orange
val OnBrandSecondary = Color(0xFFFFFFFF)
val BrandSecondaryContainer = Color(0xFFFFEDD5)
val OnBrandSecondaryContainer = Color(0xFF9A3412)

val BrandTertiary = Color(0xFF0D9488)      // Fresh Emerald-Teal
val BrandTertiaryContainer = Color(0xFFCCFBF1)

val AppBackground = Color(0xFFF5F7FC)
val AppSurface = Color(0xFFFFFFFF)
val AppSurfaceVariant = Color(0xFFEEF2FF)
val AppOutline = Color(0xFFCBD5E1)
val AppOutlineVariant = Color(0xFFE2E8F0)

val AppTextPrimary = Color(0xFF0F172A)
val AppTextSecondary = Color(0xFF526075)

// Gradient & Accent Palette
val HeroGradientStart = Color(0xFF2563EB)
val HeroGradientMid = Color(0xFF4F46E5)
val HeroGradientEnd = Color(0xFF0EA5E9)

val AccentCoral = Color(0xFFF43F5E)
val AccentAmber = Color(0xFFF59E0B)
val AccentViolet = Color(0xFF7C3AED)
val AccentEmerald = Color(0xFF10B981)
val AccentSky = Color(0xFF0284C7)

// Category pill color pairs (background to foreground)
fun postCategoryColors(category: String): Pair<Color, Color> = when (category) {
    "申请经验" -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
    "留学生活" -> Color(0xFFFFEDD5) to Color(0xFFC2410C)
    "选校讨论" -> Color(0xFFF3E8FF) to Color(0xFF7E22CE)
    "就业交流" -> Color(0xFFD1FAE5) to Color(0xFF047857)
    else -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
}

fun regionBadgeColors(location: String): Pair<Color, Color> = when {
    location.contains("英国") -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
    location.contains("美国") -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
    location.contains("香港") -> Color(0xFFF3E8FF) to Color(0xFF7E22CE)
    location.contains("新加坡") -> Color(0xFFCCFBF1) to Color(0xFF0F766E)
    location.contains("澳大利亚") -> Color(0xFFFEF3C7) to Color(0xFFB45309)
    location.contains("加拿大") -> Color(0xFFFFEDD5) to Color(0xFFC2410C)
    else -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
}

fun programCategoryColors(category: String): Pair<Color, Color> = when {
    category.contains("计算机") -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
    category.contains("经济") || category.contains("金融") -> Color(0xFFFEF3C7) to Color(0xFFB45309)
    category.contains("数据") || category.contains("商业分析") -> Color(0xFFF3E8FF) to Color(0xFF7E22CE)
    category.contains("商业") || category.contains("管理") -> Color(0xFFFFEDD5) to Color(0xFFC2410C)
    category.contains("电子") || category.contains("工程") -> Color(0xFFCCFBF1) to Color(0xFF0F766E)
    else -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
}

fun avatarColorsFor(name: String): Pair<Color, Color> {
    val palette = listOf(
        Color(0xFFDBEAFE) to Color(0xFF1D4ED8),
        Color(0xFFF3E8FF) to Color(0xFF7E22CE),
        Color(0xFFFFEDD5) to Color(0xFFC2410C),
        Color(0xFFD1FAE5) to Color(0xFF047857),
        Color(0xFFFFE4E6) to Color(0xFFBE123C),
        Color(0xFFFEF3C7) to Color(0xFFB45309)
    )
    val index = (name.hashCode() and 0x7fffffff) % palette.size
    return palette[index]
}

// Dark theme counterparts
val DarkPrimary = Color(0xFF93C5FD)
val DarkOnPrimary = Color(0xFF0B2559)
val DarkPrimaryContainer = Color(0xFF1E3A8A)
val DarkOnPrimaryContainer = Color(0xFFDBEAFE)
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkSurfaceVariant = Color(0xFF283548)
val DarkOutlineVariant = Color(0xFF334155)
