package de.connect2x.trixnity.messenger.compose.view.files

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.unit.IntSize
import de.connect2x.lognity.api.logger.Logger
import de.connect2x.trixnity.messenger.abi.TrixnityMessengerPrivateApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val log = Logger("de.connect2x.trixnity.messenger.compose.view.files.decodeToImageBitmapOrNull")

/**
 * Decodes an encoded image, such as PNG or JPEG.
 *
 * Returns null for empty, unsupported, or malformed data.
 */
@TrixnityMessengerPrivateApi
fun ByteArray.decodeToImageBitmapOrNull(maxSize: IntSize? = null): ImageBitmap? {
    if (isEmpty()) {
        log.warn { "Unable to decode image: ByteArray is empty" }
        return null
    }

    return try {
        if (maxSize == null) {
            val bitmap = decodeToImageBitmap()
            validateActualImageSize(bitmap.width, bitmap.height)
            bitmap
        } else {
            decodeToImageBitmapWithSize(maxSize)
        }
    } catch (e: Exception) {
        log.warn { "Unable to decode image: ${e.message}" }
        null
    }
}

@TrixnityMessengerPrivateApi
@Composable
fun rememberImageBitmapOrNull(bytes: ByteArray?, maxSize: IntSize? = null): ImageBitmap? {
    if (bytes == null) return null

    val bitmap by
        produceState<ImageBitmap?>(initialValue = null, key1 = bytes, key2 = maxSize) {
            value = withContext(Dispatchers.Default) { bytes.decodeToImageBitmapOrNull(maxSize) }
        }

    return bitmap
}
