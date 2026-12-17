package de.connect2x.trixnity.messenger.compose.view.room.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedButton
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedSelectableText
import de.connect2x.trixnity.messenger.viewmodel.room.settings.RoomDevInfoViewModel

@Composable
fun RoomDevInfoContainer(roomDevInfoViewModel: RoomDevInfoViewModel) {
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxHeight().align(Alignment.CenterEnd)) { DevInfo(roomDevInfoViewModel) }
    }
}

interface RoomDevInfoView {
    @Composable fun create(roomDevInfoViewModel: RoomDevInfoViewModel)
}

@Composable
fun DevInfo(roomDevInfoViewModel: RoomDevInfoViewModel) {
    DI.get<RoomDevInfoView>().create(roomDevInfoViewModel)
}

class RoomDevInfoViewImpl : RoomDevInfoView {
    @Composable
    override fun create(roomDevInfoViewModel: RoomDevInfoViewModel) {
        val i18n = DI.get<I18nView>()
        val scrollState = rememberScrollState()
        Column(Modifier.fillMaxSize()) {
            Header(roomDevInfoViewModel::back, i18n.devInfo())
            SmallSpacer()
            Box(Modifier.fillMaxSize().safeDrawingHorizontalPadding()) {
                Column(
                    Modifier.padding(start = 8.dp, end = 8.dp)
                        .imePadding()
                        .verticalScroll(scrollState)
                        .safeDrawingBottomPadding()
                ) {
                    DevInfoCard(
                        i18n.roomSettingsRoomId(),
                        Icons.Default.Numbers,
                        additionalButtons = {
                            CopyToClipboardButton(roomDevInfoViewModel.roomId.full, i18n.copyToClipboardButton())
                        },
                    ) {
                        ThemedSelectableText(
                            roomDevInfoViewModel.roomId.full,
                            MaterialTheme.components.selectionOnSurface,
                        )
                    }
                    if (roomDevInfoViewModel.showResetEncryptionButton.collectAsState().value) {
                        HorizontalDivider()
                        ResetEncryptionButton(i18n.roomSettingsResetEncryption()) {
                            roomDevInfoViewModel.resetEncryption()
                        }
                    }
                }
                VerticalScrollbar(Modifier.align(Alignment.CenterEnd).fillMaxHeight(), scrollState)
            }
        }
    }
}

@Composable
fun ResetEncryptionButton(contentDescription: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ThemedButton(style = MaterialTheme.components.destructiveButton, onClick = { onClick() }) {
            Icon(
                Icons.Filled.LockReset,
                contentDescription,
                modifier = Modifier.size(MaterialTheme.components.destructiveButton.iconSize),
            )
            Spacer(Modifier.size(MaterialTheme.components.destructiveButton.iconSpacing))
            Text(text = contentDescription, style = MaterialTheme.typography.labelLarge)
        }
    }
}
