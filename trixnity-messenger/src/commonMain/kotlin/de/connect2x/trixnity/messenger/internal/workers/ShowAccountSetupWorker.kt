package de.connect2x.trixnity.messenger.internal.workers

import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.Worker
import de.connect2x.trixnity.messenger.internal.logic.AccountSetupFinishedLogic
import de.connect2x.trixnity.messenger.internal.navigation.RouteNavigation
import de.connect2x.trixnity.messenger.internal.routes.AccountSetupRoute
import de.connect2x.trixnity.messenger.internal.routes.roomlist.RoomListRoute
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

internal interface ShowAccountSetupWorker : Worker

internal fun ShowAccountSetupWorker(
    routeNavigation: RouteNavigation,
    accountSetupFinishedLogic: AccountSetupFinishedLogic,
): ShowAccountSetupWorker {
    return ShowAccountSetupWorkerImpl(
        routeNavigation = routeNavigation,
        accountSetupFinishedLogic = accountSetupFinishedLogic,
    )
}

private class ShowAccountSetupWorkerImpl(
    private val routeNavigation: RouteNavigation,
    private val accountSetupFinishedLogic: AccountSetupFinishedLogic,
) : ShowAccountSetupWorker {
    override suspend fun doWork() {
        val isRoomListOpen = routeNavigation.routes.map { it.contains(RoomListRoute) }
        val userIdsToSetup =
            accountSetupFinishedLogic.accountSetupFinished().map { accountSetupFinished ->
                accountSetupFinished.filterValues { it == AccountSetupFinishedLogic.AccountSetupState.NOT_STARTED }.keys
            }

        combine(isRoomListOpen, userIdsToSetup, ::nextUserId)
            .distinctUntilChanged()
            .filterNotNull()
            .collect(::showAccountSetup)
    }

    private fun nextUserId(isRoomListOpen: Boolean, userIdsToSetup: Set<UserId>): UserId? {
        return if (!isRoomListOpen) null else userIdsToSetup.firstOrNull()
    }

    private fun showAccountSetup(userId: UserId) {
        routeNavigation.updateNavigation { push(AccountSetupRoute(userId)) }
    }
}
