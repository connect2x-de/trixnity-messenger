package de.connect2x.messenger.compose.view.room.timeline.element.message

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.buttonPointerModifier
import de.connect2x.trixnity.messenger.compose.view.common.FileInfo
import de.connect2x.trixnity.messenger.compose.view.common.FileName
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.media.AudioPlayerView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.FileBasedRoomMessageTimelineElement
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.TextReply
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.bubble.ReferencedMessagePill
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.util.TextLastMessagePreview
import de.connect2x.trixnity.messenger.compose.view.theme.messengerIcons
import de.connect2x.trixnity.messenger.compose.view.util.ifNotNull
import de.connect2x.trixnity.messenger.compose.view.util.toClipEntry
import de.connect2x.trixnity.messenger.i18n.I18n
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.BaseTimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel.FileBased.Audio
import de.connect2x.trixnity.messenger.viewmodel.roomlist.RoomListElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.util.formatDuration
import kotlin.reflect.KClass

interface AudioRoomMessageTimelineElementView : TimelineElementView<Audio>

class AudioRoomMessageTimelineElementViewImpl : AudioRoomMessageTimelineElementView {
    override val supports: KClass<Audio> = Audio::class

    override suspend fun waitFor(element: Audio) {
        // no-op (has default size)
    }

    override fun isFocusable(): Boolean = true

    @Composable
    override fun createInTimeline(holder: BaseTimelineElementHolderViewModel, element: Audio, index: Int) {
        FileBasedRoomMessageTimelineElement(holder, element, index = index) { showActionMenu, onSave ->
            MessageAudio(element, showActionMenu, onSave)
        }
    }

    @Composable
    override fun createAsPreview(holder: TimelineElementHolderViewModel, element: Audio) {
        FileBasedRoomMessageTimelineElement(holder, element, isPreview = true, index = 0) { showActionMenu, onSave ->
            MessageAudio(element, showActionMenu, onSave)
        }
    }

    @Composable
    override fun createInMetadata(holder: TimelineElementHolderViewModel, element: Audio) {
        FileBasedRoomMessageTimelineElement(holder, element, isPreview = true, index = 0, showTrustState = true) {
            showActionMenu,
            onSave ->
            MessageAudio(element, showActionMenu, onSave)
        }
    }

    @Composable
    override fun createReplyInTimeline(
        holder: TimelineElementHolderViewModel,
        element: Audio,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    ) {
        ReplyMessageAudio(holder, element, modifier, interactionSource)
    }

    @Composable
    override fun createReplyInSendMessage(
        holder: TimelineElementHolderViewModel,
        element: Audio,
        modifier: Modifier,
        interactionSource: MutableInteractionSource,
    ) {
        ReplyMessageAudio(holder, element, modifier, interactionSource)
    }

    @Composable
    override fun createPreviewInRoomList(
        roomListElementViewModel: RoomListElementViewModel,
        holder: BaseTimelineElementHolderViewModel,
        element: Audio,
        style: TextStyle,
    ) {
        val i18n = DI.current.get<I18n>()
        TextLastMessagePreview(roomListElementViewModel, holder, i18n.roomListContentAudio(), style, false)
    }

    @Composable
    override fun getClipEntry(holder: BaseTimelineElementHolderViewModel, element: Audio): ClipEntry? =
        element.toClipEntry()

    override fun a11yLabel(element: Audio, i18n: I18nView): String {
        return "${i18n.commonAudio()}: ${element.name}, ${element.duration.ifNotNull { formatDuration(it) }}"
    }
}

@Composable
internal fun MessageAudio(element: Audio, showActionMenu: () -> Unit, onSave: () -> Unit) {
    if (element.audioPlayer == null) {
        NonPlayableAudioMessage(element, showActionMenu, onSave)
        return
    }

    DI.current
        .get<AudioPlayerView>()
        .Create(
            audio = element,
            viewModel = requireNotNull(element.audioPlayer),
            fallbackView = { NonPlayableAudioMessage(element, showActionMenu, onSave) },
        )
}

@Composable
internal fun NonPlayableAudioMessage(element: Audio, showActionMenu: () -> Unit, onSave: () -> Unit) {
    val i18n = DI.get<I18nView>()
    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row {
            Column(
                Modifier.width(IntrinsicSize.Max).padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    MaterialTheme.messengerIcons.typeAudio,
                    i18n.commonAudio(),
                    modifier =
                        Modifier.size(64.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { onSave() }, onLongPress = { showActionMenu() })
                            }
                            .buttonPointerModifier(),
                )
                FileInfo(element)
            }
        }
    }
}

@Composable
internal fun ReplyMessageAudio(
    holder: TimelineElementHolderViewModel,
    element: Audio,
    modifier: Modifier,
    interactionSource: MutableInteractionSource,
) {
    val i18n = DI.get<I18nView>()
    ReferencedMessagePill(
        holder = holder,
        element = element,
        modifier = modifier,
        interactionSource = interactionSource,
        content = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    MaterialTheme.messengerIcons.typeAudio,
                    i18n.commonAudio(),
                    Modifier.size(30.dp),
                    tint = Color.DarkGray,
                )
                FileName(element.name)
                if (element.hasCaption) {
                    TextReply(element, maxLines = 2)
                }
            }
        },
    )
}
