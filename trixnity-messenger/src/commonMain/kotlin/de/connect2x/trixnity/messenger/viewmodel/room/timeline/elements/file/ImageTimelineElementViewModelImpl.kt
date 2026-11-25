package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.file

import de.connect2x.trixnity.client.media
import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import de.connect2x.trixnity.core.MSC2448
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.ImageInfo
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.util.FileTransferProgressElement
import de.connect2x.trixnity.messenger.viewmodel.MatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailLimits
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailLoader
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailSource
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.thumbnailFlow
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.whileSubscribedWithTimeout
import de.connect2x.trixnity.messenger.viewmodel.util.formatProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.koin.core.component.get

class ImageTimelineElementViewModelImpl(
    viewModelContext: MatrixClientViewModelContext,
    private val url: String?,
    private val encryptedFile: EncryptedFile?,
    private val info: ImageInfo?,
    private val thumbnailSource: ThumbnailSource?,
    fileName: String,
) :
    FileBasedTimelineElementViewModel.Image,
    FileBasedTimelineElementViewModelImpl(
        viewModelContext = viewModelContext,
        url = url,
        encryptedFile = encryptedFile,
        info = info,
        fileName = fileName,
    ) {
    private val thumbnailProgressFlow = MutableStateFlow<FileTransferProgress?>(null)

    override val thumbnailLoadingProgress: StateFlow<FileTransferProgressElement?> =
        thumbnailProgressFlow.map(::thumbnailProgressElement).stateIn(coroutineScope, SharingStarted.Eagerly, null)

    override val thumbnailWidth = info?.thumbnailInfo?.width
    override val thumbnailHeight = info?.thumbnailInfo?.height

    override val thumbnailAutoDownloadLimit: Long = get<MatrixMessengerConfiguration>().downloadLimits.image

    private val thumbnailLoader by lazy {
        ThumbnailLoader(
            coroutineScope = coroutineScope,
            mediaService = matrixClient.media,
            limits = ThumbnailLimits(download = thumbnailAutoDownloadLimit, memory = maxMediaSizeInMemory),
            onProgress = { thumbnailProgressFlow.value = it },
        )
    }

    override val thumbnail: StateFlow<ByteArray?> =
        thumbnailFlow(
                loadedMedia = loadMediaResultBytes,
                downloadedMedia = downloadMediaResult,
                onProgress = { thumbnailProgressFlow.value = it },
            ) {
                val source = thumbnailSource ?: return@thumbnailFlow null
                thumbnailLoader.loadThumbnailOrOriginal(source)
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    override val width: Int? = info?.width
    override val height: Int? = info?.height

    @MSC2448 override val blurhash: String? = info?.blurhash
}

private fun thumbnailProgressElement(progress: FileTransferProgress?): FileTransferProgressElement? {
    if (progress == null) return null
    val total = progress.total
    val percent = if (total != null && total > 0) (progress.transferred / total.toFloat()).coerceIn(0f, 1f) else null
    return FileTransferProgressElement(percent = percent, formattedProgress = formatProgress(progress))
}
