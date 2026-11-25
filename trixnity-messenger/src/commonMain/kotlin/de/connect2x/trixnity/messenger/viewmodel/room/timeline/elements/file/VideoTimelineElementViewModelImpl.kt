package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.file

import de.connect2x.trixnity.client.media
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.VideoInfo
import de.connect2x.trixnity.messenger.MatrixMessengerConfiguration
import de.connect2x.trixnity.messenger.viewmodel.MatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailLimits
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailLoader
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailSource
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.thumbnailFlow
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.whileSubscribedWithTimeout
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.koin.core.component.get

class VideoTimelineElementViewModelImpl(
    viewModelContext: MatrixClientViewModelContext,
    private val url: String?,
    private val encryptedFile: EncryptedFile?,
    private val info: VideoInfo?,
    private val thumbnailSource: ThumbnailSource?,
    fileName: String,
) :
    FileBasedTimelineElementViewModel.Video,
    FileBasedTimelineElementViewModelImpl(
        viewModelContext = viewModelContext,
        url = url,
        encryptedFile = encryptedFile,
        info = info,
        fileName = fileName,
    ) {
    override val duration: Long? = info?.duration

    override val thumbnailAutoDownloadLimit: Long = get<MatrixMessengerConfiguration>().downloadLimits.image

    private val thumbnailLoader by lazy {
        ThumbnailLoader(
            coroutineScope = coroutineScope,
            mediaService = matrixClient.media,
            limits = ThumbnailLimits(download = thumbnailAutoDownloadLimit, memory = maxMediaSizeInMemory),
        )
    }

    override val thumbnail: StateFlow<ByteArray?> =
        thumbnailFlow(loadedMedia = loadMediaResultBytes, downloadedMedia = downloadMediaResult, onProgress = {}) {
                val source = thumbnailSource ?: return@thumbnailFlow null
                thumbnailLoader.loadThumbnailOnly(source)
            }
            .stateIn(coroutineScope, whileSubscribedWithTimeout, null)

    override val width: Int? = info?.width
    override val height: Int? = info?.height
}
