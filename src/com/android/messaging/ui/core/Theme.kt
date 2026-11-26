package com.android.messaging.ui.core

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// PlaitOS: the shared look of every PlaitOS app ("Graphite, refined", ~/Projects/plait-design): modest corners
// (10 dp controls, 14 dp groups, 28 dp sheets) and the system font with nothing smaller than 12 sp. Same values as
// plait-design's PlaitShapes and PlaitTypography; copied rather than depended on, so Messaging keeps building on its
// own toolchain (plait-design is on an older Gradle/AGP/Kotlin).
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(size = 6.dp),
    small = RoundedCornerShape(size = 8.dp),
    medium = RoundedCornerShape(size = 10.dp),
    large = RoundedCornerShape(size = 14.dp),
    extraLarge = RoundedCornerShape(size = 28.dp),
)

private val AppTypography = Typography().let { d ->
    d.copy(
        headlineSmall = d.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
        titleLarge = d.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = d.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
        titleSmall = d.titleSmall.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = d.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = d.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = d.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        labelLarge = d.labelLarge.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        labelMedium = d.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
        labelSmall = d.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    )
}

@Composable
fun AppTheme(
    content: @Composable () -> Unit,
) {
    val colorScheme = appColorScheme(
        context = LocalContext.current,
        isDarkTheme = isSystemInDarkTheme(),
    )

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}

internal fun appColorScheme(context: Context, isDarkTheme: Boolean): ColorScheme {
    return when {
        isDarkTheme -> dynamicDarkColorScheme(context = context)
        else -> dynamicLightColorScheme(context = context)
    }
}
