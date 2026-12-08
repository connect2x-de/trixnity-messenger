package de.connect2x.trixnity.messenger.internal.routes

import androidx.compose.runtime.Immutable
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.messenger.abi.TrixnityMessengerPrivateApi
import de.connect2x.trixnity.messenger.internal.navigation.Route

@TrixnityMessengerPrivateApi
@Immutable
interface AccountSetupRouteMarker : Route {
    val userId: UserId
}
