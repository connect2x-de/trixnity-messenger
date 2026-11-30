package de.connect2x.trixnity.messenger.compose.view.room.timeline.element.util

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.richtext.SimplifiedRichTextDisplay
import de.connect2x.trixnity.messenger.compose.view.roomlist.room.LastMessage
import de.connect2x.trixnity.messenger.i18n.I18n
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.BaseTimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.OutboxElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.roomlist.RoomListElementViewModel

@Composable
fun TextBasedTimelineElementLastMessagePreview(
    roomListElementViewModel: RoomListElementViewModel,
    holder: BaseTimelineElementHolderViewModel,
    element: RoomMessageTimelineElementViewModel.TextBased<*>,
    style: TextStyle,
) {
    val formattedContent = element.formattedBodyContent
    val prefix = calculatePrefix(roomListElementViewModel, holder)

    LastMessage(prefix, style) {
        if (formattedContent != null) {
            SimplifiedRichTextDisplay(formattedContent)
        } else {
            Text(element.body, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TextLastMessagePreview(
    roomListElementViewModel: RoomListElementViewModel,
    holder: BaseTimelineElementHolderViewModel,
    lastMessage: String,
    style: TextStyle,
    isStateChange: Boolean,
) {
    val prefix = calculatePrefix(roomListElementViewModel, holder)

    LastMessage(prefix, style) {
        Text(lastMessage, overflow = TextOverflow.Ellipsis, fontStyle = if (isStateChange) FontStyle.Italic else null)
    }
}

@Composable
private fun calculatePrefix(
    roomListElementViewModel: RoomListElementViewModel,
    holder: BaseTimelineElementHolderViewModel,
): String? {
    val sender = holder.sender.collectAsState().value
    val isDraft = (holder as? OutboxElementHolderViewModel)?.isDraft?.collectAsState()?.value
    val isDirect = roomListElementViewModel.isDirect.collectAsState().value
    val isByMe = holder.isByMe
    val i18n = DI.current.get<I18n>()
    return when {
        isDraft == true -> i18n.roomListDraft()
        (isDirect == true) && !isByMe -> null
        isByMe -> i18n.roomListYou()
        else -> sender?.name
    }
}
