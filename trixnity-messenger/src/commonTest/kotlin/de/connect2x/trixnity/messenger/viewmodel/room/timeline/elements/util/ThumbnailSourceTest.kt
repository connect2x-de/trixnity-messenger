package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util

import de.connect2x.trixnity.core.model.events.m.StickerEventContent
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.ImageInfo
import de.connect2x.trixnity.core.model.events.m.room.ImagePackEventContent
import de.connect2x.trixnity.core.model.events.m.room.RoomMessageEventContent.FileBased
import de.connect2x.trixnity.core.model.events.m.room.ThumbnailInfo
import de.connect2x.trixnity.core.model.events.m.room.VideoInfo
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailSource.Encrypted
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailSource.Unencrypted
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ThumbnailSourceTest {
    private val thumbnailFile = encryptedFile("mxc://server/encrypted-thumbnail")
    private val file = encryptedFile("mxc://server/encrypted-file")
    private val thumbnailUrl = "mxc://server/thumbnail"
    private val url = "mxc://server/file"
    private val thumbnailInfo = ThumbnailInfo(size = 10)

    @Test
    fun `create an encrypted source for an image`() {
        val info = ImageInfo(size = 20, thumbnailFile = thumbnailFile, thumbnailInfo = thumbnailInfo)

        thumbnailSource(FileBased.Image("image", file = file, info = info)) shouldBe
            Encrypted(Encrypted.File(thumbnailFile, 10), Encrypted.File(file, 20))
    }

    @Test
    fun `create an unencrypted source for an image`() {
        val info = ImageInfo(size = 20, thumbnailUrl = thumbnailUrl, thumbnailInfo = thumbnailInfo)

        thumbnailSource(FileBased.Image("image", url = url, info = info)) shouldBe
            Unencrypted(Unencrypted.File(thumbnailUrl, 10), Unencrypted.File(url, 20))
    }

    @Test
    fun `ignore an unencrypted thumbnail of an encrypted image`() {
        val info = ImageInfo(thumbnailUrl = thumbnailUrl)

        thumbnailSource(FileBased.Image("image", url = url, file = file, info = info)) shouldBe
            Encrypted(null, Encrypted.File(file, null))
    }

    @Test
    fun `ignore an encrypted thumbnail of an unencrypted image`() {
        val info = ImageInfo(thumbnailFile = thumbnailFile)

        thumbnailSource(FileBased.Image("image", url = url, info = info)) shouldBe
            Unencrypted(null, Unencrypted.File(url, null))
    }

    @Test
    fun `create a source for an image without info`() {
        thumbnailSource(FileBased.Image("image", file = file)) shouldBe Encrypted(null, Encrypted.File(file, null))
    }

    @Test
    fun `create no source for an image without file`() {
        thumbnailSource(FileBased.Image("image", info = ImageInfo(thumbnailUrl = thumbnailUrl))) shouldBe null
    }

    @Test
    fun `create an encrypted source for a video`() {
        val info = VideoInfo(size = 20, thumbnailFile = thumbnailFile, thumbnailInfo = thumbnailInfo)

        thumbnailSource(FileBased.Video("video", file = file, info = info)) shouldBe
            Encrypted(Encrypted.File(thumbnailFile, 10), Encrypted.File(file, 20))
    }

    @Test
    fun `create an unencrypted source for a video`() {
        val info = VideoInfo(size = 20, thumbnailUrl = thumbnailUrl, thumbnailInfo = thumbnailInfo)

        thumbnailSource(FileBased.Video("video", url = url, info = info)) shouldBe
            Unencrypted(Unencrypted.File(thumbnailUrl, 10), Unencrypted.File(url, 20))
    }

    @Test
    fun `create no source for a video without file`() {
        thumbnailSource(FileBased.Video("video", info = VideoInfo(thumbnailUrl = thumbnailUrl))) shouldBe null
    }

    @Test
    fun `create an unencrypted source for a sticker`() {
        val info = ImageInfo(size = 20, thumbnailUrl = thumbnailUrl, thumbnailInfo = thumbnailInfo)

        thumbnailSource(StickerEventContent(url = url, body = "sticker", info = info)) shouldBe
            Unencrypted(Unencrypted.File(thumbnailUrl, 10), Unencrypted.File(url, 20))
    }

    @Test
    fun `ignore an encrypted thumbnail of a sticker`() {
        val info = ImageInfo(thumbnailFile = thumbnailFile)

        thumbnailSource(StickerEventContent(url = url, body = "sticker", info = info)) shouldBe
            Unencrypted(null, Unencrypted.File(url, null))
    }

    @Test
    fun `create an unencrypted source for an image pack image`() {
        val info = ImageInfo(size = 20, thumbnailUrl = thumbnailUrl, thumbnailInfo = thumbnailInfo)

        thumbnailSource(ImagePackEventContent.ImagePackImage(url = url, info = info)) shouldBe
            Unencrypted(Unencrypted.File(thumbnailUrl, 10), Unencrypted.File(url, 20))
    }

    @Test
    fun `create a source for an image pack image without info`() {
        thumbnailSource(ImagePackEventContent.ImagePackImage(url = url)) shouldBe
            Unencrypted(null, Unencrypted.File(url, null))
    }

    @Test
    fun `create an unencrypted source for an inline image`() {
        inlineImageThumbnailSource(url) shouldBe Unencrypted(null, Unencrypted.File(url, null))
    }
}

private fun encryptedFile(url: String): EncryptedFile {
    return EncryptedFile(url = url, key = EncryptedFile.JWK(""), initialisationVector = "", hashes = mapOf())
}
