package de.connect2x.trixnity.messenger.compose.view.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.intl.Locale
import de.connect2x.trixnity.messenger.compose.view.DI
import de.connect2x.trixnity.messenger.compose.view.common.wizard.NextButton
import de.connect2x.trixnity.messenger.compose.view.common.wizard.WizardPanel
import de.connect2x.trixnity.messenger.compose.view.get
import de.connect2x.trixnity.messenger.compose.view.i18n.I18nView
import de.connect2x.trixnity.messenger.viewmodel.settings.AccountSetupViewModel

@Composable
fun AccountSetupWizardSettingsPanel(viewModel: AccountSetupViewModel) {
    val i18n = DI.get<I18nView>()
    val initialSyncFinished = viewModel.initialSyncFinished.collectAsState().value
    WizardPanel(
        title = { i18n.commonWelcome() },
        subTitle = { "${i18n.commonAccount()}: ${viewModel.initialSettingsSetupViewModel.account.full}" },
        content = { AccountSetupWizardStep(viewModel) },
        buttons = {
            NextButton {
                if (initialSyncFinished == true) {
                    viewModel.startVerification()
                } else {
                    viewModel.showStep(AccountSetupViewModel.AccountSetupStep.InitialSync)
                }
            }
        },
        wizardId = "AccountSetup",
    )
}

@Composable
fun AccountSetupWizardInitialSyncPanel(viewModel: AccountSetupViewModel) {
    val i18n = DI.get<I18nView>()
    val initialSyncFinished = viewModel.initialSyncFinished.collectAsState().value
    WizardPanel(
        title = { i18n.syncOverlayInitialSync().capitalize(Locale.current) },
        subTitle = { "${i18n.commonAccount()}: ${viewModel.initialSettingsSetupViewModel.account.full}" },
        content = { SetupInitialSyncContent(viewModel) },
        buttons = { NextButton(enabled = initialSyncFinished == true) { viewModel.startVerification() } },
        wizardId = "AccountSetup",
    )
}
