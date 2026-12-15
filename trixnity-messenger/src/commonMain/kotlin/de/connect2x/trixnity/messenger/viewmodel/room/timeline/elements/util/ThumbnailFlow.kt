package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util

import de.connect2x.trixnity.client.media.PlatformMedia
import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal fun thumbnailFlow(
    loadedMedia: Flow<ByteArray?>,
    downloadedMedia: Flow<PlatformMedia?>,
    onProgress: (FileTransferProgress?) -> Unit,
    loadThumbnail: suspend () -> ByteArray?,
): Flow<ByteArray?> {
    return combine(loadedMedia, downloadedMedia) { _, _ ->
        try {
            loadThumbnail()
        } finally {
            onProgress(null)
        }
    }
}
