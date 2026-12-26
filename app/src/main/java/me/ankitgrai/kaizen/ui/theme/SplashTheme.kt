package me.ankitgrai.kaizen.ui.theme

import android.content.res.Configuration
import androidx.annotation.StyleRes
import me.ankitgrai.kaizen.R

internal fun ThemeSelection.isDarkMode(configuration: Configuration): Boolean {
    return when (mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }
}

@StyleRes
internal fun splashThemeRes(
    selection: ThemeSelection,
    configuration: Configuration,
): Int {
    if (selection.mode == ThemeMode.System) {
        return when (selection.themeId) {
            AppThemeId.Material -> R.style.Theme_Kaizen_Splash
            AppThemeId.Oriax -> R.style.Theme_Kaizen_Splash_OriaxSystem
            AppThemeId.Saikou -> R.style.Theme_Kaizen_Splash_SaikouSystem
            AppThemeId.RosePine -> R.style.Theme_Kaizen_Splash_RosePineSystem
            AppThemeId.Catppuccin -> R.style.Theme_Kaizen_Splash_CatppuccinSystem
            AppThemeId.OneDark -> R.style.Theme_Kaizen_Splash_OneDarkSystem
            AppThemeId.Gruvbox -> R.style.Theme_Kaizen_Splash_GruvboxSystem
            AppThemeId.Nord -> R.style.Theme_Kaizen_Splash_NordSystem
            AppThemeId.Dracula -> R.style.Theme_Kaizen_Splash_DraculaSystem
            AppThemeId.TokyoNight -> R.style.Theme_Kaizen_Splash_TokyoNightSystem
            AppThemeId.Github -> R.style.Theme_Kaizen_Splash_GithubSystem
            AppThemeId.Everforest -> R.style.Theme_Kaizen_Splash_EverforestSystem
            AppThemeId.Kanagawa -> R.style.Theme_Kaizen_Splash_KanagawaSystem
            AppThemeId.Monokai -> R.style.Theme_Kaizen_Splash_MonokaiSystem
            AppThemeId.Solarized -> R.style.Theme_Kaizen_Splash_SolarizedSystem
        }
    }
    val dark = selection.isDarkMode(configuration)
    if (dark && selection.oled) return R.style.Theme_Kaizen_Splash_Oled
    return when (selection.themeId) {
        AppThemeId.Material -> if (dark) {
            R.style.Theme_Kaizen_Splash_MaterialDark
        } else {
            R.style.Theme_Kaizen_Splash_MaterialLight
        }
        AppThemeId.Oriax -> if (dark) {
            R.style.Theme_Kaizen_Splash_OriaxDark
        } else {
            R.style.Theme_Kaizen_Splash_OriaxLight
        }
        AppThemeId.Saikou -> if (dark) {
            R.style.Theme_Kaizen_Splash_SaikouDark
        } else {
            R.style.Theme_Kaizen_Splash_SaikouLight
        }
        AppThemeId.RosePine -> if (dark) {
            R.style.Theme_Kaizen_Splash_RosePineDark
        } else {
            R.style.Theme_Kaizen_Splash_RosePineLight
        }
        AppThemeId.Catppuccin -> if (dark) {
            R.style.Theme_Kaizen_Splash_CatppuccinDark
        } else {
            R.style.Theme_Kaizen_Splash_CatppuccinLight
        }
        AppThemeId.OneDark -> if (dark) {
            R.style.Theme_Kaizen_Splash_OneDarkDark
        } else {
            R.style.Theme_Kaizen_Splash_OneDarkLight
        }
        AppThemeId.Gruvbox -> if (dark) {
            R.style.Theme_Kaizen_Splash_GruvboxDark
        } else {
            R.style.Theme_Kaizen_Splash_GruvboxLight
        }
        AppThemeId.Nord -> if (dark) {
            R.style.Theme_Kaizen_Splash_NordDark
        } else {
            R.style.Theme_Kaizen_Splash_NordLight
        }
        AppThemeId.Dracula -> if (dark) {
            R.style.Theme_Kaizen_Splash_DraculaDark
        } else {
            R.style.Theme_Kaizen_Splash_DraculaLight
        }
        AppThemeId.TokyoNight -> if (dark) {
            R.style.Theme_Kaizen_Splash_TokyoNightDark
        } else {
            R.style.Theme_Kaizen_Splash_TokyoNightLight
        }
        AppThemeId.Github -> if (dark) {
            R.style.Theme_Kaizen_Splash_GithubDark
        } else {
            R.style.Theme_Kaizen_Splash_GithubLight
        }
        AppThemeId.Everforest -> if (dark) {
            R.style.Theme_Kaizen_Splash_EverforestDark
        } else {
            R.style.Theme_Kaizen_Splash_EverforestLight
        }
        AppThemeId.Kanagawa -> if (dark) {
            R.style.Theme_Kaizen_Splash_KanagawaDark
        } else {
            R.style.Theme_Kaizen_Splash_KanagawaLight
        }
        AppThemeId.Monokai -> if (dark) {
            R.style.Theme_Kaizen_Splash_MonokaiDark
        } else {
            R.style.Theme_Kaizen_Splash_MonokaiLight
        }
        AppThemeId.Solarized -> if (dark) {
            R.style.Theme_Kaizen_Splash_SolarizedDark
        } else {
            R.style.Theme_Kaizen_Splash_SolarizedLight
        }
    }
}
