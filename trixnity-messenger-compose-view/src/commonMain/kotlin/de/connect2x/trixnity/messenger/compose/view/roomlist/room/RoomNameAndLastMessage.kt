package de.connect2x.trixnity.messenger.compose.view.roomlist.room

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.Tooltip
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementViewSelector
import de.connect2x.trixnity.messenger.i18n.I18n
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.OutboxElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.roomlist.RoomListElementViewModel

@Composable
fun RoomName(roomName: String?, modifier: Modifier = Modifier) {
    Tooltip({ Text(roomName ?: " ") }) {
        Row(modifier) {
            Text( // cannot be SelectableText as this will require focus and tabbing through the room list is painful
                text = roomName ?: " ",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun RoomTime(roomListElementViewModel: RoomListElementViewModel, modifier: Modifier = Modifier) {
    val time = roomListElementViewModel.time.collectAsState().value
    Row { Text(time ?: " ", style = MaterialTheme.typography.labelMedium, maxLines = 1) }
}

@Composable
private fun TypingPreviewOrLastMessage(
    roomListElementViewModel: RoomListElementViewModel,
    maxLines: Int,
    style: TextStyle,
) {
    val usersTyping = roomListElementViewModel.usersTyping.collectAsState().value
    when {
        usersTyping != null -> {
            Text(
                usersTyping,
                style = style,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        else -> {
            val timelineElementViewSelector = DI.get<TimelineElementViewSelector>()
            val timelineElementHolderViewModel = roomListElementViewModel.lastEventViewModel.collectAsState().value
            val timelineElementViewModel = timelineElementHolderViewModel?.element?.collectAsState()?.value
            val sender = timelineElementHolderViewModel?.sender?.collectAsState()?.value
            val isDraft =
                (timelineElementHolderViewModel as? OutboxElementHolderViewModel)?.isDraft?.collectAsState()?.value
            val isDirect = roomListElementViewModel.isDirect.collectAsState().value
            val lineHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
            val i18n = DI.current.get<I18n>()

            Box(Modifier.heightIn(lineHeight, lineHeight * maxLines)) {
                if (timelineElementViewModel != null) {
                    timelineElementViewSelector.createPreviewInRoomList(
                        timelineElementViewModel,
                        prefix =
                            when {
                                isDraft == true -> i18n.roomListDraft()
                                (isDirect == true) && !timelineElementHolderViewModel.isByMe -> null
                                timelineElementHolderViewModel.isByMe -> i18n.roomListYou()
                                else -> sender?.name
                            },
                        maxLines = maxLines,
                        style = style,
                    )
                }
            }
        }
    }
}

@Composable
fun ColumnScope.RoomNameAndLastMessage(roomListElementViewModel: RoomListElementViewModel) {
    val roomName = roomListElementViewModel.roomName.collectAsState().value
    val lastMessageStyle = MaterialTheme.typography.bodyMedium

    RoomName(roomName)
    Tooltip({
        Box(Modifier.widthIn(0.dp, 300.dp)) {
            TypingPreviewOrLastMessage(roomListElementViewModel, 5, lastMessageStyle)
        }
    }) {
        TypingPreviewOrLastMessage(roomListElementViewModel, 1, lastMessageStyle)
    }
}
