package de.connect2x.livekitnity.core.room.track

import de.connect2x.livekitnity.api.room.track.CameraPosition
import de.connect2x.livekitnity.api.room.track.WebLocalVideoTrack
import de.connect2x.livekitnity.api.room.track.WebTrack
import de.connect2x.livekitnity.core.WebCameraEnumerator
import de.connect2x.livekitnity.core.platform.Converter
import kotlin.js.toJsString
import org.w3c.dom.HTMLVideoElement
import org.w3c.dom.mediacapture.ConstrainDOMStringParameters

internal fun WebLocalVideoTrack(
    localVideoTrack: livekit.LocalVideoTrack,
    converter: Converter,
    trackName: String,
): WebLocalVideoTrack {
  return WebLocalVideoTrackImpl(
      localVideoTrack = localVideoTrack,
      converter = converter,
      trackName = trackName,
  )
}

private class WebLocalVideoTrackImpl
private constructor(
    private val localVideoTrack: livekit.LocalVideoTrack,
    private val base: WebTrack,
) : WebLocalVideoTrack, WebTrack by base {

  constructor(
      localVideoTrack: livekit.LocalVideoTrack,
      converter: Converter,
      trackName: String,
  ) : this(
      localVideoTrack = localVideoTrack,
      base =
          WebTrack(
              track = localVideoTrack,
              converter = converter,
              trackName = trackName,
          ),
  )

  override val deviceId: String?
    get() = localVideoTrack.mediaStreamTrack.getSettings().deviceId

  override val position: CameraPosition?
    get() =
        Converter.toCameraPosition(
            localVideoTrack.mediaStreamTrack.getSettings().facingMode ?: return null,
        )

  override fun attach(element: HTMLVideoElement) {
    localVideoTrack.attach(element)
  }

  override fun detach(element: HTMLVideoElement) {
    localVideoTrack.detach(element)
  }

  override suspend fun switchCamera(
      deviceId: String?,
      position: CameraPosition?,
  ) {
    var targetDeviceId = deviceId
    if (deviceId == null && position == null) {
      // select next camera
      val enumerator = WebCameraEnumerator()
      val cameras = enumerator.getDeviceIds()
      if (cameras.size < 2) return
      targetDeviceId = cameras[(cameras.indexOf(this.deviceId) + 1) % cameras.size]
    }
    if (targetDeviceId != null) {
      val constraint =
          livekit.DeviceConstraint(
              ConstrainDOMStringParameters(exact = targetDeviceId.toJsString()),
          )
      check(Converter.await(localVideoTrack.setDeviceId(constraint)).toBoolean()) {
        "The requested camera could not be selected"
      }
    } else {
      val options = livekit.VideoCaptureOptions {
        this.facingMode =
            when (position) {
              CameraPosition.FRONT -> livekit.FacingModes.User
              CameraPosition.BACK -> livekit.FacingModes.Environment
              null -> null
            }
      }
      Converter.await(localVideoTrack.restartTrack(options))
    }
  }
}
