package de.connect2x.trixnity.messenger.compose.view.richtext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.HorizontalScrollbar
import de.connect2x.trixnity.messenger.compose.view.common.BlockWithHeaderMeasurePolicy
import de.connect2x.trixnity.messenger.compose.view.common.HorizontalScrollableMeasurePolicy
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.richtext.html.ListScope
import de.connect2x.trixnity.messenger.compose.view.richtext.html.TableContent
import de.connect2x.trixnity.messenger.compose.view.theme.IsFocusHighlighting
import de.connect2x.trixnity.messenger.compose.view.theme.messengerFocusIndicator
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementMention
import kotlinx.coroutines.flow.StateFlow

internal data class RichTextContext(
    val loadImage: (suspend (String, Int, Int) -> ByteArray?)? = null,
    val allowImages: Boolean = true,
    val listScope: ListScope? = null,
    val preformatted: Boolean = false,
    val textLinkStyles: TextLinkStyles? = null,
    val spoilerStyles: TextLinkStyles? = null,
    val mentions: StateFlow<Map<String, TimelineElementMention?>>? = null,
    val onCopy: ((String) -> Unit)? = null,
    val onLinkClick: (String) -> Unit = {},
    val onMentionClick: (TimelineElementMention) -> Unit = {},
    val styleConfig: RichTextStyleConfig,
)

@Composable
internal fun ColumnScope.Children(node: RichText.Block, context: RichTextContext) {
    for (index in node.children.indices) {
        when (val child = node.children[index]) {
            is RichText.Block -> BlockContent(child, context)
            is RichText.InlineSpan -> InlineContent(child, context, first = index == 0)
        }
    }
}

@Composable
internal fun ColumnScope.BlockContent(node: RichText.Block, context: RichTextContext) {
    val verticalArrangement = if (context.styleConfig.renderSimplified) Arrangement.Top else Arrangement.spacedBy(1.em)
    val i18n = DI.current.get<I18nView>()
    when (node.tag) {
        "mx-reply",
        "head" -> Unit

        "h1" -> {
            CompositionLocalProvider(LocalTextStyle provides context.styleConfig.h1) {
                Column(verticalArrangement = verticalArrangement) { Children(node, context) }
            }
        }

        "h2" -> {
            CompositionLocalProvider(LocalTextStyle provides context.styleConfig.h2) {
                Column(verticalArrangement = verticalArrangement) { Children(node, context) }
            }
        }

        "h3" -> {
            CompositionLocalProvider(LocalTextStyle provides context.styleConfig.h3) {
                Column(verticalArrangement = verticalArrangement) { Children(node, context) }
            }
        }

        "h4" -> {
            CompositionLocalProvider(LocalTextStyle provides context.styleConfig.h4) {
                Column(verticalArrangement = verticalArrangement) { Children(node, context) }
            }
        }

        "h5" -> {
            CompositionLocalProvider(LocalTextStyle provides context.styleConfig.h5) {
                Column(verticalArrangement = verticalArrangement) { Children(node, context) }
            }
        }

        "h6" -> {
            CompositionLocalProvider(LocalTextStyle provides context.styleConfig.h6) {
                Column(verticalArrangement = verticalArrangement) { Children(node, context) }
            }
        }

        "blockquote" -> {
            if (context.styleConfig.renderSimplified) {
                val withPrefix =
                    addToFirstInline(
                        node,
                        RichText.Inline.Block(
                            tag = "i",
                            attributes = emptyMap(),
                            children = listOf(RichText.Inline.Text("${i18n.simplifiedRichTextQuote()}: ")),
                        ),
                    )
                Children(node.copy(children = withPrefix), context)
            } else {
                val borderColor = MaterialTheme.colorScheme.outlineVariant
                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 2.dp,
                    shape = MaterialTheme.shapes.small,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Column(
                        Modifier.drawBehind {
                                drawRect(borderColor, size = size.copy(width = 4.dp.toPx()), topLeft = Offset(0f, 0f))
                            }
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp)
                    ) {
                        Children(node, context)
                    }
                }
            }
        }

        "#root",
        "html",
        "body",
        "div",
        "p",
        "thead",
        "tbody",
        "tfoot",
        "tr",
        "th",
        "td" -> {
            Column(verticalArrangement = verticalArrangement) { Children(node, context) }
        }

        "ul" -> {
            Column {
                Children(
                    node,
                    context.copy(
                        listScope =
                            (context.listScope as? ListScope.UnorderedList)?.run {
                                copy(
                                    type =
                                        ListScope.UnorderedListStyle.of(node.attributes["type"])
                                            ?: ListScope.UnorderedListStyle.next(type)
                                )
                            }
                                ?: ListScope.UnorderedList(
                                    type =
                                        ListScope.UnorderedListStyle.of(node.attributes["type"])
                                            ?: ListScope.UnorderedListStyle.CIRCLE
                                )
                    ),
                )
            }
        }

        "ol" -> {
            Column {
                Children(
                    node,
                    context.copy(
                        listScope =
                            (context.listScope as? ListScope.OrderedList)?.run {
                                copy(
                                    index = node.attributes["start"]?.toIntOrNull() ?: 1,
                                    type = ListScope.OrderedListStyle.of(node.attributes["type"]) ?: type,
                                    reversed = node.attributes["reversed"]?.toBooleanStrictOrNull() ?: false,
                                )
                            }
                                ?: ListScope.OrderedList(
                                    index = node.attributes["start"]?.toIntOrNull() ?: 1,
                                    type =
                                        ListScope.OrderedListStyle.of(node.attributes["type"])
                                            ?: ListScope.OrderedListStyle.NUMBERS,
                                    reversed = node.attributes["reversed"]?.toBooleanStrictOrNull() ?: false,
                                )
                    ),
                )
            }
        }

        "li" -> {
            Row {
                val listIcon = remember { context.listScope?.render() ?: ListScope.UnorderedListStyle.CIRCLE.symbol }

                DisableSelection {
                    Text(
                        listIcon,
                        maxLines = 1,
                        textAlign = TextAlign.End,
                        overflow = TextOverflow.StartEllipsis,
                        modifier = Modifier.padding(end = 0.5.em).width(2.em),
                    )
                }
                Column { Children(node, context) }
            }
        }

        "hr" -> {
            if (!context.styleConfig.renderSimplified) {
                HorizontalDivider()
            }
        }

        "table" -> {
            if (context.styleConfig.renderSimplified) {
                Text(i18n.simplifiedRichTextTable(), fontStyle = FontStyle.Italic)
            } else {
                TableContent(node, context)
            }
        }

        "caption" -> {
            CompositionLocalProvider(LocalTextStyle provides context.styleConfig.caption) {
                Column(verticalArrangement = verticalArrangement) { Children(node, context) }
            }
        }

        "pre" -> {
            if (context.styleConfig.renderSimplified) {
                Children(node, context)
            } else {
                val highlightedCode = rememberHighlightedCode(node)

                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 2.dp,
                    shape = MaterialTheme.shapes.small,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Layout(
                        content = {
                            highlightedCode?.let {
                                Surface(
                                    tonalElevation = 4.dp,
                                    shadowElevation = 2.dp,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.layoutId(BlockWithHeaderMeasurePolicy.HeaderLayoutId),
                                ) {
                                    Row(
                                        Modifier.height(48.dp).padding(start = 16.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(highlightedCode.language, color = MaterialTheme.colorScheme.onSurface)
                                        Spacer(Modifier.weight(1f))
                                        if (context.onCopy != null) {
                                            IconButton(
                                                onClick = { context.onCopy(highlightedCode.content.text) },
                                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                            ) {
                                                Icon(
                                                    Icons.Default.ContentCopy,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val scrollState = rememberScrollState()
                            Layout(
                                content = {
                                    Column(Modifier.horizontalScroll(scrollState).padding(8.dp)) {
                                        highlightedCode?.content?.let {
                                            Text(
                                                it,
                                                fontFamily = FontFamily.Monospace,
                                                softWrap = false,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        } ?: Children(node, context.copy(preformatted = true))
                                    }
                                    HorizontalScrollbar(
                                        Modifier.layoutId(HorizontalScrollableMeasurePolicy.ScrollbarLayoutId),
                                        scrollState,
                                    )
                                },
                                measurePolicy = HorizontalScrollableMeasurePolicy,
                            )
                        },
                        measurePolicy = BlockWithHeaderMeasurePolicy,
                    )
                }
            }
        }

        "details" -> {
            if (context.styleConfig.renderSimplified) {
                Text(i18n.simplifiedRichTextDetails(), fontStyle = FontStyle.Italic)
            } else {
                val summary = node.children.filterIsInstance<RichText.Block>().firstOrNull { it.tag == "summary" }
                val children = node.children.filter { it != summary }
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused = interactionSource.collectIsFocusedAsState()

                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 2.dp,
                    shape = MaterialTheme.shapes.small,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border =
                        if (IsFocusHighlighting.current && isFocused.value) {
                            BorderStroke(
                                MaterialTheme.messengerFocusIndicator.borderWidth,
                                MaterialTheme.colorScheme.onSurface,
                            )
                        } else null,
                ) {
                    DetailsSummaryLayout(
                        interactionSource = interactionSource,
                        summary = {
                            if (summary != null) {
                                BlockContent(summary, context)
                            } else {
                                Text(i18n.simplifiedRichTextDetails())
                            }
                        },
                        details = {
                            for (index in children.indices) {
                                when (val child = children[index]) {
                                    is RichText.Block -> BlockContent(child, context)
                                    is RichText.InlineSpan -> InlineContent(child, context, first = index == 0)
                                }
                            }
                        },
                    )
                }
            }
        }

        "summary" -> {
            Children(node, context)
        }

        else -> Unit
    }
}

/** Add an element to the first beginning of the children of the first inline span of the first block */
private fun addToFirstInline(node: RichText.Block, elementToAdd: RichText.Inline.Block): List<RichText> {
    return when (val firstChild = node.children.firstOrNull()) {
        is RichText.InlineSpan -> {
            val inserted =
                firstChild.copy(
                    children =
                        buildList {
                            add(elementToAdd)
                            addAll(firstChild.children)
                        }
                )

            buildList {
                add(inserted)
                addAll(node.children.drop(1))
            }
        }

        is RichText.Block -> addToFirstInline(firstChild, elementToAdd)
        else -> emptyList()
    }
}
