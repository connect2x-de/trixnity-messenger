package de.connect2x.trixnity.messenger.compose.view.richtext

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import de.connect2x.trixnity.messenger.util.html.HtmlNode
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementMention
import kotlinx.coroutines.flow.StateFlow

data class RichTextColors(val linkColor: Color, val spoilerColor: Color) {
    companion object {
        @Composable
        fun default(
            linkColor: Color = MaterialTheme.colorScheme.secondary,
            spoilerColor: Color = MaterialTheme.colorScheme.onSurface,
        ) = RichTextColors(linkColor, spoilerColor)
    }
}

/**
 * Config for the style of the different elements of a rich text
 *
 * @param renderSimplified whether to render the text in a simplified manner, ignoring complex elements like tables and
 *   inline images
 */
data class RichTextStyleConfig(
    val renderSimplified: Boolean,
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val h4: TextStyle,
    val h5: TextStyle,
    val h6: TextStyle,
    val caption: TextStyle,
) {
    companion object {
        @Composable
        fun default() =
            RichTextStyleConfig(
                false,
                h1 = MaterialTheme.typography.headlineLarge,
                h2 = MaterialTheme.typography.headlineMedium,
                h3 = MaterialTheme.typography.headlineSmall,
                h4 = MaterialTheme.typography.titleLarge,
                h5 = MaterialTheme.typography.titleMedium,
                h6 = MaterialTheme.typography.titleSmall,
                caption = MaterialTheme.typography.titleMedium,
            )

        @Composable
        fun simplified(unifiedStyle: TextStyle) =
            RichTextStyleConfig(
                true,
                h1 = unifiedStyle,
                h2 = unifiedStyle,
                h3 = unifiedStyle,
                h4 = unifiedStyle,
                h5 = unifiedStyle,
                h6 = unifiedStyle,
                caption = unifiedStyle,
            )
    }
}

@Composable
fun RichTextDisplay(
    document: HtmlNode.HtmlElement,
    mentions: StateFlow<Map<String, TimelineElementMention?>>? = null,
    modifier: Modifier = Modifier,
    colors: RichTextColors = RichTextColors.default(),
    onCopy: ((String) -> Unit)? = null,
    onLinkClick: (String) -> Unit = {},
    onMentionClick: (TimelineElementMention) -> Unit = {},
    loadImage: (suspend (String, Int, Int) -> ByteArray?)? = null,
) {
    val richText = remember(document) { RichTextVisitor().process(document) }

    val textColor = LocalTextStyle.current.color

    val style = RichTextStyleConfig.default()
    val context =
        remember(colors.linkColor, loadImage) {
            RichTextContext(
                loadImage = loadImage,
                mentions = mentions,
                onCopy = onCopy,
                onLinkClick = onLinkClick,
                onMentionClick = onMentionClick,
                textLinkStyles =
                    TextLinkStyles(
                        style = SpanStyle(color = colors.linkColor),
                        hoveredStyle = SpanStyle(color = colors.linkColor, textDecoration = TextDecoration.Underline),
                        focusedStyle = SpanStyle(color = colors.linkColor, textDecoration = TextDecoration.Underline),
                        pressedStyle = SpanStyle(color = colors.linkColor, textDecoration = TextDecoration.Underline),
                    ),
                spoilerStyles =
                    TextLinkStyles(
                        style = SpanStyle(color = colors.spoilerColor, background = colors.spoilerColor),
                        hoveredStyle = SpanStyle(color = textColor, background = Color.Transparent),
                        focusedStyle = SpanStyle(color = textColor, background = Color.Transparent),
                        pressedStyle = SpanStyle(color = textColor, background = Color.Transparent),
                    ),
                styleConfig = style,
            )
        }

    Column(modifier) { BlockContent(richText, context) }
}

@Composable
fun SimplifiedRichTextDisplay(
    document: HtmlNode.HtmlElement,
    modifier: Modifier = Modifier,
    colors: RichTextColors = RichTextColors.default(),
    onCopy: ((String) -> Unit)? = null,
    textStyle: TextStyle = LocalTextStyle.current,
) {
    val richText = remember(document) { RichTextVisitor().process(document) }
    val style = RichTextStyleConfig.simplified(textStyle)
    val context =
        remember(colors.linkColor) {
            RichTextContext(
                loadImage = null,
                mentions = null,
                onCopy = onCopy,
                onLinkClick = {},
                onMentionClick = {},
                textLinkStyles = null,
                spoilerStyles = null,
                styleConfig = style,
            )
        }

    CompositionLocalProvider(LocalTextStyle provides textStyle) { Column(modifier) { BlockContent(richText, context) } }
}
