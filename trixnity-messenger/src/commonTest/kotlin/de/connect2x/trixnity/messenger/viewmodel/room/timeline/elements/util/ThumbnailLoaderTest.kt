package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util

import de.connect2x.trixnity.clientserverapi.model.media.FileTransferProgress
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.messenger.configureTestLogging
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailSource.Encrypted
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailSource.Unencrypted
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest

class ThumbnailLoaderTest {
    private val thumbnailFile = encryptedFile("mxc://server/encrypted-thumbnail")
    private val file = encryptedFile("mxc://server/encrypted-file")
    private val thumbnailUrl = "mxc://server/thumbnail"
    private val url = "mxc://server/file"
    private val limits = ThumbnailLimits(download = 100, memory = 1000)
    private val media = FakeMediaService()

    @BeforeTest
    fun setup() {
        configureTestLogging()
    }

    @Test
    fun `load the encrypted thumbnail`() = runTest {
        media.remote[thumbnailFile.url] = bytes(10)
        media.remote[file.url] = bytes(20)

        loadThumbnailOrOriginal(Encrypted(Encrypted.File(thumbnailFile, 10), Encrypted.File(file, 20))) shouldBe
            bytes(10)
        media.requests shouldContainExactly listOf(Request.EncryptedMedia(thumbnailFile.url, 100, 10))
    }

    @Test
    fun `fall back to the encrypted original when the encrypted thumbnail fails`() = runTest {
        media.remote[file.url] = bytes(20)

        loadThumbnailOrOriginal(Encrypted(Encrypted.File(thumbnailFile, 10), Encrypted.File(file, 20))) shouldBe
            bytes(20)
        media.requests shouldContainExactly
            listOf(Request.EncryptedMedia(thumbnailFile.url, 100, 10), Request.EncryptedMedia(file.url, 100, 20))
    }

    @Test
    fun `load the unencrypted thumbnail`() = runTest {
        media.remote[thumbnailUrl] = bytes(10)

        loadThumbnailOrOriginal(Unencrypted(Unencrypted.File(thumbnailUrl, 10), Unencrypted.File(url, 20))) shouldBe
            bytes(10)
        media.requests shouldContainExactly listOf(Request.Media(thumbnailUrl, 100, 10))
    }

    @Test
    fun `try the unencrypted thumbnail then the server generated thumbnail then the original`() = runTest {
        loadThumbnailOrOriginal(Unencrypted(Unencrypted.File(thumbnailUrl, 10), Unencrypted.File(url, 20))) shouldBe
            null
        media.requests shouldContainExactly
            listOf(
                Request.Media(thumbnailUrl, 100, 10),
                Request.Thumbnail(url, 400, 300, 100),
                Request.Media(url, 100, 20),
            )
    }

    @Test
    fun `load the server generated thumbnail when the unencrypted thumbnail fails`() = runTest {
        media.remoteThumbnails[url] = bytes(5)

        loadThumbnailOrOriginal(Unencrypted(Unencrypted.File(thumbnailUrl, 10), Unencrypted.File(url, 20))) shouldBe
            bytes(5)
        media.requests shouldContainExactly
            listOf(Request.Media(thumbnailUrl, 100, 10), Request.Thumbnail(url, 400, 300, 100))
    }

    @Test
    fun `load the unencrypted original when no thumbnail can be loaded`() = runTest {
        media.remote[url] = bytes(20)

        loadThumbnailOrOriginal(Unencrypted(null, Unencrypted.File(url, 20))) shouldBe bytes(20)
        media.requests shouldContainExactly listOf(Request.Thumbnail(url, 400, 300, 100), Request.Media(url, 100, 20))
    }

    @Test
    fun `request the server generated thumbnail with the given dimensions`() = runTest {
        media.remoteThumbnails[url] = bytes(5)

        ThumbnailLoader(this, media, limits)
            .loadThumbnailOrOriginal(Unencrypted(null, Unencrypted.File(url, null)), width = 128, height = 64) shouldBe
            bytes(5)
        media.requests shouldContainExactly listOf(Request.Thumbnail(url, 128, 64, 100))
    }

    @Test
    fun `skip files whose known size exceeds the download limit without a request`() = runTest {
        media.remote[thumbnailUrl] = bytes(200)
        media.remote[url] = bytes(300)

        loadThumbnailOrOriginal(Unencrypted(Unencrypted.File(thumbnailUrl, 200), Unencrypted.File(url, 300))) shouldBe
            null
        media.requests shouldContainExactly listOf(Request.Thumbnail(url, 400, 300, 100))
    }

    @Test
    fun `skip encrypted files whose known size exceeds the download limit without a request`() = runTest {
        media.remote[thumbnailFile.url] = bytes(200)
        media.remote[file.url] = bytes(300)

        loadThumbnailOrOriginal(Encrypted(Encrypted.File(thumbnailFile, 200), Encrypted.File(file, 300))) shouldBe null
        media.requests.shouldBeEmpty()
    }

    @Test
    fun `skip files whose known size exceeds the memory limit without a request`() = runTest {
        media.remote[file.url] = bytes(60)

        loadThumbnailOrOriginal(
            Encrypted(null, Encrypted.File(file, 60)),
            ThumbnailLimits(download = 100, memory = 50),
        ) shouldBe null
        media.requests.shouldBeEmpty()
    }

    @Test
    fun `download files of unknown size limited by the download limit`() = runTest {
        media.remote[file.url] = bytes(20)

        loadThumbnailOrOriginal(Encrypted(null, Encrypted.File(file, null))) shouldBe bytes(20)
        media.requests shouldContainExactly listOf(Request.EncryptedMedia(file.url, 100, null))
    }

    @Test
    fun `download files of unknown size limited by the memory limit when it is smaller`() = runTest {
        media.remote[file.url] = bytes(20)

        loadThumbnailOrOriginal(
            Encrypted(null, Encrypted.File(file, null)),
            ThumbnailLimits(download = 100, memory = 50),
        ) shouldBe bytes(20)
        media.requests shouldContainExactly listOf(Request.EncryptedMedia(file.url, 50, null))
    }

    @Test
    fun `fall back to the next file when a file of unknown size exceeds the download limit`() = runTest {
        media.remote[thumbnailFile.url] = bytes(200)
        media.remote[file.url] = bytes(20)

        loadThumbnailOrOriginal(Encrypted(Encrypted.File(thumbnailFile, null), Encrypted.File(file, 20))) shouldBe
            bytes(20)
        media.requests shouldContainExactly
            listOf(Request.EncryptedMedia(thumbnailFile.url, 100, null), Request.EncryptedMedia(file.url, 100, 20))
    }

    @Test
    fun `prefer a cached original over downloading the thumbnail`() = runTest {
        media.remote[thumbnailFile.url] = bytes(10)
        media.cached[file.url] = bytes(20)

        loadThumbnailOrOriginal(Encrypted(Encrypted.File(thumbnailFile, 10), Encrypted.File(file, 20))) shouldBe
            bytes(20)
        media.requests shouldContainExactly listOf(Request.EncryptedMedia(file.url, 1000, 20))
    }

    @Test
    fun `prefer the cached thumbnail over the cached original`() = runTest {
        media.cached[thumbnailFile.url] = bytes(10)
        media.cached[file.url] = bytes(20)

        loadThumbnailOrOriginal(Encrypted(Encrypted.File(thumbnailFile, 10), Encrypted.File(file, 20))) shouldBe
            bytes(10)
        media.requests shouldContainExactly listOf(Request.EncryptedMedia(thumbnailFile.url, 1000, 10))
    }

    @Test
    fun `load cached files that exceed the download limit`() = runTest {
        media.cached[url] = bytes(500)

        loadThumbnailOrOriginal(Unencrypted(null, Unencrypted.File(url, 500))) shouldBe bytes(500)
        media.requests shouldContainExactly listOf(Request.Media(url, 1000, 500))
    }

    @Test
    fun `load the cached server generated thumbnail`() = runTest {
        media.cachedThumbnails[url] = bytes(5)

        loadThumbnailOrOriginal(Unencrypted(null, Unencrypted.File(url, 500))) shouldBe bytes(5)
        media.requests shouldContainExactly listOf(Request.Thumbnail(url, 400, 300, 1000))
    }

    @Test
    fun `skip cached files that exceed the memory limit`() = runTest {
        media.cached[file.url] = bytes(2000)
        media.remote[thumbnailFile.url] = bytes(10)

        loadThumbnailOrOriginal(Encrypted(Encrypted.File(thumbnailFile, 10), Encrypted.File(file, 2000))) shouldBe
            bytes(10)
        media.requests shouldContainExactly
            listOf(Request.EncryptedMedia(file.url, 1000, 2000), Request.EncryptedMedia(thumbnailFile.url, 100, 10))
    }

    @Test
    fun `do not download cached files again when they exceed the memory limit`() = runTest {
        media.cached[url] = bytes(2000)

        loadThumbnailOrOriginal(Unencrypted(null, Unencrypted.File(url, null))) shouldBe null
        media.requests shouldContainExactly
            listOf(Request.Media(url, 1000, null), Request.Thumbnail(url, 400, 300, 100))
    }

    @Test
    fun `only load the sent thumbnail for media that cannot be shown as image`() = runTest {
        media.remote[url] = bytes(20)
        media.remoteThumbnails[url] = bytes(5)

        ThumbnailLoader(this, media, limits)
            .loadThumbnailOnly(Unencrypted(Unencrypted.File(thumbnailUrl, null), Unencrypted.File(url, null))) shouldBe
            null
        ThumbnailLoader(this, media, limits)
            .loadThumbnailOnly(Encrypted(Encrypted.File(thumbnailFile, null), Encrypted.File(file, null))) shouldBe null
        media.requests shouldContainExactly
            listOf(Request.Media(thumbnailUrl, 100, null), Request.EncryptedMedia(thumbnailFile.url, 100, null))
    }

    @Test
    fun `load the sent thumbnail for media that cannot be shown as image`() = runTest {
        media.remote[thumbnailFile.url] = bytes(10)

        ThumbnailLoader(this, media, limits)
            .loadThumbnailOnly(Encrypted(Encrypted.File(thumbnailFile, null), Encrypted.File(file, null))) shouldBe
            bytes(10)
    }

    @Test
    fun `report progress with the known size as fallback total`() = runTest {
        media.remote[file.url] = bytes(20)
        val progress = mutableListOf<FileTransferProgress?>()

        ThumbnailLoader(coroutineScope = this, mediaService = media, limits = limits, onProgress = { progress += it })
            .loadThumbnailOrOriginal(Encrypted(null, Encrypted.File(file, 20)))
        progress shouldContainExactly listOf(FileTransferProgress(0, 20), FileTransferProgress(20, 20))
    }

    @Test
    fun `do not report progress for cached files`() = runTest {
        media.cached[file.url] = bytes(20)
        val progress = mutableListOf<FileTransferProgress?>()

        ThumbnailLoader(coroutineScope = this, mediaService = media, limits = limits, onProgress = { progress += it })
            .loadThumbnailOrOriginal(Encrypted(null, Encrypted.File(file, 20)))
        progress.shouldBeEmpty()
    }

    private suspend fun CoroutineScope.loadThumbnailOrOriginal(
        source: ThumbnailSource,
        limits: ThumbnailLimits = this@ThumbnailLoaderTest.limits,
    ): ByteArray? {
        return ThumbnailLoader(this, media, limits).loadThumbnailOrOriginal(source)
    }
}

private fun bytes(size: Int): ByteArray {
    return ByteArray(size) { size.toByte() }
}

private fun encryptedFile(url: String): EncryptedFile {
    return EncryptedFile(url = url, key = EncryptedFile.JWK(""), initialisationVector = "", hashes = mapOf())
}
