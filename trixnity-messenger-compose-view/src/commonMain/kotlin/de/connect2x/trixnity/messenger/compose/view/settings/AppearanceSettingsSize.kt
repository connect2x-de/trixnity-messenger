package de.connect2x.trixnity.messenger.compose.view.settings

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.core.model.EventId
import de.connect2x.trixnity.core.model.RoomId
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.modifier.resetMinHeaderHeight
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.TimelineElementViewSelector
import de.connect2x.trixnity.messenger.compose.view.theme.DefaultSizes
import de.connect2x.trixnity.messenger.compose.view.theme.SystemDensity
import de.connect2x.trixnity.messenger.compose.view.theme.components
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedButton
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedListItemSwitch
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedSlider
import de.connect2x.trixnity.messenger.util.html.HtmlNode
import de.connect2x.trixnity.messenger.util.html.HtmlVisitor
import de.connect2x.trixnity.messenger.viewmodel.UserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementMention
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.message.RoomMessageTimelineElementViewModel
import de.connect2x.trixnity.messenger.viewmodel.settings.AppearanceSettingsViewModel
import de.connect2x.trixnity.messenger.viewmodel.util.EventReactions
import kotlin.math.round
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface AppearanceSettingsSizeView {
    @Composable fun ColumnScope.create(appearanceSettingsViewModel: AppearanceSettingsViewModel)
}

@Composable
fun ColumnScope.AppearanceSettingsSize(appearanceSettingsViewModel: AppearanceSettingsViewModel) {
    with(DI.get<AppearanceSettingsSizeView>()) { create(appearanceSettingsViewModel) }
}

class AppearanceSettingsSizeViewImpl : AppearanceSettingsSizeView {
    @Composable
    override fun ColumnScope.create(appearanceSettingsViewModel: AppearanceSettingsViewModel) {
        val i18n = DI.get<I18nView>()
        val defaultSizes = DI.get<DefaultSizes>()
        val applySystemSizes by appearanceSettingsViewModel.applySystemSizes.collectAsState()

        // Font size
        val fontSize = appearanceSettingsViewModel.fontSize.collectAsState().value ?: defaultSizes.fontSize
        var newFontSize by remember { mutableStateOf(-1F) }
        val finalNewFontSize = if (newFontSize != -1F && newFontSize != fontSize) newFontSize else fontSize
        val fontSizeRange = defaultSizes.maxFontSize.minus(defaultSizes.minFontSize)
        val fontSizeSteps = fontSizeRange.div(0.05).roundToInt()

        // Display size
        val displaySize = appearanceSettingsViewModel.displaySize.collectAsState().value ?: defaultSizes.displaySize
        var newDisplaySize by remember { mutableStateOf(-1F) }
        val finalNewDisplaySize =
            if (newDisplaySize != -1F && newDisplaySize != displaySize) newDisplaySize else displaySize
        val displaySizeRange = defaultSizes.maxDisplaySize.minus(defaultSizes.minDisplaySize)
        val displaySizeSteps = displaySizeRange.div(0.05).roundToInt()

        // Preview
        val systemDensity = SystemDensity.current
        Column(
            Modifier.padding(end = 10.dp)
                .fillMaxWidth(1.0f)
                .height(200.dp)
                // remove this from the focus chain and hide it from accessibility
                .clearAndSetSemantics { hideFromAccessibility() }
                .focusProperties { onEnter = { cancelFocusChange() } }
                .focusGroup()
        ) {
            CompositionLocalProvider(
                LocalDensity provides
                    Density(systemDensity.density * finalNewDisplaySize, systemDensity.fontScale * finalNewFontSize)
            ) {
                MessagePreviewContent(PreviewTimelineElementViewModel1())
                MessagePreviewContent(PreviewTimelineElementViewModel2())
            }
        }
        Spacer(Modifier.height(30.dp))
        HorizontalDivider()
        Spacer(Modifier.height(5.dp))

        // Settings
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThemedListItemSwitch(
                style = MaterialTheme.components.settingsItem,
                headlineContent = { Text(i18n.appearanceSizesApplySystemHeading()) },
                supportingContent = { Text(i18n.appearanceSizesApplySystemExplanation()) },
                selected = applySystemSizes,
                onChange = {
                    appearanceSettingsViewModel.toggleApplySystemSizes()
                    newFontSize = -1F
                    newDisplaySize = -1F

                    resetMinHeaderHeight()
                    appearanceSettingsViewModel.setDisplaySize(defaultSizes.displaySize)
                    appearanceSettingsViewModel.setFontSize(defaultSizes.fontSize)
                },
            )
        }

        Column(Modifier.padding(16.dp).fillMaxSize()) {
            Row(Modifier.padding(2.dp)) {
                Text(
                    text = "${i18n.appearanceFontSizeHeading()}:",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.weight(1.0f))
                Text(
                    text = "${round(finalNewFontSize * 100).toInt()}%",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            ThemedSlider(
                value = finalNewFontSize,
                onValueChange = { newFontSize = it },
                steps = fontSizeSteps,
                valueRange = defaultSizes.minFontSize..defaultSizes.maxFontSize,
                enabled = !applySystemSizes,
            )
            Spacer(Modifier.height(5.dp))

            Row(Modifier.padding(2.dp)) {
                Text(
                    text = "${i18n.appearanceDisplaySizeHeading()}:",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.weight(1.0f))
                Text(
                    text = "${round(finalNewDisplaySize * 100).toInt()}%",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            ThemedSlider(
                value = finalNewDisplaySize,
                onValueChange = { newDisplaySize = it },
                valueRange = defaultSizes.minDisplaySize..defaultSizes.maxDisplaySize,
                steps = displaySizeSteps,
                enabled = !applySystemSizes,
            )

            Spacer(Modifier.height(10.dp))

            ThemedButton(
                style = MaterialTheme.components.primaryButton,
                enabled = !applySystemSizes,
                onClick = {
                    resetMinHeaderHeight()
                    appearanceSettingsViewModel.setDisplaySize(finalNewDisplaySize)
                    appearanceSettingsViewModel.setFontSize(finalNewFontSize)
                },
            ) {
                Text(i18n.appearanceSizesApply())
            }
        }
    }
}

@Composable
private fun MessagePreviewContent(messageHolder: TimelineElementHolderViewModel) {
    val element = messageHolder.element.collectAsState().value
    val timelineElementViewSelector = DI.get<TimelineElementViewSelector>()
    Column { element?.let { element -> timelineElementViewSelector.createAsPreview(messageHolder, element, 0) } }
}

private class PreviewTimelineElementViewModel1 : TimelineElementHolderViewModel {
    override val roomId: RoomId = RoomId("!room")
    override val eventId: EventId = EventId("\$1:localhost")
    override val key: String = eventId.full
    override val isSent: StateFlow<Boolean> = MutableStateFlow(false)
    override val element: MutableStateFlow<TimelineElementViewModel<*>?> =
        MutableStateFlow(
            object : RoomMessageTimelineElementViewModel.TextBased.Text {
                override val body: String = "Hello everyone!"
                override val formattedBody: String = "Hello <b/>everyone!"
                override val formattedBodyContent: HtmlNode.HtmlElement = HtmlVisitor.process(formattedBody)
                override val mentionsInBody: Map<IntRange, MutableStateFlow<TimelineElementMention>> = mapOf()
                override val mentionsInFormattedBody: StateFlow<Map<String, TimelineElementMention?>> =
                    MutableStateFlow(mapOf())
                override val isMentioned: Boolean = false

                override fun openMention(mention: TimelineElementMention) {}

                override suspend fun loadInlineImage(uri: String, width: Int, height: Int): ByteArray? = null
            }
        )
    override val isFirstInUserSequence: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val formattedTime: String = "12:12"
    override val formattedDate: String = "21.11.2024"
    override val isByMe: Boolean = true
    override val sender: MutableStateFlow<UserInfoElement?> =
        MutableStateFlow(UserInfoElement(UserId("alice", "server"), "Alice", "A"))
    override val showSender: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val showBigGapBefore: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val isReply: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val showUnreadMarker: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorBefore: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorAfter: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isRead: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val canBeReactedTo: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isReplaced: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val sendError: StateFlow<String?> = MutableStateFlow(null)
    override val canBeEdited: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val canBeRedacted: MutableStateFlow<Boolean> = MutableStateFlow(false)
    @Deprecated("when supported by the homeserver, redactions are applied immediately")
    override val redactionInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val redactionError: MutableStateFlow<String?> = MutableStateFlow(null)
    override val showRedactionWarning: StateFlow<Boolean> = MutableStateFlow(true)
    override val canBeRepliedTo: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val canBeReported: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val reactions: MutableStateFlow<EventReactions> = MutableStateFlow(EventReactions(setOf()))
    override val highlight: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val readers: StateFlow<List<UserInfoElement>?> = MutableStateFlow(emptyList())
    override val repliedElement: StateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(null)
    override val trustState: StateFlow<TrustState?> = MutableStateFlow(null)

    override fun replace() {}

    override fun endReplace() {}

    override fun redact() {}

    override fun acceptRedactionWarning() {}

    override fun cancelRedactionWarning() {}

    override fun reply() {}

    override fun endReply() {}

    override fun report() {}

    override fun addReaction(reaction: String) {}

    override fun removeReaction(reaction: String) {}

    override fun openTimelineElementMetadata() {}

    override fun openSenderProfile() {}

    override fun jumpTo() {}
}

private class PreviewTimelineElementViewModel2 : TimelineElementHolderViewModel {
    override val roomId: RoomId = RoomId("!room")
    override val eventId: EventId = EventId("\$2:localhost")
    override val key: String = eventId.full
    override val isSent: StateFlow<Boolean> = MutableStateFlow(false)
    override val element: MutableStateFlow<TimelineElementViewModel<*>?> =
        MutableStateFlow(
            object : RoomMessageTimelineElementViewModel.TextBased.Text {
                override val body: String = "Hello!"
                override val formattedBody: String = "Hello!"
                override val formattedBodyContent: HtmlNode.HtmlElement = HtmlVisitor.process(formattedBody)
                override val mentionsInBody: Map<IntRange, MutableStateFlow<TimelineElementMention>> = mapOf()
                override val mentionsInFormattedBody: StateFlow<Map<String, TimelineElementMention?>> =
                    MutableStateFlow(mapOf())
                override val isMentioned: Boolean = false

                override fun openMention(mention: TimelineElementMention) {}

                override suspend fun loadInlineImage(uri: String, width: Int, height: Int): ByteArray? = null
            }
        )
    override val isFirstInUserSequence: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val formattedTime: String = "12:24"
    override val formattedDate: String = "21.11.2024"
    override val isByMe: Boolean = false
    override val sender: MutableStateFlow<UserInfoElement?> =
        MutableStateFlow(UserInfoElement(UserId("bob", "server"), "Bob", "B"))
    override val showSender: MutableStateFlow<Boolean?> = MutableStateFlow(true)
    override val showBigGapBefore: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val showUnreadMarker: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorBefore: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val showLoadingIndicatorAfter: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isRead: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val canBeReactedTo: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val isReplaced: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val sendError: StateFlow<String?> = MutableStateFlow(null)
    override val isReply: MutableStateFlow<Boolean?> = MutableStateFlow(false)
    override val canBeEdited: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val canBeRedacted: MutableStateFlow<Boolean> = MutableStateFlow(false)
    @Deprecated("when supported by the homeserver, redactions are applied immediately")
    override val redactionInProgress: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val redactionError: MutableStateFlow<String?> = MutableStateFlow(null)
    override val showRedactionWarning: StateFlow<Boolean> = MutableStateFlow(true)
    override val canBeRepliedTo: MutableStateFlow<Boolean> = MutableStateFlow(true)
    override val canBeReported: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val reactions: MutableStateFlow<EventReactions> = MutableStateFlow(EventReactions(setOf()))
    override val highlight: MutableStateFlow<Boolean> = MutableStateFlow(false)
    override val readers: StateFlow<List<UserInfoElement>?> = MutableStateFlow(emptyList())
    override val repliedElement: StateFlow<TimelineElementHolderViewModel?> = MutableStateFlow(null)
    override val trustState: StateFlow<TrustState?> = MutableStateFlow(null)

    override fun replace() {}

    override fun endReplace() {}

    override fun redact() {}

    override fun acceptRedactionWarning() {}

    override fun cancelRedactionWarning() {}

    override fun reply() {}

    override fun endReply() {}

    override fun report() {}

    override fun addReaction(reaction: String) {}

    override fun removeReaction(reaction: String) {}

    override fun openTimelineElementMetadata() {}

    override fun openSenderProfile() {}

    override fun jumpTo() {}
}
