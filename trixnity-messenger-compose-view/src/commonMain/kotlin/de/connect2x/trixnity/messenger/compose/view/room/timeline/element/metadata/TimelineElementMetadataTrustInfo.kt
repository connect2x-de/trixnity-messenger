package de.connect2x.trixnity.messenger.compose.view.room.timeline.element.metadata

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.Tooltip
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.richtext.MentionChip
import de.connect2x.trixnity.messenger.viewmodel.UserInfoElement
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementMention

@Composable
internal fun MessageTrustInfo(trustState: TrustState, modifier: Modifier = Modifier) {
    if (trustState is TrustState.Neutral) return

    val i18n = DI.get<I18nView>()
    val textColor =
        when (trustState) {
            is TrustState.Warning -> MaterialTheme.colorScheme.error
            is TrustState.Shared,
            TrustState.Backup -> LocalContentColor.current

            TrustState.Neutral -> return
        }
    val message =
        when (trustState) {
            is TrustState.Warning -> trustState.message
            is TrustState.Shared -> i18n.timelineElementMetadataTrustShared()
            TrustState.Backup -> i18n.timelineElementMetadataTrustBackup()
            TrustState.Neutral -> return
        }
    val senders =
        when (trustState) {
            is TrustState.Warning -> trustState.senders
            is TrustState.Shared -> trustState.senders
            TrustState.Backup,
            TrustState.Neutral -> null
        }

    Column(modifier = modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = message, style = MaterialTheme.typography.bodySmall, color = textColor)
        if (!senders.isNullOrEmpty()) {
            TrustSendersList(senders = senders, textColor = textColor)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrustSendersList(senders: List<UserInfoElement>, textColor: Color) {
    val i18n = DI.get<I18nView>()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = i18n.timelineElementMetadataTrustSharedBy(),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            senders.forEach { sender ->
                Tooltip({ Text("${sender.name}: ${sender.userId.full}") }) {
                    MentionChip(
                        mention = TimelineElementMention.User(sender),
                        i18n = i18n,
                        // TODO move openMention(mention: TimelineElementMention) up to TimelineElementHolderViewModel
                        onMentionClick = null,
                    )
                }
            }
        }
    }
}
