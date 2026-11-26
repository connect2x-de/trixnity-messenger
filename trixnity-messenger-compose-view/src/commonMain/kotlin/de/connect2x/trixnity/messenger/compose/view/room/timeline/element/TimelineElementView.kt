package de.connect2x.trixnity.messenger.compose.view.room.timeline.element

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.text.TextStyle
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.util.TextLastMessagePreview
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.BaseTimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.roomlist.RoomListElementViewModel
import kotlin.reflect.KClass

interface TimelineElementView<V : TimelineElementViewModel<*>> {
    val supports: KClass<out V>

    suspend fun waitFor(element: V)

    fun isFocusable(): Boolean

    @Composable fun createInTimeline(holder: BaseTimelineElementHolderViewModel, element: V, index: Int)

    @Composable fun createAsPreview(holder: TimelineElementHolderViewModel, element: V)

    @Composable fun createInMetadata(holder: TimelineElementHolderViewModel, element: V)

    @Composable
    fun createReplyInTimeline(
        holder: TimelineElementHolderViewModel,
        element: V,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    )

    @Composable
    fun createReplyInSendMessage(
        holder: TimelineElementHolderViewModel,
        element: V,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    )

    @Composable
    fun createPreviewInRoomList(
        roomListElementViewModel: RoomListElementViewModel,
        holder: BaseTimelineElementHolderViewModel,
        element: V,
        style: TextStyle = LocalTextStyle.current,
    )

    @Composable fun getClipEntry(holder: BaseTimelineElementHolderViewModel, element: V): ClipEntry?

    /**
     * Optional label for accessibility. This is read to a user when the timeline element is focused in the timeline.
     *
     * Do not include any common metadata like the sender or timestamps of messages here. Those are provided
     * automatically.
     */
    fun a11yLabel(element: V, i18n: I18nView): String? = null
}

object EmptyTimelineElementView : TimelineElementView<TimelineElementViewModel<*>> {
    override val supports: KClass<TimelineElementViewModel.Empty>
        get() = TimelineElementViewModel.Empty::class

    override suspend fun waitFor(element: TimelineElementViewModel<*>) {}

    override fun isFocusable(): Boolean = false

    @Composable
    override fun createInTimeline(
        holder: BaseTimelineElementHolderViewModel,
        element: TimelineElementViewModel<*>,
        index: Int,
    ) {}

    @Composable
    override fun createAsPreview(holder: TimelineElementHolderViewModel, element: TimelineElementViewModel<*>) {}

    @Composable
    override fun createInMetadata(holder: TimelineElementHolderViewModel, element: TimelineElementViewModel<*>) {}

    @Composable
    override fun createReplyInSendMessage(
        holder: TimelineElementHolderViewModel,
        element: TimelineElementViewModel<*>,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    ) {}

    @Composable
    override fun getClipEntry(
        holder: BaseTimelineElementHolderViewModel,
        element: TimelineElementViewModel<*>,
    ): ClipEntry? = null

    @Composable
    override fun createReplyInTimeline(
        holder: TimelineElementHolderViewModel,
        element: TimelineElementViewModel<*>,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    ) {}

    @Composable
    override fun createPreviewInRoomList(
        roomListElementViewModel: RoomListElementViewModel,
        holder: BaseTimelineElementHolderViewModel,
        element: TimelineElementViewModel<*>,
        style: TextStyle,
    ) {
        val i18n = DI.current.get<I18nView>()

        TextLastMessagePreview(roomListElementViewModel, holder, i18n.commonUnknown(), style, true)
    }
}
