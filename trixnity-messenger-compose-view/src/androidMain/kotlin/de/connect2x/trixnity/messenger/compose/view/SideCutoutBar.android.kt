package de.connect2x.trixnity.messenger.compose.view

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

@Composable
internal actual fun Modifier.drawSideCutoutBar(color: Color): Modifier {
    val cutout = WindowInsets.displayCutout
    return drawBehind {
        val leftWidth = cutout.getLeft(this, layoutDirection).toFloat()
        val rightWidth = cutout.getRight(this, layoutDirection).toFloat()

        if (leftWidth > 0f) {
            drawRect(color = color, topLeft = Offset.Zero, size = Size(leftWidth, size.height))
        }
        if (rightWidth > 0f) {
            drawRect(color = color, topLeft = Offset(size.width - rightWidth, 0f), size = Size(rightWidth, size.height))
        }
    }
}
