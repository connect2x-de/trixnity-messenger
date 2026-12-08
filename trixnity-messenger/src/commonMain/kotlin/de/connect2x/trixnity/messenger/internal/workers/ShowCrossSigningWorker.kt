package de.connect2x.trixnity.messenger.internal.workers

import de.connect2x.trixnity.client.verification.VerificationService.SelfVerificationMethods
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.MatrixMessengerSettingsHolder
import de.connect2x.trixnity.messenger.Worker
import de.connect2x.trixnity.messenger.internal.logic.MatrixClientSelfVerificationMethodsLogic
import de.connect2x.trixnity.messenger.internal.navigation.RouteNavigation
import de.connect2x.trixnity.messenger.internal.navigation.replace
import de.connect2x.trixnity.messenger.internal.routes.selfverification.CrossSigningBootstrapRoute
import de.connect2x.trixnity.messenger.internal.routes.selfverification.CrossSigningBootstrapRouteMarker
import de.connect2x.trixnity.messenger.internal.routes.selfverification.SelfVerificationRoute
import de.connect2x.trixnity.messenger.internal.routes.selfverification.SelfVerificationRouteMarker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

internal interface ShowCrossSigningWorker : Worker

internal fun ShowCrossSigningWorker(
    selfVerificationMethods: MatrixClientSelfVerificationMethodsLogic,
    routeNavigation: RouteNavigation,
    settings: MatrixMessengerSettingsHolder,
    config: MatrixMessengerConfiguration,
): ShowCrossSigningWorker {
    return ShowCrossSigningWorkerImpl(
        selfVerificationMethods = selfVerificationMethods,
        routeNavigation = routeNavigation,
        settings = settings,
        config = config,
    )
}

private class ShowCrossSigningWorkerImpl(
    private val selfVerificationMethods: MatrixClientSelfVerificationMethodsLogic,
    private val routeNavigation: RouteNavigation,
    private val settings: MatrixMessengerSettingsHolder,
    private val config: MatrixMessengerConfiguration,
) : ShowCrossSigningWorker {
    override suspend fun doWork() {
        showCrossSigningFor(
                settings = settings,
                selfVerificationMethods = selfVerificationMethods,
                config = config,
                routeNavigation = routeNavigation,
            )
            .collect(::pushCrossSigningBootstrapRoute)
    }

    private fun pushCrossSigningBootstrapRoute(crossSigningUser: Pair<UserId, CrossSigningOption>) {
        routeNavigation.updateNavigation {
            when (crossSigningUser.second) {
                CrossSigningOption.BOOTSTRAP ->
                    replace<CrossSigningBootstrapRouteMarker>(CrossSigningBootstrapRoute(crossSigningUser.first))
                CrossSigningOption.SELF_VERIFICATION ->
                    replace<SelfVerificationRouteMarker>(SelfVerificationRoute(crossSigningUser.first))
            }
        }
    }
}

private enum class CrossSigningOption {
    BOOTSTRAP,
    SELF_VERIFICATION,
}

/**
 * Show cross signing for every user who has not yet cross signed their device, unless they are in the account setup
 * process (since the setup handles cross signing by itself). The worker behaves as follows:
 * - Cross signing has not been set up for the matrix account ([SelfVerificationMethods.NoCrossSigningEnabled]) -> start
 *   the cross signing bootstrapping to generate a recovery key
 * - Cross signing has been set up for the matrix account, but the device hasn't been cross signed
 *   ([SelfVerificationMethods.CrossSigningEnabled]) (only applies when
 *   [MatrixMessengerConfiguration.Features.forceCrossSigning] is enabled, otherwise nothing happens) -> start the self
 *   verification process to cross sign the device
 * - If the device is already cross signed ([SelfVerificationMethods.AlreadyCrossSigned]) or there isn't enough
 *   information available to determine whether cross signing is needed ([SelfVerificationMethods.PreconditionsNotMet]),
 *   nothing happens
 */
@OptIn(ExperimentalCoroutinesApi::class)
private fun showCrossSigningFor(
    selfVerificationMethods: MatrixClientSelfVerificationMethodsLogic,
    settings: MatrixMessengerSettingsHolder,
    config: MatrixMessengerConfiguration,
    routeNavigation: RouteNavigation,
): Flow<Pair<UserId, CrossSigningOption>> {
    val usingDefaultSetup = config.defaultAccountSetupFinished
    val forceCrossSign = config.features.forceCrossSigning
    val userSettings =
        crossSigningNotCompleteUserIds(selfVerificationMethods, forceCrossSign).distinctUntilChanged().map { userIds ->
            userIds.map { userId ->
                settings[userId.first].mapNotNull {
                    val setupFinished = it?.base?.accountSetupFinished == true
                    val crossSigningRunning =
                        when (userId.second) {
                            CrossSigningOption.SELF_VERIFICATION ->
                                routeNavigation.routes.value.contains(SelfVerificationRoute(userId.first))
                            CrossSigningOption.BOOTSTRAP ->
                                routeNavigation.routes.value.contains(CrossSigningBootstrapRoute(userId.first))
                        }
                    if ((setupFinished || !usingDefaultSetup) && !crossSigningRunning) userId else null
                }
            }
        }
    return userSettings
        .flatMapLatest { if (it.isEmpty()) flowOf(null) else combine(it) { it.firstOrNull() } }
        .filterNotNull()
}

private fun crossSigningNotCompleteUserIds(
    selfVerificationMethods: MatrixClientSelfVerificationMethodsLogic,
    forceSelfVerificationIfNeeded: Boolean,
): Flow<Set<Pair<UserId, CrossSigningOption>>> {
    return selfVerificationMethods.selfVerificationMethods().map {
        it.mapNotNull {
                when (it.value) {
                    is SelfVerificationMethods.NoCrossSigningEnabled -> it.key to CrossSigningOption.BOOTSTRAP
                    is SelfVerificationMethods.CrossSigningEnabled if forceSelfVerificationIfNeeded ->
                        it.key to CrossSigningOption.SELF_VERIFICATION
                    else -> null
                }
            }
            .toSet()
    }
}
