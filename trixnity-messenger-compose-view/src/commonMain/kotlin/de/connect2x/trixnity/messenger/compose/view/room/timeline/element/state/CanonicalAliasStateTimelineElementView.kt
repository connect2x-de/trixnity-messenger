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
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.state.CanonicalAliasStateTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.roomlist.RoomListElementViewModel
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

interface CanonicalAliasStateTimelineElementView : TimelineElementView<CanonicalAliasStateTimelineElementViewModel>

class CanonicalAliasStateTimelineElementViewImpl : CanonicalAliasStateTimelineElementView {
    override val supports: KClass<CanonicalAliasStateTimelineElementViewModel> =
        CanonicalAliasStateTimelineElementViewModel::class

    override suspend fun waitFor(element: CanonicalAliasStateTimelineElementViewModel) {
        element.changeMessage.filterNotNull().first()
    }

    override fun isFocusable(): Boolean = true

    @Composable
    override fun createInTimeline(
        holder: BaseTimelineElementHolderViewModel,
        element: CanonicalAliasStateTimelineElementViewModel,
        index: Int,
    ) {
        StateElement(element)
    }

    @Composable
    override fun createAsPreview(
        holder: TimelineElementHolderViewModel,
        element: CanonicalAliasStateTimelineElementViewModel,
    ) {
        StateElement(element)
    }

    @Composable
    override fun createInMetadata(
        holder: TimelineElementHolderViewModel,
        element: CanonicalAliasStateTimelineElementViewModel,
    ) {
        StateElement(element)
    }

    @Composable
    override fun createReplyInTimeline(
        holder: TimelineElementHolderViewModel,
        element: CanonicalAliasStateTimelineElementViewModel,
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
        element: CanonicalAliasStateTimelineElementViewModel,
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
        element: CanonicalAliasStateTimelineElementViewModel,
        style: TextStyle,
    ) {
        val changeMessage = element.changeMessage.collectAsState().value

        changeMessage?.let {
            it.lastOrNull()?.let { TextLastMessagePreview(roomListElementViewModel, holder, it, style, true) }
        }
    }

    @Composable
    override fun getClipEntry(
        holder: BaseTimelineElementHolderViewModel,
        element: CanonicalAliasStateTimelineElementViewModel,
    ): ClipEntry? = null

    @Composable
    private fun StateElement(element: CanonicalAliasStateTimelineElementViewModel) {
        val changeMessage = element.changeMessage.collectAsState().value
        changeMessage?.forEach {
            Indicator(MaterialTheme.colorScheme.tertiary, focusable = true) {
                IndicatorText(it, MaterialTheme.colorScheme.onTertiary)
            }
        }
    }
}
