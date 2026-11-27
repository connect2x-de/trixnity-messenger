package de.connect2x.trixnity.messenger.compose.view.theme.components

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

@Composable
actual fun ApplySystemUiTheme(style: SystemUiStyle) {
    val activity = LocalActivity.current as? ComponentActivity
    val isDarkMode = style.isDarkMode
    LaunchedEffect(isDarkMode, activity) {
        val transparent = Color.Transparent.toArgb()
        val barStyle =
            if (isDarkMode) {
                SystemBarStyle.dark(transparent)
            } else {
                SystemBarStyle.light(transparent, transparent)
            }
        activity?.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }
}
