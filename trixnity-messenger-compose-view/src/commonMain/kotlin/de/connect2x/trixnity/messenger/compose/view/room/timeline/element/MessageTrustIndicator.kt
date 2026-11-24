package de.connect2x.trixnity.messenger.compose.view.room.timeline.element

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.Tooltip
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.room.timeline.element.util.asTimelineElementHolder
import de.connect2x.trixnity.messenger.compose.view.theme.messengerColors
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.BaseTimelineElementHolderViewModel
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.TimelineElementHolderViewModel.TrustState

interface MessageTrustIndicatorView {
    @Composable fun create(timelineElementHolderViewModel: BaseTimelineElementHolderViewModel)
}

@Composable
fun MessageTrustIndicator(timelineElementHolderViewModel: BaseTimelineElementHolderViewModel) {
    DI.get<MessageTrustIndicatorView>().create(timelineElementHolderViewModel)
}

class MessageTrustIndicatorViewImpl : MessageTrustIndicatorView {
    @Composable
    override fun create(timelineElementHolderViewModel: BaseTimelineElementHolderViewModel) {
        val holder = timelineElementHolderViewModel.asTimelineElementHolder() ?: return
        val trustState by holder.trustState.collectAsState()
        val state = trustState ?: return

        val i18n = DI.get<I18nView>()
        val tooltip =
            when (state) {
                is TrustState.Warning -> i18n.messageTrustWarningTooltip()
                is TrustState.Shared -> i18n.messageTrustSharedTooltip()
                TrustState.Backup -> i18n.messageTrustBackupTooltip()
                TrustState.Neutral -> return
            }

        val iconSize =
            with(LocalDensity.current) { MaterialTheme.typography.labelSmall.fontSize.takeOrElse { 11.sp }.toDp() }

        Box(Modifier.padding(end = 4.dp)) {
            Tooltip({ Text(tooltip) }) {
                MessageTrustIcon(state = state, size = iconSize, contentDescription = tooltip)
            }
        }
    }
}

@Composable
private fun MessageTrustIcon(state: TrustState, size: Dp, contentDescription: String?) {
    when (state) {
        TrustState.Neutral -> Unit

        TrustState.Backup ->
            Icon(
                imageVector = Icons.Outlined.CloudDownload,
                contentDescription = contentDescription,
                modifier = Modifier.size(size),
                tint = LocalContentColor.current.copy(alpha = 0.5f),
            )

        is TrustState.Shared ->
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = contentDescription,
                modifier = Modifier.size(size),
                tint = LocalContentColor.current.copy(alpha = 0.5f),
            )

        is TrustState.Warning ->
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(size))
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = contentDescription,
                    modifier = Modifier.size((size - 2.dp).coerceAtLeast(0.dp)),
                    tint = MaterialTheme.messengerColors.verificationUntrusted,
                )
            }
    }
}
