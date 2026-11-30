package de.connect2x.trixnity.messenger.compose.view.previews

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.compose.view.previews.util.InitMessengerPreview
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.message.TextBasedRoomMessageTimelineElementView
import de.connect2x.trixnity.messenger.util.html.HtmlNode
import de.connect2x.trixnity.messenger.util.html.HtmlVisitor
import de.connect2x.trixnity.messenger.viewmodel.UserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.PreviewTimelineElementViewModel1
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.PreviewTimelineElementViewModel2
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementMention
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private data class TrustLevelPreviewCase(val label: String, val trustState: TrustState, val isByMe: Boolean = false)

@SuppressLint("StateFlowValueCalledInComposition")
@Preview(showBackground = true, backgroundColor = 0xFFFFFF, widthDp = 420, heightDp = 800)
@Composable
fun MessageTrustLevelPreview() {
    val aliceInfo = UserInfoElement(userId = UserId("@alice:localhost"), name = "Alice", initials = "A")
    val bobInfo = UserInfoElement(userId = UserId("@bob:localhost"), name = "Bob", initials = "B")
    val aliceOnly = listOf(aliceInfo)
    val bothSenders = listOf(aliceInfo, bobInfo)

    val cases =
        listOf(
            TrustLevelPreviewCase(label = "Neutral (other)", trustState = TrustState.Neutral),
            TrustLevelPreviewCase(label = "Neutral (own)", trustState = TrustState.Neutral, isByMe = true),
            TrustLevelPreviewCase(label = "Backup (other)", trustState = TrustState.Backup),
            TrustLevelPreviewCase(label = "Backup (own)", trustState = TrustState.Backup, isByMe = true),
            TrustLevelPreviewCase(label = "Shared (other)", trustState = TrustState.Shared(senders = bothSenders)),
            TrustLevelPreviewCase(
                label = "Warning / Unencrypted",
                trustState =
                    TrustState.Warning(
                        "This message was sent unencrypted and could have been read or modified by others."
                    ),
            ),
            TrustLevelPreviewCase(
                label = "Warning / UnverifiedDevice",
                trustState =
                    TrustState.Warning(
                        "This message was sent from an unverified device. Its sender could not be confirmed."
                    ),
            ),
            TrustLevelPreviewCase(
                label = "Warning / BlockedDevice (own)",
                trustState = TrustState.Warning("This message was sent from a blocked device and cannot be trusted."),
                isByMe = true,
            ),
            TrustLevelPreviewCase(
                label = "Warning / UnknownDevice (own)",
                trustState =
                    TrustState.Warning(
                        "The device that sent this message is unknown, so its authenticity could not be verified."
                    ),
                isByMe = true,
            ),
            TrustLevelPreviewCase(
                label = "Warning / SharedFromUnverifiedDevice",
                trustState =
                    TrustState.Warning(
                        message =
                            "This message was shared by Alice (@alice:localhost) from an unverified device, so its authenticity could not be confirmed.",
                        senders = aliceOnly,
                    ),
            ),
            TrustLevelPreviewCase(
                label = "Warning / SharedFromBlockedDevice",
                trustState =
                    TrustState.Warning(
                        message =
                            "This message was shared by Alice (@alice:localhost) from a blocked device and cannot be trusted.",
                        senders = aliceOnly,
                    ),
            ),
            TrustLevelPreviewCase(
                label = "Warning / SharedFromUnknownDevice",
                trustState =
                    TrustState.Warning(
                        message =
                            "This message was shared by Alice (@alice:localhost), Bob (@bob:localhost) from an unknown device, so its authenticity could not be verified.",
                        senders = bothSenders,
                    ),
            ),
        )

    InitMessengerPreview {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cases.forEachIndexed { index, previewCase ->
                val holder =
                    if (previewCase.isByMe) {
                        PreviewTimelineElementViewModel1().apply {
                            showSender.value = false
                            repliedElement.value = null
                            trustState.value = previewCase.trustState
                        }
                    } else {
                        PreviewTimelineElementViewModel2().apply {
                            showSender.value = false
                            trustState.value = previewCase.trustState
                        }
                    }
                val element =
                    object : RoomMessageTimelineElementViewModel.TextBased.Text {
                        override val body: String = previewCase.label
                        override val formattedBody: String? = null
                        override val formattedBodyContent: HtmlNode.HtmlElement = HtmlVisitor.process(previewCase.label)
                        override val mentionsInBody: Map<IntRange, StateFlow<TimelineElementMention>> = emptyMap()
                        override val mentionsInFormattedBody: StateFlow<Map<String, TimelineElementMention?>> =
                            MutableStateFlow(emptyMap())
                        override val isMentioned: Boolean = false

                        override fun openMention(mention: TimelineElementMention) {}

                        override suspend fun loadInlineImage(uri: String, width: Int, height: Int): ByteArray? = null
                    }
                TextBasedRoomMessageTimelineElementView(holder, element, isPreview = true, index = index)
            }
        }
    }
}
