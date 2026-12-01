package de.connect2x.trixnity.messenger.compose.view.settings

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.VerticalScrollbar
import de.connect2x.trixnity.messenger.compose.view.common.Header
import de.connect2x.trixnity.messenger.compose.view.common.modifier.focusHighlighting
import de.connect2x.trixnity.messenger.compose.view.common.modifier.safeDrawingBottomPadding
import de.connect2x.trixnity.messenger.compose.view.common.modifier.safeDrawingHorizontalPadding
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.theme.components
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedListItemButton
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedListItemSwitch
import de.connect2x.trixnity.messenger.viewmodel.settings.PrivacySettingsAllAccountsViewModel
import de.connect2x.trixnity.messenger.viewmodel.settings.PrivacySettingsSingleAccountViewModel

interface PrivacySettingsView {
    @Composable fun create(privacySettingsViewModel: PrivacySettingsAllAccountsViewModel)
}

@Composable
fun PrivacySettings(privacySettingsViewModel: PrivacySettingsAllAccountsViewModel) {
    DI.get<PrivacySettingsView>().create(privacySettingsViewModel)
}

class PrivacySettingsViewImpl : PrivacySettingsView {
    @Composable
    override fun create(privacySettingsViewModel: PrivacySettingsAllAccountsViewModel) {
        val privacySettings = privacySettingsViewModel.privacySettings
        val i18n = DI.get<I18nView>()
        val scroll = rememberScrollState()
        Box(Modifier.fillMaxSize()) {
            Column {
                Header(privacySettingsViewModel::back, i18n.privacyTitle())
                Box(Modifier.safeDrawingHorizontalPadding()) {
                    Column(Modifier.imePadding().verticalScroll(scroll).safeDrawingBottomPadding().padding(10.dp)) {
                        privacySettings.forEach { privacySetting -> PrivacySettingsSingleAccount(privacySetting) }
                    }
                    VerticalScrollbar(Modifier.align(Alignment.CenterEnd).fillMaxHeight(), scroll)
                }
            }
        }
    }
}

@Composable
fun PrivacySettingsSingleAccount(privacySettingViewModel: PrivacySettingsSingleAccountViewModel) {
    SettingsAccountCard(privacySettingViewModel.account) {
        PrivacySettingsTogglePresence(privacySettingViewModel)
        PrivacySettingsToggleReadMarker(privacySettingViewModel)
        PrivacySettingsToggleTyping(privacySettingViewModel)
        PrivacySettingsToggleRedactionWarning(privacySettingViewModel)
        PrivacySettingsToggleBlockInvite(privacySettingViewModel)

        PrivacySettingsBlockedAccounts(privacySettingViewModel)
    }
}

@Composable
fun PrivacySettingsTogglePresence(privacySettingViewModel: PrivacySettingsSingleAccountViewModel) {
    val i18n = DI.get<I18nView>()
    val presenceIsPublic = privacySettingViewModel.presenceIsPublic.collectAsState().value
    ThemedListItemSwitch(
        style = MaterialTheme.components.settingsItem,
        headlineContent = { Text(i18n.privacyPresenceIsPublic()) },
        supportingContent = {
            Text(i18n.privacyPresenceIsPublicExplanation(DI.get<MatrixMessengerConfiguration>().appName))
        },
        selected = presenceIsPublic,
        onChange = { privacySettingViewModel.togglePresenceIsPublic() },
    )
}

@Composable
fun PrivacySettingsToggleReadMarker(privacySettingViewModel: PrivacySettingsSingleAccountViewModel) {
    val i18n = DI.get<I18nView>()
    val readMarkerIsPublic = privacySettingViewModel.readMarkerIsPublic.collectAsState().value
    ThemedListItemSwitch(
        style = MaterialTheme.components.settingsItem,
        headlineContent = { Text(i18n.privacyReadMarkerIsPublic()) },
        supportingContent = { Text(i18n.privacyReadMarkerIsPublicExplanation()) },
        selected = readMarkerIsPublic,
        onChange = { privacySettingViewModel.toggleReadMarkerIsPublic() },
    )
}

@Composable
fun PrivacySettingsToggleTyping(privacySettingViewModel: PrivacySettingsSingleAccountViewModel) {
    val i18n = DI.get<I18nView>()
    val typingIsPublic = privacySettingViewModel.typingIsPublic.collectAsState().value
    ThemedListItemSwitch(
        style = MaterialTheme.components.settingsItem,
        headlineContent = { Text(i18n.privacyTypingIsPublic()) },
        supportingContent = { Text(i18n.privacyTypingIsPublicExplanation()) },
        selected = typingIsPublic,
        onChange = { privacySettingViewModel.toggleTypingIsPublic() },
    )
}

@Composable
fun PrivacySettingsToggleRedactionWarning(privacySettingViewModel: PrivacySettingsSingleAccountViewModel) {
    val i18n = DI.get<I18nView>()
    val redactionWarningEnabled = privacySettingViewModel.redactionWarningIsEnabled.collectAsState().value
    ThemedListItemSwitch(
        style = MaterialTheme.components.settingsItem,
        headlineContent = { Text(i18n.redactionWarningSettingTitle()) },
        supportingContent = { Text(i18n.redactionWarningSettingDescription()) },
        selected = redactionWarningEnabled,
        onChange = { privacySettingViewModel.toggleRedactionWarningIsEnabled() },
    )
}

@Composable
fun PrivacySettingsToggleBlockInvite(privacySettingViewModel: PrivacySettingsSingleAccountViewModel) {
    val i18n = DI.get<I18nView>()
    val canBlockInvites = privacySettingViewModel.canBlockInvites.collectAsState().value
    if (canBlockInvites) {
        val blockInvites = privacySettingViewModel.blockInvites.collectAsState().value
        ThemedListItemSwitch(
            style = MaterialTheme.components.settingsItem,
            headlineContent = { Text(i18n.blockInvitesSettingTitle()) },
            supportingContent = { Text(i18n.blockInvitesSettingDescription()) },
            selected = blockInvites,
            onChange = { privacySettingViewModel.toggleBlockInvites() },
        )
    }
}

@Composable
fun PrivacySettingsBlockedAccounts(privacySettingViewModel: PrivacySettingsSingleAccountViewModel) {
    val i18n = DI.get<I18nView>()
    val blockedCount = privacySettingViewModel.blockedContactsCount.collectAsState().value
    val interactionSource = remember { MutableInteractionSource() }
    ElevatedCard(
        modifier =
            Modifier.padding(top = 5.dp, bottom = 10.dp)
                .focusHighlighting(interactionSource, shape = CardDefaults.elevatedShape),
        interactionSource = interactionSource,
        onClick = { privacySettingViewModel.showBlockedContactsSettings() },
    ) {
        ThemedListItemButton(
            headlineContent = { Text(i18n.blockedContactsButtonCaption(blockedCount)) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null) },
            interactionSource = interactionSource,
            onClick = { privacySettingViewModel.showBlockedContactsSettings() },
        )
    }
}
