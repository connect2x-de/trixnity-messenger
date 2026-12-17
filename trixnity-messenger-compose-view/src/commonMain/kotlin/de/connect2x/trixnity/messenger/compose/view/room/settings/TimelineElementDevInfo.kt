package de.connect2x.trixnity.messenger.compose.view.room.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.VerticalScrollbar
import de.connect2x.trixnity.messenger.compose.view.common.CopyToClipboardButton
import de.connect2x.trixnity.messenger.compose.view.common.Header
import de.connect2x.trixnity.messenger.compose.view.common.SmallSpacer
import de.connect2x.trixnity.messenger.compose.view.common.modifier.safeDrawingBottomPadding
import de.connect2x.trixnity.messenger.compose.view.common.modifier.safeDrawingHorizontalPadding
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.settings.DevInfoCard
import de.connect2x.trixnity.messenger.compose.view.theme.components
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedSelectableText
import de.connect2x.trixnity.messenger.viewmodel.room.settings.TimelineElementDevInfoViewModel

interface TimelineElementDevInfoView {
    @Composable fun create(timelineElementDevInfoViewModel: TimelineElementDevInfoViewModel)
}

@Composable
fun TimelineElementDevInfo(timelineElementDevInfoViewModel: TimelineElementDevInfoViewModel) {
    DI.get<TimelineElementDevInfoView>().create(timelineElementDevInfoViewModel)
}

class TimelineElementDevInfoViewImpl : TimelineElementDevInfoView {
    @Composable
    override fun create(timelineElementDevInfoViewModel: TimelineElementDevInfoViewModel) {
        val i18n = DI.get<I18nView>()
        val scrollState = rememberScrollState()
        val decryptedEventJson = timelineElementDevInfoViewModel.decryptedEventJson.collectAsState().value
        Column(Modifier.fillMaxSize()) {
            Header(timelineElementDevInfoViewModel::back, i18n.devInfo())
            SmallSpacer()
            Box(Modifier.fillMaxSize().safeDrawingHorizontalPadding()) {
                Column(
                    Modifier.padding(start = 8.dp, end = 8.dp)
                        .imePadding()
                        .verticalScroll(scrollState)
                        .safeDrawingBottomPadding()
                ) {
                    decryptedEventJson?.let { content ->
                        DevInfoCard(
                            i18n.timelineElementMetadataEvent(),
                            Icons.Default.Code,
                            additionalButtons = { CopyToClipboardButton(content, i18n.copyToClipboardButton()) },
                        ) {
                            ThemedSelectableText(content, MaterialTheme.components.selectionOnSurface)
                        }
                        SmallSpacer()
                    }
                    timelineElementDevInfoViewModel.eventId.let { content ->
                        DevInfoCard(
                            i18n.timelineElementMetadataEventId(),
                            Icons.Default.Numbers,
                            additionalButtons = { CopyToClipboardButton(content.full, i18n.copyToClipboardButton()) },
                        ) {
                            ThemedSelectableText(content.full, MaterialTheme.components.selectionOnSurface)
                        }
                        SmallSpacer()
                    }
                }
                VerticalScrollbar(Modifier.align(Alignment.CenterEnd).fillMaxHeight(), scrollState)
            }
        }
    }
}
