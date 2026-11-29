package pl.ninozaur.lists.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Light = lightColorScheme(primary = Color(0xFFB45309), secondary = Color(0xFF1E3A5F), tertiary = Color(0xFFF08C00))
private val Dark = darkColorScheme(primary = Color(0xFFFFD60A), secondary = Color(0xFF9DB7D9), tertiary = Color(0xFFF08C00),
  background = Color(0xFF0B1222), surface = Color(0xFF0B1222))

@Composable
fun ListsTheme(content: @Composable () -> Unit) {
  val dark = isSystemInDarkTheme()
  val ctx = LocalContext.current
  val scheme = when {
    Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    dark -> Dark
    else -> Light
  }
  MaterialTheme(colorScheme = scheme, content = content)
}
