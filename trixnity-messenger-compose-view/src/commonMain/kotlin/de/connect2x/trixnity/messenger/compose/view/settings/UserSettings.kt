package de.connect2x.trixnity.messenger.compose.view.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.Header
import de.connect2x.trixnity.messenger.compose.view.common.modifier.safeDrawingBottomPadding
import de.connect2x.trixnity.messenger.compose.view.common.modifier.safeDrawingHorizontalPadding
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.compose.view.theme.components.ThemedListItemButton
import de.connect2x.trixnity.messenger.viewmodel.MainViewModel
import de.connect2x.trixnity.messenger.viewmodel.settings.UserSettingsViewModel

interface UserSettingsView {
    @Composable fun create(userSettingsViewModel: UserSettingsViewModel, mainViewModel: MainViewModel)
}

@Composable
fun UserSettings(userSettingsViewModel: UserSettingsViewModel, mainViewModel: MainViewModel) {
    DI.get<UserSettingsView>().create(userSettingsViewModel, mainViewModel)
}

class UserSettingsViewImpl : UserSettingsView {
    @Composable
    override fun create(userSettingsViewModel: UserSettingsViewModel, mainViewModel: MainViewModel) {
        val i18n = DI.get<I18nView>()
        Box(Modifier.fillMaxSize()) {
            Column {
                Header(userSettingsViewModel::closeUserSettings, i18n.commonSettings().capitalize(Locale.current))
                Column(
                    Modifier.safeDrawingHorizontalPadding()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .safeDrawingBottomPadding()
                ) {
                    AccountsInfoButton(userSettingsViewModel)
                    NotificationsSettingsButton(userSettingsViewModel)
                    AppearanceSettingsButton(userSettingsViewModel)
                    PrivacySettingsButton(userSettingsViewModel)
                    DeviceSettingsButton(userSettingsViewModel)
                    if (userSettingsViewModel.canShowProfilesSettings) {
                        ProfilesSettingsButton(userSettingsViewModel)
                    }
                    ExperimentalSettingsButton(userSettingsViewModel)
                }
            }
        }
    }
}

@Composable
fun AccountsInfoButton(userSettingsViewModel: UserSettingsViewModel) {
    val i18n = DI.get<I18nView>()
    ThemedListItemButton(
        leadingContent = { Icon(Icons.Default.SwitchAccount, null) },
        headlineContent = { Text(i18n.accountYourAccounts()) },
        onClick = { userSettingsViewModel.showAccounts() },
        modifier = Modifier.heightIn(min = 72.dp),
    )
}

@Composable
fun ProfilesSettingsButton(userSettingsViewModel: UserSettingsViewModel) {
    val i18n = DI.get<I18nView>()
    ThemedListItemButton(
        leadingContent = { Icon(Icons.Default.Group, null) },
        headlineContent = { Text(i18n.profilesSettings()) },
        onClick = { userSettingsViewModel.showProfilesSettings() },
        modifier = Modifier.heightIn(min = 72.dp),
    )
}

@Composable
fun AppearanceSettingsButton(userSettingsViewModel: UserSettingsViewModel) {
    val i18n = DI.get<I18nView>()
    ThemedListItemButton(
        leadingContent = { Icon(Icons.Default.Palette, null) },
        headlineContent = { Text(i18n.appearanceTitle()) },
        onClick = { userSettingsViewModel.showAppearanceSettings() },
        modifier = Modifier.heightIn(min = 72.dp),
    )
}

@Composable
fun PrivacySettingsButton(userSettingsViewModel: UserSettingsViewModel) {
    val i18n = DI.get<I18nView>()
    ThemedListItemButton(
        leadingContent = { Icon(Icons.Default.PrivacyTip, null) },
        headlineContent = { Text(i18n.privacyTitle()) },
        onClick = { userSettingsViewModel.showPrivacySettings() },
        modifier = Modifier.heightIn(min = 72.dp),
    )
}

@Composable
fun DeviceSettingsButton(userSettingsViewModel: UserSettingsViewModel) {
    val i18n = DI.get<I18nView>()
    ThemedListItemButton(
        leadingContent = { Icon(Icons.Default.Devices, null) },
        headlineContent = { Text(i18n.devicesTitle()) },
        onClick = { userSettingsViewModel.showDeviceSettings() },
        modifier = Modifier.heightIn(min = 72.dp),
    )
}

@Composable
fun NotificationsSettingsButton(userSettingsViewModel: UserSettingsViewModel) {
    val i18n = DI.get<I18nView>()
    ThemedListItemButton(
        leadingContent = { Icon(Icons.Default.Notifications, null) },
        headlineContent = { Text(i18n.commonNotifications().capitalize(Locale.current)) },
        onClick = { userSettingsViewModel.showNotificationsSettings() },
        modifier = Modifier.heightIn(min = 72.dp),
    )
}

@Composable
fun ExperimentalSettingsButton(userSettingsViewModel: UserSettingsViewModel) {
    val configuration = DI.get<MatrixMessengerConfiguration>()
    val i18n = DI.get<I18nView>()
    if (!configuration.features.enableVideoCalls) return

    ThemedListItemButton(
        leadingContent = { Icon(Icons.Default.SettingsSuggest, null) },
        headlineContent = { Text(i18n.experimentalSettingsTitle()) },
        onClick = { userSettingsViewModel.showExperimentalSettings() },
        modifier = Modifier.heightIn(min = 72.dp),
    )
}
