package de.connect2x.trixnity.messenger.internal.logic

import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.internal.navigation.RouteNavigation
import de.connect2x.trixnity.messenger.internal.routes.AccountSetupRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal interface AccountSetupFinishedLogic {
    fun accountSetupFinished(): Flow<Map<UserId, AccountSetupState>>

    enum class AccountSetupState {
        NOT_STARTED,
        RUNNING,
        FINISHED,
    }
}

internal fun AccountSetupFinishedLogic(
    matrixMessengerSettingsHolder: MatrixMessengerSettingsHolder,
    routeNavigation: RouteNavigation,
): AccountSetupFinishedLogic {
    return AccountSetupFinishedLogicImpl(
        matrixMessengerSettingsHolder = matrixMessengerSettingsHolder,
        routeNavigation = routeNavigation,
    )
}

private class AccountSetupFinishedLogicImpl(
    private val matrixMessengerSettingsHolder: MatrixMessengerSettingsHolder,
    private val routeNavigation: RouteNavigation,
) : AccountSetupFinishedLogic {

    override fun accountSetupFinished(): Flow<Map<UserId, AccountSetupFinishedLogic.AccountSetupState>> {
        return accountSetupFinished(matrixMessengerSettingsHolder, routeNavigation)
    }
}

private fun accountSetupFinished(
    matrixMessengerSettingsHolder: MatrixMessengerSettingsHolder,
    routeNavigation: RouteNavigation,
): Flow<Map<UserId, AccountSetupFinishedLogic.AccountSetupState>> {
    val runningSetups =
        routeNavigation.routes.map { it.filterIsInstance<AccountSetupRoute>().map { it.userId }.toSet() }
    return combine(matrixMessengerSettingsHolder, runningSetups) { settings, runningSetups ->
        settings.base.accounts.mapValues { (user, accountSettings) ->
            when {
                runningSetups.contains(user) -> AccountSetupFinishedLogic.AccountSetupState.RUNNING
                accountSettings.base.accountSetupFinished -> AccountSetupFinishedLogic.AccountSetupState.FINISHED
                else -> AccountSetupFinishedLogic.AccountSetupState.NOT_STARTED
            }
        }
    }
}
