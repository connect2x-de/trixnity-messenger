package de.connect2x.trixnity.messenger.compose.view.theme.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.theme.contentColorForWithFallback

/** Can be used to determine the backgground inside a Surface. */
val LocalSurfaceStyle = staticCompositionLocalOf<SurfaceStyle?> { null }

data class SurfaceStyle(
    val shape: Shape,
    val color: Color,
    val contentColor: Color,
    val tonalElevation: Dp,
    val shadowElevation: Dp,
    val border: BorderStroke?,
    val focusedBorder: BorderStroke?,
    val contentPadding: PaddingValues,
    val padding: PaddingValues,
    val textStyle: TextStyle?,
) {
    companion object {
        @Composable
        fun default(
            shape: Shape = RectangleShape,
            color: Color = MaterialTheme.colorScheme.surface,
            contentColor: Color = contentColorForWithFallback(color),
            tonalElevation: Dp = 0.dp,
            shadowElevation: Dp = 0.dp,
            border: BorderStroke? = null,
            focusedBorder: BorderStroke? = null,
            contentPadding: PaddingValues = PaddingValues(0.dp),
            padding: PaddingValues = PaddingValues(0.dp),
            textStyle: TextStyle? = null,
        ) =
            SurfaceStyle(
                shape = shape,
                color = color,
                contentColor = contentColor,
                tonalElevation = tonalElevation,
                shadowElevation = shadowElevation,
                border = border,
                focusedBorder = focusedBorder,
                contentPadding = contentPadding,
                padding = padding,
                textStyle = textStyle,
            )
    }
}

@Composable
fun ThemedSurface(
    modifier: Modifier = Modifier,
    style: SurfaceStyle,
    focused: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) =
    Surface(
        modifier = modifier.padding(style.padding),
        shape = style.shape,
        color = style.color,
        contentColor = style.contentColor,
        tonalElevation = style.tonalElevation,
        shadowElevation = style.shadowElevation,
        border = if (focused) style.focusedBorder else style.border,
    ) {
        CompositionLocalProvider(LocalSurfaceStyle provides style) {
            Box(Modifier.padding(style.contentPadding)) {
                style.textStyle?.let { CompositionLocalProvider(LocalTextStyle provides it) { content() } } ?: content()
            }
        }
    }

@Composable
fun ThemedSurface(
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    modifier: Modifier = Modifier,
    style: SurfaceStyle,
    focused: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) =
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.padding(style.padding),
        shape = style.shape,
        color = style.color,
        contentColor = style.contentColor,
        tonalElevation = style.tonalElevation,
        shadowElevation = style.shadowElevation,
        border = if (focused) style.focusedBorder else style.border,
    ) {
        CompositionLocalProvider(LocalSurfaceStyle provides style) {
            Box(Modifier.padding(style.contentPadding)) {
                style.textStyle?.let { CompositionLocalProvider(LocalTextStyle provides it) { content() } } ?: content()
            }
        }
    }

@Composable
fun Modifier.themedSurface(style: SurfaceStyle, focused: Boolean = false): Modifier {
    val shadowElevation = with(LocalDensity.current) { style.shadowElevation.toPx() }
    val backgroundColor =
        if (style.color != MaterialTheme.colorScheme.surface) style.color
        else MaterialTheme.colorScheme.surfaceColorAtElevation(style.tonalElevation)
    val shadowModifier = Modifier.graphicsLayer(shadowElevation = shadowElevation, shape = style.shape, clip = false)

    val border = if (focused) style.focusedBorder else style.border

    return this.padding(style.padding)
        .then(if (shadowElevation > 0f) shadowModifier else Modifier)
        .then(if (border != null) Modifier.border(border, style.shape) else Modifier)
        .background(color = backgroundColor, shape = style.shape)
        .clip(style.shape)
        .padding(style.contentPadding)
}
