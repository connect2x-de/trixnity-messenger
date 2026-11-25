package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util

import de.connect2x.trixnity.client.media.MediaService
import de.connect2x.trixnity.client.media.PlatformMedia
import de.connect2x.trixnity.clientserverapi.client.DownloadLimitExceededException
import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import de.connect2x.trixnity.clientserverapi.model.media.ThumbnailResizingMethod
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.utils.ByteArrayFlow
import de.connect2x.trixnity.utils.toByteArrayFlow
import io.ktor.http.ContentType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope

internal sealed interface Request {
    data class EncryptedMedia(val uri: String, val maxSize: Long?, val expectedSize: Long?) : Request

    data class Media(val uri: String, val maxSize: Long?, val expectedSize: Long?) : Request

    data class Thumbnail(val uri: String, val width: Int, val height: Int, val maxSize: Long?) : Request
}

/**
 * Serves media from [cached] without limits and from [remote] like a server that enforces the download limit. Downloads
 * from [remote] only complete once [downloadGate] is completed, if it is set.
 */
internal class FakeMediaService : MediaService {
    val cached = mutableMapOf<String, ByteArray>()
    val remote = mutableMapOf<String, ByteArray>()
    val cachedThumbnails = mutableMapOf<String, ByteArray>()
    val remoteThumbnails = mutableMapOf<String, ByteArray>()
    val requests = mutableListOf<Request>()
    var downloadGate: CompletableDeferred<Unit>? = null

    override suspend fun isMediaCached(uri: String): Boolean {
        return uri in cached
    }

    override suspend fun isThumbnailCached(
        uri: String,
        width: Long,
        height: Long,
        method: ThumbnailResizingMethod,
    ): Boolean {
        return uri in cachedThumbnails
    }

    override suspend fun getEncryptedMedia(
        encryptedFile: EncryptedFile,
        maxSize: Long?,
        expectedSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> {
        requests += Request.EncryptedMedia(encryptedFile.url, maxSize, expectedSize)
        return get(cached, remote, encryptedFile.url, maxSize, onProgress)
    }

    override suspend fun getMedia(
        uri: String,
        maxSize: Long?,
        expectedSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> {
        requests += Request.Media(uri, maxSize, expectedSize)
        return get(cached, remote, uri, maxSize, onProgress)
    }

    override suspend fun getThumbnail(
        uri: String,
        width: Long,
        height: Long,
        maxSize: Long?,
        expectedSize: Long?,
        method: ThumbnailResizingMethod,
        animated: Boolean,
        onProgress: ((FileTransferProgress) -> Unit)?,
        saveToCache: Boolean,
    ): Result<PlatformMedia> {
        requests += Request.Thumbnail(uri, width.toInt(), height.toInt(), maxSize)
        return get(cachedThumbnails, remoteThumbnails, uri, maxSize, onProgress)
    }

    override suspend fun prepareUploadMedia(content: ByteArrayFlow, contentType: ContentType?): String {
        throw UnsupportedOperationException()
    }

    override suspend fun prepareUploadEncryptedMedia(content: ByteArrayFlow): EncryptedFile {
        throw UnsupportedOperationException()
    }

    override suspend fun uploadMedia(
        cacheUri: String,
        onProgress: ((FileTransferProgress) -> Unit)?,
        keepMediaInCache: Boolean,
    ): Result<String> {
        throw UnsupportedOperationException()
    }

    override suspend fun removeCachedMedia(uri: String) {
        throw UnsupportedOperationException()
    }

    private suspend fun get(
        cached: Map<String, ByteArray>,
        remote: Map<String, ByteArray>,
        uri: String,
        maxSize: Long?,
        onProgress: ((FileTransferProgress) -> Unit)?,
    ): Result<PlatformMedia> {
        val cachedMedia = cached[uri]
        if (cachedMedia != null) return Result.success(FakePlatformMedia(cachedMedia))
        val remoteMedia = remote[uri] ?: return Result.failure(IllegalStateException("$uri not found"))
        if (maxSize != null && remoteMedia.size > maxSize)
            return Result.failure(DownloadLimitExceededException(maxSize))
        onProgress?.invoke(FileTransferProgress(remoteMedia.size.toLong(), null))
        downloadGate?.await()
        return Result.success(FakePlatformMedia(remoteMedia))
    }
}

/** Like the real media, it returns `null` when the media exceeds the memory limit. */
internal class FakePlatformMedia(private val bytes: ByteArray) :
    PlatformMedia, ByteArrayFlow by bytes.toByteArrayFlow() {
    override fun transformByteArrayFlow(transformer: (ByteArrayFlow) -> ByteArrayFlow): PlatformMedia {
        return this
    }

    override suspend fun toByteArray(coroutineScope: CoroutineScope?, expectedSize: Long?, maxSize: Long?): ByteArray? {
        if (maxSize != null && bytes.size > maxSize) return null
        return bytes
    }

    override suspend fun getTemporaryFile(): Result<PlatformMedia.TemporaryFile> {
        return Result.failure(UnsupportedOperationException())
    }
}
