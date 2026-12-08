package de.connect2x.trixnity.messenger.internal.worker

import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.internal.logic.AccountSetupFinishedLogic
import de.connect2x.trixnity.messenger.internal.logic.AccountSyncStatesLogic
import de.connect2x.trixnity.messenger.internal.navigation.InitialRoutes
import de.connect2x.trixnity.messenger.internal.navigation.Route
import de.connect2x.trixnity.messenger.internal.navigation.RouteNavigation
import de.connect2x.trixnity.messenger.internal.routes.AccountSetupRoute
import de.connect2x.trixnity.messenger.internal.routes.roomlist.RoomListRoute
import de.connect2x.trixnity.messenger.internal.workers.ShowAccountSetupWorker
import de.connect2x.trixnity.messenger.viewmodel.initialsync.AccountSync
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class ShowAccountSetupWorkerTest {

    private val dummyUserId1 = UserId("user1")

    @Test
    fun `ShowAccountSetupWorker should launch setup when initial sync is done and room list is open`() = runTest {
        val cut = cut()

        backgroundScope.launch { cut.showAccountSetupWorker.doWork() }
        testScheduler.runCurrent()
        assertEquals(listOf(), cut.routeNavigation.routes.value)

        cut.routeNavigation.updateNavigation { push(RoomListRoute) }
        cut.testAccountSetupFinishedLogic.put(dummyUserId1, AccountSetupFinishedLogic.AccountSetupState.NOT_STARTED)
        cut.testAccountSyncStatesLogic.put(dummyUserId1, AccountSync.DONE)

        testScheduler.runCurrent()
        assertEquals(listOf(RoomListRoute, AccountSetupRoute(dummyUserId1)), cut.routeNavigation.routes.value)
    }

    @Test
    fun `ShowAccountSetupWorker should not launch setup when it is already running`() = runTest {
        val cut = cut()

        backgroundScope.launch { cut.showAccountSetupWorker.doWork() }
        testScheduler.runCurrent()
        assertEquals(listOf(), cut.routeNavigation.routes.value)

        cut.routeNavigation.updateNavigation { push(RoomListRoute) }
        cut.testAccountSetupFinishedLogic.put(dummyUserId1, AccountSetupFinishedLogic.AccountSetupState.RUNNING)
        cut.testAccountSyncStatesLogic.put(dummyUserId1, AccountSync.DONE)

        testScheduler.runCurrent()
        assertEquals(listOf(RoomListRoute), cut.routeNavigation.routes.value)
    }

    private fun cut(initialRoutes: List<Route> = listOf()): Cut {
        val testAccountSyncStatesLogic = TestAccountSyncStatesLogic()
        val testAccountSetupFinishedLogic = TestAccountSetupFinishedLogic()
        val routeNavigation = RouteNavigation(initialRoutes = InitialRoutes(initialRoutes))

        val crossSigningBootstrapWorker =
            ShowAccountSetupWorker(
                routeNavigation = routeNavigation,
                accountSyncStatesLogic = testAccountSyncStatesLogic,
                accountSetupFinishedLogic = testAccountSetupFinishedLogic,
            )

        return Cut(
            testAccountSyncStatesLogic = testAccountSyncStatesLogic,
            testAccountSetupFinishedLogic = testAccountSetupFinishedLogic,
            routeNavigation = routeNavigation,
            showAccountSetupWorker = crossSigningBootstrapWorker,
        )
    }

    private class Cut(
        val testAccountSyncStatesLogic: TestAccountSyncStatesLogic,
        val testAccountSetupFinishedLogic: TestAccountSetupFinishedLogic,
        val routeNavigation: RouteNavigation,
        val showAccountSetupWorker: ShowAccountSetupWorker,
    )

    private class TestAccountSyncStatesLogic : AccountSyncStatesLogic {
        private val states = MutableStateFlow(mapOf<UserId, AccountSync>())

        fun put(userId: UserId, state: AccountSync) {
            states.update { it.toMutableMap().apply { this[userId] = state } }
        }

        override fun accountSyncStates(): Flow<Map<UserId, AccountSync>> {
            return states
        }
    }

    private class TestAccountSetupFinishedLogic : AccountSetupFinishedLogic {
        private val states = MutableStateFlow(mapOf<UserId, AccountSetupFinishedLogic.AccountSetupState>())

        fun put(userId: UserId, state: AccountSetupFinishedLogic.AccountSetupState) {
            states.update { it.toMutableMap().apply { this[userId] = state } }
        }

        override fun accountSetupFinished(): Flow<Map<UserId, AccountSetupFinishedLogic.AccountSetupState>> {
            return states
        }
    }
}
