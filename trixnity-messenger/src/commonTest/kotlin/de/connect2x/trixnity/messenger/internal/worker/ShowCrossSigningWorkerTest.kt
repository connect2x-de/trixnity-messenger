package de.connect2x.trixnity.messenger.internal.worker

import de.connect2x.trixnity.client.verification.VerificationService.SelfVerificationMethods
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.MatrixMessengerAccountSettingsBase
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.createTestMatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.internal.logic.MatrixClientSelfVerificationMethodsLogic
import de.connect2x.trixnity.messenger.internal.navigation.InitialRoutes
import de.connect2x.trixnity.messenger.internal.navigation.Route
import de.connect2x.trixnity.messenger.internal.navigation.RouteNavigation
import de.connect2x.trixnity.messenger.internal.routes.selfverification.CrossSigningBootstrapRoute
import de.connect2x.trixnity.messenger.internal.routes.selfverification.SelfVerificationRoute
import de.connect2x.trixnity.messenger.internal.workers.ShowCrossSigningWorker
import de.connect2x.trixnity.messenger.update
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

class ShowCrossSigningWorkerTest {

    private val dummyUserId1 = UserId("user1")
    private val dummyUserId2 = UserId("user2")

    @Test
    fun `CrossSigningBootstrapWorker should start bootstrap for the first account without cross signing as soon as possible if setup is disabled and there is one account`() =
        runTest {
            val cut = cut(useDefaultSetup = false)

            backgroundScope.launch { cut.showCrossSigningWorker.doWork() }
            testScheduler.runCurrent()
            assertEquals(listOf(), cut.routeNavigation.routes.value)

            cut.testMatrixClientSelfVerificationMethods.put(dummyUserId1, SelfVerificationMethods.NoCrossSigningEnabled)
            testScheduler.runCurrent()
            assertEquals(listOf(CrossSigningBootstrapRoute(dummyUserId1)), cut.routeNavigation.routes.value)
        }

    @Test
    fun `CrossSigningBootstrapWorker should start bootstrap for the first account without cross signing as soon as possible if setup is disabled and there is one account with and one without cross signing`() =
        runTest {
            val cut = cut(useDefaultSetup = false)

            backgroundScope.launch { cut.showCrossSigningWorker.doWork() }
            testScheduler.runCurrent()
            assertEquals(listOf(), cut.routeNavigation.routes.value)

            cut.testMatrixClientSelfVerificationMethods.put(dummyUserId1, SelfVerificationMethods.AlreadyCrossSigned)
            testScheduler.runCurrent()
            assertEquals(emptyList(), cut.routeNavigation.routes.value)

            cut.testMatrixClientSelfVerificationMethods.put(
                dummyUserId2,
                SelfVerificationMethods.CrossSigningEnabled(emptySet()),
            )
            testScheduler.runCurrent()
            assertEquals(emptyList(), cut.routeNavigation.routes.value)
        }

    @Test
    fun `CrossSigningBootstrapWorker should not start bootstrap if setup is disabled and all accounts are cross signed`() =
        runTest {
            val cut = cut(useDefaultSetup = false)

            backgroundScope.launch { cut.showCrossSigningWorker.doWork() }
            testScheduler.runCurrent()
            assertEquals(listOf(), cut.routeNavigation.routes.value)

            cut.testMatrixClientSelfVerificationMethods.put(dummyUserId1, SelfVerificationMethods.AlreadyCrossSigned)
            testScheduler.runCurrent()
            assertEquals(emptyList(), cut.routeNavigation.routes.value)

            cut.testMatrixClientSelfVerificationMethods.put(dummyUserId2, SelfVerificationMethods.AlreadyCrossSigned)
            testScheduler.runCurrent()
            assertEquals(emptyList(), cut.routeNavigation.routes.value)
        }

    @Test
    fun `CrossSigningBootstrapWorker should self verification as soon as possible if setup is disabled and cross signing is enforced and one account isn't cross signed`() =
        runTest {
            val cut = cut(useDefaultSetup = false, forceCrossSigning = true)

            backgroundScope.launch { cut.showCrossSigningWorker.doWork() }
            testScheduler.runCurrent()
            assertEquals(listOf(), cut.routeNavigation.routes.value)

            cut.testMatrixClientSelfVerificationMethods.put(
                dummyUserId1,
                SelfVerificationMethods.CrossSigningEnabled(emptySet()),
            )
            testScheduler.runCurrent()
            assertEquals(listOf(SelfVerificationRoute(dummyUserId1)), cut.routeNavigation.routes.value)
        }

    @Test
    fun `CrossSigningBootstrapWorker should not start bootstrap if setup is not finished`() = runTest {
        val cut = cut(useDefaultSetup = true)

        backgroundScope.launch { cut.showCrossSigningWorker.doWork() }
        testScheduler.runCurrent()
        assertEquals(listOf(), cut.routeNavigation.routes.value)

        cut.testMatrixClientSelfVerificationMethods.put(dummyUserId1, SelfVerificationMethods.NoCrossSigningEnabled)
        testScheduler.runCurrent()
        assertEquals(emptyList(), cut.routeNavigation.routes.value)
    }

    @Test
    fun `CrossSigningBootstrapWorker should start bootstrap if setup is finished`() = runTest {
        val cut = cut(useDefaultSetup = true)
        cut.settings.update<MatrixMessengerAccountSettingsBase>(dummyUserId1) { it.copy(accountSetupFinished = true) }

        backgroundScope.launch { cut.showCrossSigningWorker.doWork() }
        testScheduler.runCurrent()
        assertEquals(listOf(), cut.routeNavigation.routes.value)

        cut.testMatrixClientSelfVerificationMethods.put(dummyUserId1, SelfVerificationMethods.NoCrossSigningEnabled)
        testScheduler.runCurrent()
        assertEquals(listOf(CrossSigningBootstrapRoute(dummyUserId1)), cut.routeNavigation.routes.value)
    }

    private suspend fun cut(
        users: List<UserId> = listOf(dummyUserId1, dummyUserId2),
        initialRoutes: List<Route> = listOf(),
        useDefaultSetup: Boolean = true,
        forceCrossSigning: Boolean = false,
    ): Cut {
        val testMatrixClientSelfVerificationMethods = TestMatrixClientSelfVerificationMethodsLogic()
        val routeNavigation = RouteNavigation(initialRoutes = InitialRoutes(initialRoutes))
        val settings = createTestMatrixMessengerSettingsHolder()

        val config =
            MatrixMessengerConfiguration(
                defaultAccountSetupFinished = useDefaultSetup,
                features = MatrixMessengerConfiguration.Features(forceCrossSigning = forceCrossSigning),
            )
        users.forEach { user ->
            settings.create(user, MatrixMessengerAccountSettingsBase.withConfigDefaults(null, config))
        }
        val crossSigningBootstrapWorker =
            ShowCrossSigningWorker(
                selfVerificationMethods = testMatrixClientSelfVerificationMethods,
                routeNavigation = routeNavigation,
                settings = settings,
                config = config,
            )

        return Cut(
            testMatrixClientSelfVerificationMethods = testMatrixClientSelfVerificationMethods,
            routeNavigation = routeNavigation,
            showCrossSigningWorker = crossSigningBootstrapWorker,
            settings = settings,
        )
    }

    private class Cut(
        val testMatrixClientSelfVerificationMethods: TestMatrixClientSelfVerificationMethodsLogic,
        val routeNavigation: RouteNavigation,
        val showCrossSigningWorker: ShowCrossSigningWorker,
        val settings: MatrixMessengerSettingsHolder,
    )

    private class TestMatrixClientSelfVerificationMethodsLogic : MatrixClientSelfVerificationMethodsLogic {

        private val selfVerificationMethods = MutableStateFlow(emptyMap<UserId, SelfVerificationMethods>())

        override fun selfVerificationMethods(): Flow<Map<UserId, SelfVerificationMethods>> {
            return selfVerificationMethods
        }

        fun remove(userId: UserId) {
            this.selfVerificationMethods.update { it - userId }
        }

        fun put(userId: UserId, selfVerificationMethods: SelfVerificationMethods) {
            this.selfVerificationMethods.update { it + (userId to selfVerificationMethods) }
        }
    }
}
