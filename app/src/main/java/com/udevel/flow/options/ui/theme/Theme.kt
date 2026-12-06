package com.udevel.flow.options.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Match androidx.activity.EdgeToEdge default scrims so API 24-28 navigation bars stay legible
// when the user switches the app theme independently of the system theme.
private val DefaultLightScrim = AndroidColor.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DefaultDarkScrim = AndroidColor.argb(0x80, 0x1b, 0x1b, 0x1b)

enum class AppThemeMode(val label: String, val description: String) {
    System("System", "Follow device appearance"),
    Light("Light", "Bright, high-contrast surfaces"),
    Dark("Dark", "Low-glare dark surfaces"),
}

enum class AccentPreset(
    val label: String,
    val primaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val primaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
) {
    Indigo(
        label = "Indigo",
        primaryLight = Color(0xFF4355B9),
        primaryContainerLight = Color(0xFFDEE0FF),
        onPrimaryContainerLight = Color(0xFF00105C),
        primaryDark = Color(0xFFBAC3FF),
        primaryContainerDark = Color(0xFF293CA0),
        onPrimaryContainerDark = Color(0xFFDEE0FF),
    ),
    Teal(
        label = "Teal",
        primaryLight = Color(0xFF006A6A),
        primaryContainerLight = Color(0xFF9CF1F0),
        onPrimaryContainerLight = Color(0xFF002020),
        primaryDark = Color(0xFF80D5D4),
        primaryContainerDark = Color(0xFF004F4F),
        onPrimaryContainerDark = Color(0xFF9CF1F0),
    ),
    Coral(
        label = "Coral",
        primaryLight = Color(0xFFB33B24),
        primaryContainerLight = Color(0xFFFFDAD2),
        onPrimaryContainerLight = Color(0xFF3E0500),
        primaryDark = Color(0xFFFFB4A4),
        primaryContainerDark = Color(0xFF902410),
        onPrimaryContainerDark = Color(0xFFFFDAD2),
    ),
    Forest(
        label = "Forest",
        primaryLight = Color(0xFF2E6B3E),
        primaryContainerLight = Color(0xFFB1F3BC),
        onPrimaryContainerLight = Color(0xFF00210B),
        primaryDark = Color(0xFF96D6A1),
        primaryContainerDark = Color(0xFF135228),
        onPrimaryContainerDark = Color(0xFFB1F3BC),
    ),
    Amber(
        label = "Amber",
        primaryLight = Color(0xFF8B5000),
        primaryContainerLight = Color(0xFFFFDCBE),
        onPrimaryContainerLight = Color(0xFF2C1600),
        primaryDark = Color(0xFFFFB870),
        primaryContainerDark = Color(0xFF693C00),
        onPrimaryContainerDark = Color(0xFFFFDCBE),
    ),
}

@Composable
fun FlowOptionsSampleTheme(
    themeMode: AppThemeMode = AppThemeMode.System,
    accentPreset: AccentPreset = AccentPreset.Indigo,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.System -> isSystemInDarkTheme()
        AppThemeMode.Light -> false
        AppThemeMode.Dark -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, darkTheme) {
            val activity = view.context.findActivity()
            if (activity is ComponentActivity) {
                activity.enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(DefaultDarkScrim)
                    } else {
                        SystemBarStyle.light(DefaultLightScrim, DefaultDarkScrim)
                    },
                )
            } else if (activity != null) {
                val insetsController = WindowCompat.getInsetsController(activity.window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
            onDispose {}
        }
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentPreset.primaryDark,
            primaryContainer = accentPreset.primaryContainerDark,
            onPrimaryContainer = accentPreset.onPrimaryContainerDark,
        )
    } else {
        lightColorScheme(
            primary = accentPreset.primaryLight,
            primaryContainer = accentPreset.primaryContainerLight,
            onPrimaryContainer = accentPreset.onPrimaryContainerLight,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
