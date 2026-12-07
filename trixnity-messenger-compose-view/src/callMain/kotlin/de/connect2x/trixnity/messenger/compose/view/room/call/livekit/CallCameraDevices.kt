package de.connect2x.trixnity.messenger.compose.view.room.call.livekit

import de.connect2x.livekitnity.api.LiveKit
import de.connect2x.livekitnity.api.room.Room
import de.connect2x.livekitnity.api.room.track.LocalVideoTrack
import de.connect2x.livekitnity.api.room.track.Track
import de.connect2x.trixnity.messenger.abi.TrixnityMessengerCallApi
import de.connect2x.trixnity.messenger.call.CallCameraDevice

@TrixnityMessengerCallApi
internal suspend fun callCameraDevices(liveKit: LiveKit): List<CallCameraDevice> {
    val enumerator = liveKit.createCameraEnumerator()
    return enumerator.getDeviceIds().map { id -> CallCameraDevice(id, enumerator.getDeviceLabel(id)) }
}

internal fun cameraTrack(room: Room): LocalVideoTrack? {
    val publication =
        room.localParticipant.trackPublications.value.values.firstOrNull { it.source == Track.Source.CAMERA }
    return publication?.track?.value as? LocalVideoTrack
}
