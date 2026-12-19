package com.android.messaging.ui.core

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import app.plait.design.PlaitTheme

/** PlaitOS: the shared look of every PlaitOS app (plait-design): its colours, type and shapes. */
@Composable
fun AppTheme(
    content: @Composable () -> Unit,
) {
    PlaitTheme(content = content)
}

internal fun appColorScheme(context: Context, isDarkTheme: Boolean): ColorScheme {
    return when {
        isDarkTheme -> dynamicDarkColorScheme(context = context)
        else -> dynamicLightColorScheme(context = context)
    }
}
