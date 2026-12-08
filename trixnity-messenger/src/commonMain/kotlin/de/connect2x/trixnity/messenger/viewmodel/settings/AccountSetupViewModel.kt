package de.connect2x.trixnity.messenger.viewmodel.settings

import de.connect2x.trixnity.client.verification.VerificationService
import de.connect2x.trixnity.clientserverapi.model.user.displayName
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.internal.logic.MatrixClientSelfVerificationMethodsLogic
import de.connect2x.trixnity.messenger.util.BackHandler
import de.connect2x.trixnity.messenger.viewmodel.MatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.ViewModelContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted.Companion.Eagerly
import kotlinx.coroutines.flow.SharingStarted.Companion.WhileSubscribed
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.component.get

interface AccountSetupViewModelFactory {
    fun create(
        viewModelContext: MatrixClientViewModelContext,
        onWizardClose: (userId: UserId) -> Unit,
        onStartVerification: (UserId, Boolean) -> Unit,
        onStartAccountSetup: (userId: UserId) -> Unit,
        onStartBootstrap: (userId: UserId) -> Unit,
    ): AccountSetupViewModel {
        return AccountSetupViewModelImpl(
            viewModelContext,
            onWizardClose,
            onStartVerification,
            onStartAccountSetup,
            onStartBootstrap,
        )
    }

    companion object : AccountSetupViewModelFactory
}

interface AccountSetupViewModel {
    fun startAccountSetup()

    fun closeAccountSetup()

    /** Start verifying the account, either via bootstrap or a self verification depending on the cross signing state */
    fun startVerification()

    fun changeVerificationCompleteStatus(newVerificationCompleteStatus: Boolean)

    /**
     * Marks whether the current verification was completed/skipped or cancelled. A value of null means, that no
     * verification is in process
     */
    val completedVerification: MutableStateFlow<Boolean?>
    val userId: UserId
    val displayName: StateFlow<String?>
    val appearanceSettingsViewModel: AppearanceSettingsViewModel
    val privacySettingsViewModel: PrivacySettingsSingleAccountViewModel
    val notificationSettingsViewModel: NotificationSettingsSingleAccountViewModel
    val initialSettingsSetupViewModel: InitialSettingsSetupViewModel
    val setupBackHandler: BackHandler
}

class AccountSetupViewModelImpl(
    private val viewModelContext: MatrixClientViewModelContext,
    private val onWizardClose: (UserId) -> Unit,
    private val onStartVerification: (UserId, Boolean) -> Unit,
    private val onStartAccountSetup: (userId: UserId) -> Unit,
    private val onStartBootstrap: (userId: UserId) -> Unit,
) : ViewModelContext by viewModelContext, AccountSetupViewModel {
    override val userId = viewModelContext.userId
    override val displayName: StateFlow<String?> =
        viewModelContext.matrixClient.profile
            .map { it?.displayName ?: userId.localpart }
            .stateIn(viewModelContext.coroutineScope, WhileSubscribed(), null)
    override val appearanceSettingsViewModel: AppearanceSettingsViewModel by lazy {
        get<AppearanceSettingsViewModelFactory>().create(viewModelContext) {}
    }

    override val completedVerification: MutableStateFlow<Boolean?> = MutableStateFlow(null)

    override val privacySettingsViewModel by lazy {
        get<PrivacySettingsSingleAccountViewModelFactory>().create(viewModelContext) {}
    }
    override val notificationSettingsViewModel by lazy {
        get<NotificationSettingsSingleAccountViewModelFactory>().create(viewModelContext)
    }
    override val initialSettingsSetupViewModel by lazy {
        get<InitialSettingsSetupViewModelFactory>().create(viewModelContext, notificationSettingsViewModel)
    }

    private val crossSigningStatus =
        get<MatrixClientSelfVerificationMethodsLogic>()
            .selfVerificationMethods()
            .map { it[userId] }
            .stateIn(coroutineScope, Eagerly, null)

    private val verificationInProgress = MutableStateFlow(false)

    override fun startVerification() {
        coroutineScope.launch {
            val knownCrossSigningStatus =
                crossSigningStatus.filterNotNull().first {
                    it !is VerificationService.SelfVerificationMethods.PreconditionsNotMet
                }
            val noVerificationInProgressOrDone = !verificationInProgress.value && completedVerification.value == null
            if (noVerificationInProgressOrDone) {
                when (knownCrossSigningStatus) {
                    is VerificationService.SelfVerificationMethods.NoCrossSigningEnabled -> {
                        log.debug { "account $userId doesn't have cross signing enabled, starting bootstrap" }
                        onStartBootstrap(userId)
                        setVerificationInProgress()
                    }
                    is VerificationService.SelfVerificationMethods.CrossSigningEnabled -> {
                        log.debug { "starting self verification for account $userId" }
                        onStartVerification(userId, true)
                        setVerificationInProgress()
                    }
                    is VerificationService.SelfVerificationMethods.AlreadyCrossSigned -> {
                        closeAccountSetup()
                    }
                    is VerificationService.SelfVerificationMethods.PreconditionsNotMet -> {
                        log.warn { "impossible state: verification is waiting for additional information" }
                    }
                }
            } else
                log.debug {
                    "Can't start verification (verification in progress: ${verificationInProgress.value}, completed: ${completedVerification.value}, cross signing status: $knownCrossSigningStatus)"
                }
        }
    }

    private fun setVerificationInProgress() {
        verificationInProgress.value = true
        completedVerification.value = null
    }

    override fun startAccountSetup() {
        onStartAccountSetup(userId)
    }

    override fun closeAccountSetup() {
        log.debug { "Closing account setup for account $userId" }
        onWizardClose(userId)
    }

    override fun changeVerificationCompleteStatus(newVerificationCompleteStatus: Boolean) {
        if (verificationInProgress.value) {
            completedVerification.value = newVerificationCompleteStatus
            verificationInProgress.value = false
            closeAccountSetup() // Verification is the last part of the setup, so we can close the setup once it's done
        }
    }

    override val setupBackHandler = trixnityMessengerBackHandler
}
