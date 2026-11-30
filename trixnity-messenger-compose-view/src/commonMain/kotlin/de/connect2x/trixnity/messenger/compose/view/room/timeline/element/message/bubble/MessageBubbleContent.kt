package de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.bubble

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.MessageTrustIndicator
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.ReadMarker
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.MessageTrustInfo
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.util.asTimelineElementHolder
import de.connect2x.trixnity.messenger.compose.view.theme.components
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedProgressIndicator
import de.connect2x.trixnity.messenger.compose.view.theme.messengerColors
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.BaseTimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState

internal object MessageBubbleMeasurePolicy : MeasurePolicy {
    val spacing = 10.dp

    enum class LayoutId {
        SENDER,
        MESSAGE,
        TIMESTAMP,
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val spacing = spacing.roundToPx()
        val contentConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val sender = measurables.firstOrNull { it.layoutId == LayoutId.SENDER }?.measure(contentConstraints)
        val senderHeight = sender?.height ?: 0
        val message = measurables.first { it.layoutId == LayoutId.MESSAGE }.measure(contentConstraints)
        val date = measurables.first { it.layoutId == LayoutId.TIMESTAMP }.measure(contentConstraints)
        val dateFitsInLine = message.width + spacing + date.width < constraints.maxWidth
        val width =
            if (dateFitsInLine) {
                constraints.constrainWidth(maxOf(sender?.width ?: 0, message.width + spacing + date.width))
            } else constraints.maxWidth
        val height =
            senderHeight +
                if (dateFitsInLine) maxOf(message.height + spacing, date.height) else message.height + date.height
        return layout(width = width, height = height) {
            sender?.place(0, 0)
            message.place(0, senderHeight)
            date.place(width - date.width, height - date.height)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val spacing = (spacing + 1.dp).roundToPx() // to be _just_ big enough for one line
        return measurables.sumOf { it.minIntrinsicWidth(height) } + spacing
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val spacing = (spacing + 1.dp).roundToPx() // to be _just_ big enough for one line
        return measurables.sumOf { it.maxIntrinsicWidth(height) } + spacing
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        return measurables.sumOf { it.minIntrinsicHeight(width) }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        return measurables.sumOf { it.maxIntrinsicHeight(width) }
    }
}

@Composable
fun MessageBubbleContent(
    holder: BaseTimelineElementHolderViewModel,
    needsMaxWidth: Boolean,
    isMentioned: Boolean,
    showActionMenu: () -> Unit,
    showTrustState: Boolean = false,
    content: @Composable (showActionMenu: () -> Unit) -> Unit,
) {
    val timelineElementHolder = holder.asTimelineElementHolder()
    val highlight = timelineElementHolder?.highlight?.collectAsState()?.value == true
    val sendError = holder.sendError.collectAsState().value
    val showSender = holder.showSender.collectAsState().value == true
    val isReplaced = timelineElementHolder?.isReplaced?.collectAsState()?.value == true
    val hasRepliedElement = holder.isReply.collectAsState().value == true
    val trustState =
        if (showTrustState) {
            timelineElementHolder?.trustState?.collectAsState()?.value?.takeUnless { it is TrustState.Neutral }
        } else {
            null
        }
    val messageBubbleStyle =
        when {
            sendError != null -> MaterialTheme.components.messageBubbleError
            holder.isByMe -> MaterialTheme.components.messageBubbleOwn
            else -> MaterialTheme.components.messageBubbleOther
        }

    val mentionBorder =
        if (!holder.isByMe && isMentioned)
            Modifier.border(
                width = 3.dp,
                color = MaterialTheme.messengerColors.mentionBorder,
                shape = messageBubbleStyle.shape,
            )
        else Modifier
    val highlighted =
        if (highlight)
            Modifier.border(width = 3.dp, color = MaterialTheme.colorScheme.outline, shape = messageBubbleStyle.shape)
        else Modifier
    Row {
        if (sendError != null) {
            Icon(Icons.Default.Warning, "send error", Modifier.padding(5.dp).align(Alignment.CenterVertically))
        }
        Column(Modifier.then(highlighted).then(mentionBorder)) {
            val senderContent: @Composable () -> Unit = {
                if (showSender) {
                    Box(
                        Modifier.layoutId(MessageBubbleMeasurePolicy.LayoutId.SENDER)
                            .padding(start = 10.dp, end = 10.dp, top = 5.dp)
                    ) {
                        val sender = holder.sender.collectAsState().value
                        if (sender == null) {
                            // TODO placeholder instead
                            ThemedProgressIndicator(
                                style = MaterialTheme.components.extraSmallCircularProgressIndicator
                            )
                        } else {
                            Text(
                                text = sender.name,
                                modifier =
                                    Modifier.pointerHoverIcon(PointerIcon.Hand)
                                        .clickable(onClick = holder::openSenderProfile),
                                style =
                                    MaterialTheme.typography.labelLarge.copy(
                                        color =
                                            MaterialTheme.messengerColors.getUserColor(
                                                sender.userId,
                                                messageBubbleStyle.color,
                                            )
                                    ),
                            )
                        }
                    }
                }
            }

            // Replies, media, and bubbles with trust state keep their separate metadata row.
            // Compact messages measure the sender together with the body without querying intrinsic sizes.
            if (needsMaxWidth || hasRepliedElement || trustState != null) {
                senderContent()
                if (hasRepliedElement) {
                    RepliedElement(holder)
                }
                content(showActionMenu)
                Row(Modifier.align(Alignment.End).padding(5.dp), verticalAlignment = Alignment.Bottom) {
                    MessageBubbleContentInfo(isReplaced, holder)
                }
            } else {
                Layout(
                    content = {
                        senderContent()
                        Box(Modifier.layoutId(MessageBubbleMeasurePolicy.LayoutId.MESSAGE)) { content(showActionMenu) }
                        Row(
                            modifier =
                                Modifier.layoutId(MessageBubbleMeasurePolicy.LayoutId.TIMESTAMP)
                                    .padding(start = 5.dp, end = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            MessageBubbleContentInfo(isReplaced, holder)
                        }
                    },
                    measurePolicy = MessageBubbleMeasurePolicy,
                )
            }

            if (sendError != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    color = LocalContentColor.current.copy(alpha = 0.25f),
                )
                Box(Modifier.padding(start = 10.dp, end = 10.dp)) {
                    Text(text = sendError, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (trustState != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    color = LocalContentColor.current.copy(alpha = 0.25f),
                )
                MessageTrustInfo(trustState = trustState)
            }
        }
    }
}

@Composable
private fun MessageBubbleContentInfo(isReplaced: Boolean, holder: BaseTimelineElementHolderViewModel) {
    val i18n = DI.get<I18nView>()

    Row(verticalAlignment = Alignment.CenterVertically) {
        MessageTrustIndicator(holder)
        if (isReplaced) {
            Text(
                i18n.messageBubbleEdited(),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.paddingFromBaseline(0.dp).padding(end = 2.dp),
                maxLines = 1,
            )
        }
        Box(contentAlignment = Alignment.BottomEnd) {
            Text(
                holder.formattedTime,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.paddingFromBaseline(0.dp),
                maxLines = 1,
            )
        }
        ReadMarker(holder)
    }
}
