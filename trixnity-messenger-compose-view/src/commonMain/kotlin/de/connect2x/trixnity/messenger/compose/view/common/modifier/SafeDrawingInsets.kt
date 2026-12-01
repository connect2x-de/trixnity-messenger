package de.connect2x.trixnity.messenger.compose.view.common.modifier

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.connect2x.trixnity.messenger.abi.TrixnityMessengerPrivateApi

@Composable
@TrixnityMessengerPrivateApi
fun safeDrawingInsets(sides: WindowInsetsSides): WindowInsets {
    return WindowInsets.safeDrawing.only(sides)
}

@Composable
@TrixnityMessengerPrivateApi
fun Modifier.systemBarsAndCutoutPadding(): Modifier {
    return windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
}

@Composable
@TrixnityMessengerPrivateApi
fun Modifier.safeDrawingVerticalAndStartPadding(): Modifier {
    return windowInsetsPadding(safeDrawingInsets(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
}

@Composable
@TrixnityMessengerPrivateApi
fun Modifier.safeDrawingTopAndHorizontalPadding(): Modifier {
    return windowInsetsPadding(safeDrawingInsets(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
}

@Composable
@TrixnityMessengerPrivateApi
fun Modifier.safeDrawingBottomAndHorizontalPadding(): Modifier {
    return windowInsetsPadding(safeDrawingInsets(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
}

@Composable
@TrixnityMessengerPrivateApi
fun Modifier.safeDrawingBottomPadding(): Modifier {
    return windowInsetsPadding(safeDrawingInsets(WindowInsetsSides.Bottom))
}

@Composable
@TrixnityMessengerPrivateApi
fun Modifier.safeDrawingHorizontalPadding(): Modifier {
    return windowInsetsPadding(safeDrawingInsets(WindowInsetsSides.Horizontal))
}

@Composable
@TrixnityMessengerPrivateApi
fun Modifier.consumeSafeDrawingInsets(sides: WindowInsetsSides): Modifier {
    return consumeWindowInsets(safeDrawingInsets(sides))
}

@Composable
@TrixnityMessengerPrivateApi
fun BottomSafeDrawingSpacer() {
    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
}
