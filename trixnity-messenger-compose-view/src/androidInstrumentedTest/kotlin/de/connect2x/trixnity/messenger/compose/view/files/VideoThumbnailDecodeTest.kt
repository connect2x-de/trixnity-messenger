package de.connect2x.trixnity.messenger.compose.view.files

import de.connect2x.trixnity.messenger.abi.TrixnityMessengerPrivateApi
import kotlin.test.Test
import kotlin.test.assertNull

class VideoThumbnailDecodeTest {
    @OptIn(TrixnityMessengerPrivateApi::class)
    @Test
    fun unsupportedThumbnailReturnsNull() {
        assertNull("invalid image".encodeToByteArray().decodeToImageBitmapOrNull())
    }
}
