package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = Indigo500,
    onPrimary = Slate100,
    primaryContainer = Indigo600,
    onPrimaryContainer = Slate100,
    secondary = Orange500,
    onSecondary = Slate100,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate100,
    background = Black,
    onBackground = Slate100,
    surface = Black,
    onSurface = Slate100,
    surfaceVariant = Slate900,
    onSurfaceVariant = Slate100,
    outline = Slate800,
    surfaceContainer = Slate900
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Indigo500,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = Indigo300,
    onPrimaryContainer = Slate900,
    secondary = Orange500,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = Orange300,
    onSecondaryContainer = Slate900,
    background = Slate100,
    onBackground = Slate900,
    surface = androidx.compose.ui.graphics.Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate800,
    outline = Slate400,
    surfaceContainer = Slate100
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
