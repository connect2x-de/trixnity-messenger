package de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.file

import de.connect2x.trixnity.client.MatrixClient
import de.connect2x.trixnity.client.media.MediaService
import de.connect2x.trixnity.core.model.UserId
import de.connect2x.trixnity.core.model.events.m.room.EncryptedFile
import de.connect2x.trixnity.core.model.events.m.room.ImageInfo
import de.connect2x.trixnity.core.model.events.m.room.ThumbnailInfo
import de.connect2x.trixnity.messenger.configureTestLogging
import de.connect2x.trixnity.messenger.createTestDefaultTrixnityMessengerModules
import de.connect2x.trixnity.messenger.testMatrixClientViewModelContext
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.FakeMediaService
import de.connect2x.trixnity.messenger.viewmodel.room.timeline.elements.util.ThumbnailSource
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import io.kotest.matchers.shouldBe
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class ImageTimelineElementViewModelTest {
    private val userId = UserId("test", "server")
    private val media = FakeMediaService()
    private val file = encryptedFile("mxc://localhost/file")
    private val thumbnailFile = encryptedFile("mxc://localhost/thumbnail")
    private val thumbnail = "thumbnail".encodeToByteArray()

    @BeforeTest
    fun setup() {
        configureTestLogging()
    }

    @Test
    fun `load the thumbnail`() = runTest {
        media.remote[thumbnailFile.url] = thumbnail

        val cut = cut(ImageInfo(thumbnailFile = thumbnailFile))
        backgroundScope.launch { cut.thumbnail.collect {} }

        delay(100.milliseconds)
        cut.thumbnail.value shouldBe thumbnail
    }

    @Test
    fun `return 'null' for a thumbnail that cannot be loaded`() = runTest {
        val cut = cut(ImageInfo(thumbnailFile = thumbnailFile))
        backgroundScope.launch { cut.thumbnail.collect {} }

        delay(100.milliseconds)
        cut.thumbnail.value shouldBe null
    }

    @Test
    fun `report progress with the known size as total and clear it after loading`(): TestResult {
        return checkThumbnailProgress(ThumbnailInfo(size = 18), 0.5f)
    }

    @Test
    fun `report progress without percent for an unknown size`(): TestResult {
        return checkThumbnailProgress(null, null)
    }

    private fun checkThumbnailProgress(thumbnailInfo: ThumbnailInfo?, expected: Float?): TestResult {
        return runTest {
            val downloadGate = CompletableDeferred<Unit>()
            media.remote[thumbnailFile.url] = thumbnail
            media.downloadGate = downloadGate

            val cut = cut(ImageInfo(thumbnailFile = thumbnailFile, thumbnailInfo = thumbnailInfo))
            backgroundScope.launch { cut.thumbnail.collect {} }

            delay(10.milliseconds)
            cut.thumbnail.value shouldBe null
            assertNotNull(cut.thumbnailLoadingProgress.value).percent shouldBe expected

            downloadGate.complete(Unit)
            delay(10.milliseconds)
            cut.thumbnail.value shouldBe thumbnail
            cut.thumbnailLoadingProgress.value shouldBe null
        }
    }

    private fun encryptedSource(thumbnailSize: Long?): ThumbnailSource {
        return ThumbnailSource.Encrypted(
            thumbnail = ThumbnailSource.Encrypted.File(thumbnailFile, thumbnailSize),
            original = ThumbnailSource.Encrypted.File(file, null),
        )
    }

    private fun matrixClient(): MatrixClient {
        val di = koinApplication { modules(module { single<MediaService> { media } }) }.koin
        val matrixClient = mock<MatrixClient>()
        every { matrixClient.di } returns di
        return matrixClient
    }

    private fun TestScope.cut(info: ImageInfo): ImageTimelineElementViewModelImpl {
        val di = koinApplication { modules(createTestDefaultTrixnityMessengerModules(mapOf(userId to matrixClient()))) }
        return ImageTimelineElementViewModelImpl(
            viewModelContext = testMatrixClientViewModelContext(di = di.koin, userId = userId),
            url = null,
            encryptedFile = file,
            info = info,
            thumbnailSource = encryptedSource(info.thumbnailInfo?.size),
            fileName = "test.png",
        )
    }
}

private fun encryptedFile(url: String): EncryptedFile {
    return EncryptedFile(url = url, key = EncryptedFile.JWK(""), initialisationVector = "", hashes = mapOf())
}
