package de.connect2x.livekitnity.core

import de.connect2x.livekitnity.api.CameraEnumerator
import de.connect2x.livekitnity.core.platform.Converter
import kotlinx.browser.window
import kotlinx.coroutines.CancellationException
import org.w3c.dom.mediacapture.MediaDeviceInfo
import org.w3c.dom.mediacapture.MediaDeviceKind
import org.w3c.dom.mediacapture.VIDEOINPUT

internal class WebCameraEnumerator : CameraEnumerator {
  private var devices: Map<String, MediaDeviceInfo> = emptyMap()

  override suspend fun getDeviceIds(): List<String> {
    val available =
        try {
          Converter.await(window.navigator.mediaDevices.enumerateDevices())
        } catch (cancelled: CancellationException) {
          throw cancelled
        } catch (failure: Throwable) {
          println("Camera enumeration failed: ${failure.message}")
          devices = emptyMap()
          return emptyList()
        }
    devices =
        (0 until available.length)
            .mapNotNull { index ->
              val device = available[index] ?: return@mapNotNull null
              // Enumeration also includes audio devices. Before permission, a camera may have no
              // exposed ID. It cannot be selected with an exact device constraint yet.
              device.takeIf { it.kind == MediaDeviceKind.VIDEOINPUT && it.deviceId.isNotEmpty() }
            }
            .associateBy { it.deviceId }
    return devices.keys.toList()
  }

  override fun getDeviceLabel(deviceId: String): String {
    return devices[deviceId]?.label.orEmpty()
  }
}
