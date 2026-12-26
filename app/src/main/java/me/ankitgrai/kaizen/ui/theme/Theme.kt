package me.ankitgrai.kaizen.ui.theme

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

val LocalThemeSettings = staticCompositionLocalOf<ThemeSettings?> { null }

internal fun resolveKaizenColorScheme(
    context: Context,
    dark: Boolean,
    themeId: AppThemeId,
    oled: Boolean,
): ColorScheme {
    val colorScheme = when (themeId) {
        AppThemeId.Material if Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        AppThemeId.Material -> {
            if (dark) oneDarkDark() else oneDarkLight()
        }
        else -> themeId.colorScheme(dark)
    }
    return when {
        dark && oled -> applyKaizenOledScheme(colorScheme)
        dark -> applyKaizenDarkSurfaceLift(colorScheme)
        else -> applyKaizenLightSurfaceLift(colorScheme)
    }
}

internal fun applyKaizenLightSurfaceLift(scheme: ColorScheme): ColorScheme = scheme.copy(
    surfaceContainerLow = lerp(scheme.background, scheme.onSurfaceVariant, 0.08f),
)

internal fun applyKaizenDarkSurfaceLift(scheme: ColorScheme): ColorScheme {
    val liftedBackground = lerp(scheme.background, Color.White, 0.06f)
    return scheme.copy(
        background = liftedBackground,
        surface = lerp(scheme.surface, Color.White, 0.06f),
        surfaceContainerLowest = lerp(liftedBackground, Color.Black, 0.02f),
        surfaceContainerLow = lerp(liftedBackground, Color.White, 0.06f),
        surfaceContainer = lerp(liftedBackground, Color.White, 0.10f),
        surfaceContainerHigh = lerp(liftedBackground, Color.White, 0.14f),
        surfaceContainerHighest = lerp(liftedBackground, Color.White, 0.18f),
    )
}

internal fun applyKaizenOledScheme(scheme: ColorScheme): ColorScheme = scheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF1E1E1E),
    surfaceContainerLowest = Color(0xFF080808),
    surfaceContainerLow = Color(0xFF111111),
    surfaceContainer = Color(0xFF161616),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF2C2C2C),
)

@RequiresApi(Build.VERSION_CODES.S)
@Composable
fun KaizenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val settings = LocalThemeSettings.current
    val dark = when (settings?.mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
        null -> darkTheme
    }
    val themeId = settings?.themeId ?: if (dynamicColor) AppThemeId.Material else AppThemeId.OneDark
    val context = LocalContext.current
    val themed = resolveKaizenColorScheme(
        context = context,
        dark = dark,
        themeId = themeId,
        oled = settings?.oled == true,
    )

    MaterialTheme(
        colorScheme = themed,
        typography = Typography,
        content = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = themed.background
            ) {
                content()
            }
        }
    )
}
