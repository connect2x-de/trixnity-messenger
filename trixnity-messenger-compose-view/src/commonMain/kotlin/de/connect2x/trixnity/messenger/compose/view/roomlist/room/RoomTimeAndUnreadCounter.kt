package de.connect2x.trixnity.messenger.compose.view.roomlist.room

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.NotificationAndUnreadMarker
import de.connect2x.trixnity.messenger.compose.view.common.Tooltip
import de.connect2x.trixnity.messenger.compose.view.common.VerySmallSpacer
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.viewmodel.roomlist.RoomListElementViewModel
import kotlin.math.roundToInt

@Composable
fun RoomTimeAndUnreadMessagesCounter(roomListElementViewModel: RoomListElementViewModel, showRoomTime: Boolean = true) {
    val isUnread = roomListElementViewModel.isUnread.collectAsState().value
    val notificationCount = roomListElementViewModel.notificationCount.collectAsState().value
    val actionVisibility = animateFloatAsState(targetValue = if (showRoomTime) 1f else 0f).value
    val i18n = DI.current.get<I18nView>()
    Tooltip(
        {
            when {
                notificationCount != null -> Text(i18n.unreadMessageCount(notificationCount))
                isUnread == true -> Text(i18n.indicatorUnreadMessages())
            }
        },
        modifier = Modifier,
        enabled = notificationCount != null || isUnread == true,
    ) {
        Column(modifier = Modifier, horizontalAlignment = Alignment.End) {
            Row {
                RoomListElementSymbols(roomListElementViewModel)
                VerySmallSpacer()
                Box(Modifier.alpha(actionVisibility)) { RoomTime(roomListElementViewModel) }
            }
            VerySmallSpacer()
            NotificationAndUnreadMarker(notificationCount, isUnread)
        }
    }
}

/**
 * Displays the sender and a given preview of the last message
 *
 * @param lastMessageStyle the textStyle of the sender and preview. Is also provided to the preview via [LocalTextStyle]
 * @param prefix a prefix that is displayed in front of the message, separated by a colon
 */
@Composable
fun LastMessage(
    prefix: String?,
    modifier: Modifier,
    maxLines: Int,
    lastMessageStyle: TextStyle,
    lastMessagePreview: @Composable () -> Unit,
) {
    val senderMaxSpaceFraction = 0.2f
    val lineHeight = with(LocalDensity.current) { lastMessageStyle.lineHeight.toDp() }

    val maxLineHeight = lineHeight * maxLines

    /*
     * This is custom to give us granular control over the layout of the last message (and the sender). It behaves according to the following structure:
     * 1. If the sender is null, give all available space to the preview
     * 2. If the sender is not null, test if all elements can fit into the available space (if not, there is an overflow)
     * 3. If there is an overflow, give a fraction of space to the sender (by default 20%) while making sure the colon is still displayed and give the remaining space to the preview
     * 4. If there is no overflow, give the elements all the space they need
     */
    Layout(
        modifier = modifier.heightIn(lineHeight, maxLineHeight),
        content = {
            CompositionLocalProvider(LocalTextStyle provides lastMessageStyle) {
                prefix?.let {
                    Text(prefix, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(": ")
                }
                Box { lastMessagePreview() }
            }
        },
    ) { measurables, constraints ->
        if (prefix == null) {
            val previewPlaceable = measurables.first().measure(constraints)
            layout(previewPlaceable.width, previewPlaceable.height) { previewPlaceable.place(0, 0) }
        } else {
            val hasOverflow = measurables.sumOf { it.maxIntrinsicWidth(constraints.maxHeight) } > constraints.maxWidth

            if (hasOverflow) {
                val colonPlaceable = measurables[1].measure(constraints)
                val remainingConstraints = constraints.copy(maxWidth = constraints.maxWidth - colonPlaceable.width)

                val senderConstraints =
                    remainingConstraints.copy(
                        maxWidth = (remainingConstraints.maxWidth * senderMaxSpaceFraction).roundToInt(),
                        maxHeight = lineHeight.roundToPx(),
                    )
                val senderPlaceable = measurables[0].measure(senderConstraints)
                val previewConstraints =
                    remainingConstraints.copy(maxWidth = remainingConstraints.maxWidth - senderPlaceable.width)
                val placeables = buildList {
                    add(senderPlaceable)
                    add(colonPlaceable)
                    add(measurables[2].measure(previewConstraints))
                }
                var xPos = 0
                val width = placeables.sumOf { it.width }
                val height = placeables.maxOf { it.height }
                layout(width, height) {
                    placeables.forEach {
                        it.placeRelative(xPos, 0)
                        xPos += it.width
                    }
                }
            } else {
                val placeables = measurables.map { it.measure(constraints) }
                var xPos = 0
                val width = placeables.sumOf { it.width }
                val height = placeables.maxOf { it.height }
                layout(width, height) {
                    placeables.forEach {
                        it.placeRelative(xPos, 0)
                        xPos += it.width
                    }
                }
            }
        }
    }
}
