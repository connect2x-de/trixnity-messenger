package de.connect2x.livekitnity.api

public interface CameraEnumerator {
  public suspend fun getDeviceIds(): List<String>

  public fun getDeviceLabel(deviceId: String): String
}
