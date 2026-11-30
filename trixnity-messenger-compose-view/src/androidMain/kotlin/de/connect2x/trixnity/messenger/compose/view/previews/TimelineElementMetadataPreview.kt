package de.connect2x.trixnity.messenger.compose.view.previews

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.compose.view.previews.util.InitMessengerPreview
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata.TimelineElementMetadata
import de.connect2x.trixnity.messenger.util.html.HtmlNode
import de.connect2x.trixnity.messenger.util.html.HtmlVisitor
import de.connect2x.trixnity.messenger.viewmodel.UserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.room.settings.PreviewTimelineElementMetadataViewModel1
import de.connect2x.trixnity.messenger.viewmodel.room.settings.TimelineElementMetadataViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.PreviewTimelineElementViewModel1
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementMention
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Preview(showBackground = true, backgroundColor = 0xFFFFFF)
@Composable
private fun TimelineElementMetadataPreview() {
    InitMessengerPreview {
        TimelineElementMetadata(
            viewModel = PreviewTimelineElementMetadataViewModel1(),
            isBottomOfStack = false,
            isSinglePane = true,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFF, widthDp = 420, heightDp = 900)
@Composable
private fun TimelineElementMetadataTrustStatesPreview() {
    val viewModel = remember { createTrustStatesMetadataViewModel() }

    InitMessengerPreview {
        TimelineElementMetadata(viewModel = viewModel, isBottomOfStack = false, isSinglePane = true)
    }
}

private fun createTrustStatesMetadataViewModel(): TimelineElementMetadataViewModel {
    val base = PreviewTimelineElementMetadataViewModel1()
    val baseElement = base.element.value
    val alice = UserInfoElement(userId = UserId("@alice:localhost"), name = "Alice", initials = "A")
    val bob = UserInfoElement(userId = UserId("@bob:localhost"), name = "Bob", initials = "B")

    val history =
        listOf(
            createPreviewHistoryHolder(
                id = "\$trust-neutral:localhost",
                body = "Original message (trusted)",
                trustState = TrustState.Neutral,
                time = "12:10",
                baseElement = baseElement,
            ),
            createPreviewHistoryHolder(
                id = "\$trust-backup:localhost",
                body = "Edit 1 (from key backup)",
                trustState = TrustState.Backup,
                time = "12:11",
                isReplaced = true,
                baseElement = baseElement,
            ),
            createPreviewHistoryHolder(
                id = "\$trust-shared:localhost",
                body = "Edit 2 (shared key)",
                trustState = TrustState.Shared(senders = listOf(alice, bob)),
                time = "12:12",
                isReplaced = true,
                baseElement = baseElement,
            ),
            createPreviewHistoryHolder(
                id = "\$trust-warning-unverified:localhost",
                body = "Edit 3 (unverified device)",
                trustState =
                    TrustState.Warning(
                        message = "This message was sent from an unverified device. Its sender could not be confirmed."
                    ),
                time = "12:13",
                isReplaced = true,
                baseElement = baseElement,
            ),
            createPreviewHistoryHolder(
                id = "\$trust-warning-shared:localhost",
                body = "Edit 4 (shared from blocked device)",
                trustState =
                    TrustState.Warning(
                        message = "This message was shared by a blocked device and cannot be trusted.",
                        senders = listOf(alice),
                    ),
                time = "12:14",
                isReplaced = true,
                baseElement = baseElement,
            ),
        )

    return object : TimelineElementMetadataViewModel by base {
        override val elementHistory: StateFlow<List<TimelineElementHolderViewModel>?> = MutableStateFlow(history)
        override val element: StateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(history.last())
    }
}

private fun createPreviewHistoryHolder(
    id: String,
    body: String,
    trustState: TrustState,
    time: String,
    isReplaced: Boolean = false,
    baseElement: TimelineElementHolderViewModel?,
): TimelineElementHolderViewModel {
    val delegate =
        PreviewTimelineElementViewModel1().apply {
            this.element.value =
                object : RoomMessageTimelineElementViewModel.TextBased.Text {
                    override val body: String = body
                    override val formattedBody: String? = null
                    override val formattedBodyContent: HtmlNode.HtmlElement = HtmlVisitor.process(body)
                    override val mentionsInBody: Map<IntRange, StateFlow<TimelineElementMention>> = emptyMap()
                    override val mentionsInFormattedBody: StateFlow<Map<String, TimelineElementMention?>> =
                        MutableStateFlow(emptyMap())
                    override val isMentioned: Boolean = false

                    override fun openMention(mention: TimelineElementMention) {}

                    override suspend fun loadInlineImage(uri: String, width: Int, height: Int): ByteArray? = null
                }
            this.showSender.value = false
            this.repliedElement.value = null
            this.isReplaced.value = isReplaced
            this.trustState.value = trustState
            if (baseElement != null) {
                this.sender.value = baseElement.sender.value
                baseElement.reactions.value?.let { this.reactions.value = it }
                baseElement.readers.value?.let { this.readers.value = it }
            }
        }
    return object : TimelineElementHolderViewModel by delegate {
        override val eventId: EventId = EventId(id)
        override val key: String = id
        override val formattedTime: String = time
    }
}
