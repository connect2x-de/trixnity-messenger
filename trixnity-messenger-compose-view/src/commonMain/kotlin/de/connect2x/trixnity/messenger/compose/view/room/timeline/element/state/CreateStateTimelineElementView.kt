package de.connect2x.trixnity.messenger.compose.view.room.timeline.element.state

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.text.TextStyle
import de.connect2x.trixnity.messenger.compose.view.room.timeline.Indicator
import de.connect2x.trixnity.messenger.compose.view.room.timeline.IndicatorText
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.bubble.ReferencedMessagePill
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.util.TextLastMessagePreview
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.BaseTimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.state.CreateStateTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.roomlist.RoomListElementViewModel
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

interface CreateStateTimelineElementView : TimelineElementView<CreateStateTimelineElementViewModel>

class CreateStateTimelineElementViewImpl : CreateStateTimelineElementView {
    override val supports: KClass<CreateStateTimelineElementViewModel> = CreateStateTimelineElementViewModel::class

    override suspend fun waitFor(element: CreateStateTimelineElementViewModel) {
        element.message.filterNotNull().first()
    }

    override fun isFocusable(): Boolean = true

    @Composable
    override fun createInTimeline(
        holder: BaseTimelineElementHolderViewModel,
        element: CreateStateTimelineElementViewModel,
        index: Int,
    ) {
        StateElement(element)
    }

    @Composable
    override fun createAsPreview(holder: TimelineElementHolderViewModel, element: CreateStateTimelineElementViewModel) {
        StateElement(element)
    }

    @Composable
    override fun createInMetadata(
        holder: TimelineElementHolderViewModel,
        element: CreateStateTimelineElementViewModel,
    ) {
        StateElement(element)
    }

    @Composable
    override fun createReplyInTimeline(
        holder: TimelineElementHolderViewModel,
        element: CreateStateTimelineElementViewModel,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    ) {
        ReferencedMessagePill(
            holder = holder,
            element = element,
            modifier = modifier,
            interactionSource = interactionSource,
            content = { StateElement(element) },
        )
    }

    @Composable
    override fun createReplyInSendMessage(
        holder: TimelineElementHolderViewModel,
        element: CreateStateTimelineElementViewModel,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    ) {
        ReferencedMessagePill(
            holder = holder,
            element = element,
            modifier = modifier,
            interactionSource = interactionSource,
            content = { StateElement(element) },
        )
    }

    @Composable
    override fun createPreviewInRoomList(
        roomListElementViewModel: RoomListElementViewModel,
        holder: BaseTimelineElementHolderViewModel,
        element: CreateStateTimelineElementViewModel,
        style: TextStyle,
    ) {
        val message = element.message.collectAsState().value

        message?.let { TextLastMessagePreview(roomListElementViewModel, holder, message, style, true) }
    }

    @Composable
    override fun getClipEntry(
        holder: BaseTimelineElementHolderViewModel,
        element: CreateStateTimelineElementViewModel,
    ): ClipEntry? = null

    @Composable
    private fun StateElement(element: CreateStateTimelineElementViewModel) {
        val message = element.message.collectAsState().value
        message?.let {
            Indicator(MaterialTheme.colorScheme.tertiary, focusable = true) {
                IndicatorText(it, MaterialTheme.colorScheme.onTertiary)
            }
        }
    }
}
