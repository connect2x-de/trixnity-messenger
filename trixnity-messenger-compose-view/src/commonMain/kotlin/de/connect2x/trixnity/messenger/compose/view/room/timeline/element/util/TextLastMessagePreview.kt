package de.connect2x.trixnity.messenger.compose.view.room.timeline.element.util

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import de.connect2x.trixnity.messenger.compose.view.richtext.SimplifiedRichTextDisplay
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.LastMessage
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel

@Composable
fun TextBasedTimelineElementLastMessagePreview(
    element: RoomMessageTimelineElementViewModel.TextBased<*>,
    sender: String?,
    modifier: Modifier,
    maxLines: Int,
    style: TextStyle,
) {
    val formattedContent = element.formattedBodyContent

    LastMessage(sender, modifier, maxLines, style) {
        if (formattedContent != null) {
            SimplifiedRichTextDisplay(formattedContent)
        } else {
            Text(element.body, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TextLastMessagePreview(
    lastMessage: String,
    sender: String?,
    modifier: Modifier,
    maxLines: Int,
    style: TextStyle,
    isStateChange: Boolean,
) {
    LastMessage(sender, modifier, maxLines, style) {
        Text(
            lastMessage,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            fontStyle = if (isStateChange) FontStyle.Italic else null,
        )
    }
}
