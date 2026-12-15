package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util

import de.connect2x.lognity.api.logger.Logger
import de.connect2x.lognity.api.logger.error
import de.connect2x.trixnity.client.media.MediaService
import de.connect2x.trixnity.client.media.PlatformMedia
import de.connect2x.trixnity.clientserverapi.client.DownloadLimitExceededException
import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import de.connect2x.trixnity.clientserverapi.model.media.ThumbnailResizingMethod
import kotlinx.coroutines.CoroutineScope

private val log: Logger =
    Logger("de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailLoader")

/**
 * @param download The limit for media that is not cached yet.
 * @param memory The limit for loading media into memory. It also applies to cached media.
 */
data class ThumbnailLimits(val download: Long, val memory: Long)

/**
 * Loads thumbnails in two passes, which both try the files in the same order:
 * 1. [CachePass] only reads files that are already cached.
 * 2. [DownloadPass] only downloads files that are not cached yet and whose known size does not exceed the limits.
 */
class ThumbnailLoader(
    coroutineScope: CoroutineScope,
    mediaService: MediaService,
    limits: ThumbnailLimits,
    onProgress: (FileTransferProgress?) -> Unit = {},
) {
    private val cache: Pass = CachePass(coroutineScope, mediaService, limits.memory)
    private val download: Pass = DownloadPass(coroutineScope, mediaService, limits, onProgress)

    /** Loads a thumbnail and falls back to the original file, for media that can be shown as image itself. */
    suspend fun loadThumbnailOrOriginal(source: ThumbnailSource, width: Int = 400, height: Int = 300): ByteArray? {
        log.trace { "load thumbnail or original of ${originalUrl(source)}" }
        val thumbnail =
            thumbnailOrOriginal(cache, source, width, height) ?: thumbnailOrOriginal(download, source, width, height)
        if (thumbnail == null) log.debug { "no thumbnail or original of ${originalUrl(source)} could be loaded" }
        return thumbnail
    }

    /** Loads only the thumbnail that was sent with the media, e.g. for videos, which cannot be shown as image. */
    suspend fun loadThumbnailOnly(source: ThumbnailSource): ByteArray? {
        log.trace { "load thumbnail of ${originalUrl(source)}" }
        val thumbnail = thumbnailOnly(cache, source) ?: thumbnailOnly(download, source)
        if (thumbnail == null) log.debug { "no thumbnail of ${originalUrl(source)} could be loaded" }
        return thumbnail
    }
}

private suspend fun thumbnailOrOriginal(pass: Pass, source: ThumbnailSource, width: Int, height: Int): ByteArray? {
    return when (source) {
        is ThumbnailSource.Encrypted -> pass.encrypted(source.thumbnail) ?: pass.encrypted(source.original)
        is ThumbnailSource.Unencrypted ->
            pass.unencrypted(source.thumbnail)
                ?: pass.serverThumbnail(source.original, width, height)
                ?: pass.unencrypted(source.original)
    }
}

private suspend fun thumbnailOnly(pass: Pass, source: ThumbnailSource): ByteArray? {
    return when (source) {
        is ThumbnailSource.Encrypted -> pass.encrypted(source.thumbnail)
        is ThumbnailSource.Unencrypted -> pass.unencrypted(source.thumbnail)
    }
}

private fun originalUrl(source: ThumbnailSource): String {
    return when (source) {
        is ThumbnailSource.Encrypted -> source.original.file.url
        is ThumbnailSource.Unencrypted -> source.original.url
    }
}

private interface Pass {
    suspend fun encrypted(file: ThumbnailSource.Encrypted.File?): ByteArray?

    suspend fun unencrypted(file: ThumbnailSource.Unencrypted.File?): ByteArray?

    suspend fun serverThumbnail(file: ThumbnailSource.Unencrypted.File, width: Int, height: Int): ByteArray?
}

private class CachePass(
    private val coroutineScope: CoroutineScope,
    private val mediaService: MediaService,
    private val memoryLimit: Long,
) : Pass {
    override suspend fun encrypted(file: ThumbnailSource.Encrypted.File?): ByteArray? {
        if (file == null || !mediaService.isEncryptedMediaCached(file.file)) return null
        log.debug { "load cached ${file.file.url}" }
        val result = mediaService.getEncryptedMedia(file.file, memoryLimit, file.size, {})
        return read(coroutineScope, result, file.file.url, file.size, memoryLimit, memoryLimit)
    }

    override suspend fun unencrypted(file: ThumbnailSource.Unencrypted.File?): ByteArray? {
        if (file == null || !mediaService.isMediaCached(file.url)) return null
        log.debug { "load cached ${file.url}" }
        val result = mediaService.getMedia(file.url, memoryLimit, file.size, {})
        return read(coroutineScope, result, file.url, file.size, memoryLimit, memoryLimit)
    }

    override suspend fun serverThumbnail(file: ThumbnailSource.Unencrypted.File, width: Int, height: Int): ByteArray? {
        if (!mediaService.isScaledThumbnailCached(file.url, width, height)) return null
        log.debug { "load cached server thumbnail of ${file.url} (${width}x$height)" }
        val result = mediaService.getScaledThumbnail(file.url, width, height, memoryLimit, {})
        return read(coroutineScope, result, "${file.url} (${width}x$height)", null, memoryLimit, memoryLimit)
    }
}

private class DownloadPass(
    private val coroutineScope: CoroutineScope,
    private val mediaService: MediaService,
    private val limits: ThumbnailLimits,
    private val onProgress: (FileTransferProgress?) -> Unit,
) : Pass {
    private val maxSize = minOf(limits.download, limits.memory)

    override suspend fun encrypted(file: ThumbnailSource.Encrypted.File?): ByteArray? {
        if (file == null || mediaService.isEncryptedMediaCached(file.file) || exceedsLimit(file.file.url, file.size))
            return null
        log.debug { "download ${file.file.url}" }
        val result = mediaService.getEncryptedMedia(file.file, maxSize, file.size, startProgress(file.size))
        return read(coroutineScope, result, file.file.url, file.size, maxSize, limits.memory)
    }

    override suspend fun unencrypted(file: ThumbnailSource.Unencrypted.File?): ByteArray? {
        if (file == null || mediaService.isMediaCached(file.url) || exceedsLimit(file.url, file.size)) return null
        log.debug { "download ${file.url}" }
        val result = mediaService.getMedia(file.url, maxSize, file.size, startProgress(file.size))
        return read(coroutineScope, result, file.url, file.size, maxSize, limits.memory)
    }

    override suspend fun serverThumbnail(file: ThumbnailSource.Unencrypted.File, width: Int, height: Int): ByteArray? {
        if (mediaService.isScaledThumbnailCached(file.url, width, height)) return null
        log.debug { "download server thumbnail of ${file.url} (${width}x$height)" }
        val result = mediaService.getScaledThumbnail(file.url, width, height, maxSize, startProgress(null))
        return read(coroutineScope, result, "${file.url} (${width}x$height)", null, maxSize, limits.memory)
    }

    private fun exceedsLimit(url: String, size: Long?): Boolean {
        if (size == null || size <= maxSize) return false
        log.debug { "skip $url, because its size of $size bytes exceeds the limit of $maxSize bytes" }
        return true
    }

    private fun startProgress(size: Long?): (FileTransferProgress) -> Unit {
        onProgress(FileTransferProgress(0, size))
        return { progress -> onProgress(progress.withFallbackTotal(size)) }
    }
}

private suspend fun read(
    coroutineScope: CoroutineScope,
    result: Result<PlatformMedia>,
    name: String,
    size: Long?,
    maxSize: Long,
    memoryLimit: Long,
): ByteArray? {
    val platformMedia = result.getOrElse {
        if (it is DownloadLimitExceededException) {
            log.info { "skip $name, because it exceeds the limit of $maxSize bytes" }
        } else {
            log.error(it) { "cannot load $name" }
        }
        return null
    }
    val thumbnail =
        platformMedia.toByteArray(coroutineScope = coroutineScope, expectedSize = size, maxSize = memoryLimit)
    if (thumbnail == null) log.debug { "skip $name, because it exceeds the memory limit of $memoryLimit bytes" }
    return thumbnail
}

private fun FileTransferProgress.withFallbackTotal(expectedSize: Long?): FileTransferProgress {
    if (total != null || expectedSize == null || expectedSize <= 0) return this
    return copy(total = expectedSize)
}

private suspend fun MediaService.isScaledThumbnailCached(uri: String, width: Int, height: Int): Boolean {
    return isThumbnailCached(
        uri = uri,
        width = width.toLong(),
        height = height.toLong(),
        method = ThumbnailResizingMethod.SCALE,
    )
}

private suspend fun MediaService.getScaledThumbnail(
    uri: String,
    width: Int,
    height: Int,
    maxSize: Long,
    onProgress: (FileTransferProgress) -> Unit,
): Result<PlatformMedia> {
    return getThumbnail(
        uri = uri,
        width = width.toLong(),
        height = height.toLong(),
        maxSize = maxSize,
        method = ThumbnailResizingMethod.SCALE,
        onProgress = onProgress,
    )
}
