package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util

import de.connect2x.trixnity.core.model.events.m.StickerEventContent
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.FileBasedInfoWithThumbnail
import de.connect2x.trixnity.core.model.events.m.room.ImagePackEventContent
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.FileBased
import de.connect2x.trixnity.core.model.events.m.room.ThumbnailInfo

/**
 * The media to show a thumbnail for, with an optional thumbnail that was sent with it. Sizes are `null` if unknown.
 *
 * Encrypted media uses `file` and `thumbnail_file`, unencrypted media `url` and `thumbnail_url`.
 *
 * @see <a href="https://spec.matrix.org/v1.19/client-server-api/#sending-encrypted-attachments">Sending encrypted
 *   attachments</a>
 */
sealed interface ThumbnailSource {
    data class Encrypted(val thumbnail: File?, val original: File) : ThumbnailSource {
        data class File(val file: EncryptedFile, val size: Long?)
    }

    data class Unencrypted(val thumbnail: File?, val original: File) : ThumbnailSource {
        data class File(val url: String, val size: Long?)
    }
}

// TODO(fhilgers): Evaluate moving the distinction between encrypted and unencrypted media into trixnity.
// Its event model currently allows combinations of media and thumbnail that the spec does not allow.

/**
 * Encrypted media only uses an encrypted thumbnail, unencrypted media only an unencrypted one.
 *
 * @see <a href="https://spec.matrix.org/v1.19/client-server-api/#mimage">m.image</a>
 */
internal fun thumbnailSource(content: FileBased.Image): ThumbnailSource? {
    return thumbnailSource(content.file, content.url, content.info)
}

/**
 * Encrypted media only uses an encrypted thumbnail, unencrypted media only an unencrypted one.
 *
 * @see <a href="https://spec.matrix.org/v1.19/client-server-api/#mvideo">m.video</a>
 */
internal fun thumbnailSource(content: FileBased.Video): ThumbnailSource? {
    return thumbnailSource(content.file, content.url, content.info)
}

/**
 * Stickers are always unencrypted, so only an unencrypted thumbnail is used.
 *
 * @see <a href="https://spec.matrix.org/v1.19/client-server-api/#msticker">m.sticker</a>
 */
internal fun thumbnailSource(content: StickerEventContent): ThumbnailSource {
    val info = content.info
    return unencrypted(content.url, info.size, info.thumbnailUrl, info.thumbnailInfo)
}

/**
 * Images of image packs are always unencrypted, so only an unencrypted thumbnail is used.
 *
 * @see <a href="https://github.com/matrix-org/matrix-spec-proposals/pull/2545">MSC2545: Image Packs</a>
 */
internal fun thumbnailSource(image: ImagePackEventContent.ImagePackImage): ThumbnailSource {
    val info = image.info
    return unencrypted(image.url, info?.size, info?.thumbnailUrl, info?.thumbnailInfo)
}

/**
 * Inline images are always unencrypted and have neither a thumbnail nor a size.
 *
 * @see <a href="https://spec.matrix.org/v1.19/client-server-api/#mroommessage-msgtypes">m.room.message msgtypes</a>
 */
internal fun inlineImageThumbnailSource(uri: String): ThumbnailSource {
    return ThumbnailSource.Unencrypted(thumbnail = null, original = ThumbnailSource.Unencrypted.File(uri, size = null))
}

private fun thumbnailSource(file: EncryptedFile?, url: String?, info: FileBasedInfoWithThumbnail?): ThumbnailSource? {
    if (file != null) return encrypted(file, info?.size, info?.thumbnailFile, info?.thumbnailInfo)
    if (url != null) return unencrypted(url, info?.size, info?.thumbnailUrl, info?.thumbnailInfo)
    return null
}

private fun encrypted(
    file: EncryptedFile,
    size: Long?,
    thumbnailFile: EncryptedFile?,
    thumbnailInfo: ThumbnailInfo?,
): ThumbnailSource {
    val thumbnail = thumbnailFile?.let { ThumbnailSource.Encrypted.File(it, thumbnailInfo?.size) }
    return ThumbnailSource.Encrypted(thumbnail, ThumbnailSource.Encrypted.File(file, size))
}

private fun unencrypted(
    url: String,
    size: Long?,
    thumbnailUrl: String?,
    thumbnailInfo: ThumbnailInfo?,
): ThumbnailSource {
    val thumbnail = thumbnailUrl?.let { ThumbnailSource.Unencrypted.File(it, thumbnailInfo?.size) }
    return ThumbnailSource.Unencrypted(thumbnail, ThumbnailSource.Unencrypted.File(url, size))
}
