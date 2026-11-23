package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util

import de.connect2x.trixnity.client.MatrixClient
import de.connect2x.trixnity.client.media.PlatformMedia
import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.FileBasedInfo
import de.connect2x.trixnity.core.model.events.m.room.ThumbnailInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal fun thumbnailFlow(
    coroutineScope: CoroutineScope,
    matrixClient: MatrixClient,
    thumbnails: Thumbnails,
    loadedMedia: Flow<ByteArray?>,
    downloadedMedia: Flow<PlatformMedia?>,
    thumbnailFile: EncryptedFile?,
    thumbnailUrl: String?,
    thumbnailInfo: ThumbnailInfo?,
    file: EncryptedFile?,
    fileUrl: String?,
    fileInfo: FileBasedInfo?,
    onProgress: (FileTransferProgress?) -> Unit,
    maxMediaSizeInMemory: Long,
    autoDownloadLimit: Long,
): Flow<ByteArray?> {
    return combine(loadedMedia, downloadedMedia) { _, _ ->
        onProgress(FileTransferProgress(0, null))
        try {
            thumbnails.loadThumbnail(
                coroutineScope = coroutineScope,
                matrixClient = matrixClient,
                thumbnailFile = thumbnailFile,
                thumbnailUrl = thumbnailUrl,
                thumbnailInfo = thumbnailInfo,
                file = file,
                fileUrl = fileUrl,
                fileInfo = fileInfo,
                sizeInBytes = fileInfo?.size ?: Long.MAX_VALUE,
                onProgress = onProgress,
                maxMediaSizeInMemory = maxMediaSizeInMemory,
                maxDownloadSize = autoDownloadLimit,
            )
        } finally {
            onProgress(null)
        }
    }
}
