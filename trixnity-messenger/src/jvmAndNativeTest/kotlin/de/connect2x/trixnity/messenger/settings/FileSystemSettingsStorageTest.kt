package de.connect2x.trixnity.messenger.settings

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.Sink
import okio.fakefilesystem.FakeFileSystem

class FileSystemSettingsStorageTest {
    private lateinit var fileSystem: FaultyFileSystem
    private val basePath = "/test/app/settings".toPath()
    private val path = basePath.resolve("settings.json")
    private val tmpPath = basePath.resolve("settings.json.tmp")

    private class FaultyFileSystem(delegate: FileSystem) : ForwardingFileSystem(delegate) {
        var failOnWrite = false
        var partialWriteBeforeFailure = false
        var failOnAtomicMove = false

        override fun sink(file: Path, mustCreate: Boolean): Sink {
            if (failOnWrite && file.name.endsWith(".tmp")) {
                val delegateSink = super.sink(file, mustCreate)
                return if (partialWriteBeforeFailure) {
                    object : Sink by delegateSink {
                        override fun write(source: Buffer, byteCount: Long) {
                            delegateSink.write(source, minOf(byteCount, 5L))
                            throw IOException("Simulated write failure during write")
                        }
                    }
                } else {
                    throw IOException("Simulated write failure on open")
                }
            }
            return super.sink(file, mustCreate)
        }

        override fun atomicMove(source: Path, target: Path) {
            if (failOnAtomicMove) {
                throw IOException("Simulated move failure")
            }
            super.atomicMove(source, target)
        }
    }

    @BeforeTest
    fun setup() {
        fileSystem = FaultyFileSystem(FakeFileSystem())
    }

    private fun createCut(storagePath: Path = path, storageTmpPath: Path = tmpPath) =
        FileSystemSettingsStorage(path = storagePath, tmpPath = storageTmpPath, fileSystem = fileSystem)

    @Test
    fun `creates parent directory on init if it does not exist`() {
        fileSystem.exists(basePath) shouldBe false
        createCut()
        fileSystem.exists(basePath) shouldBe true
    }

    @Test
    fun `does not fail on init if parent directory already exists`() {
        fileSystem.createDirectories(basePath)
        createCut()
        fileSystem.exists(basePath) shouldBe true
    }

    @Test
    fun `read returns null when neither path nor tmpPath exists`() = runTest {
        val cut = createCut()
        cut.read().shouldBeNull()
    }

    @Test
    fun `read returns content from path when path exists and tmpPath does not`() = runTest {
        val cut = createCut()
        fileSystem.write(path) { writeUtf8("{\"key\":\"value\"}") }

        cut.read() shouldBe "{\"key\":\"value\"}"
    }

    @Test
    fun `read falls back to tmpPath when path does not exist but tmpPath exists`() = runTest {
        val cut = createCut()
        fileSystem.write(tmpPath) { writeUtf8("{\"key\":\"recovered_from_tmp\"}") }

        cut.read() shouldBe "{\"key\":\"recovered_from_tmp\"}"
    }

    @Test
    fun `read prefers path over tmpPath when both exist`() = runTest {
        val cut = createCut()
        fileSystem.write(path) { writeUtf8("{\"key\":\"valid_path_content\"}") }
        fileSystem.write(tmpPath) { writeUtf8("{\"key\":\"uncommitted_tmp_content\"}") }

        cut.read() shouldBe "{\"key\":\"valid_path_content\"}"
    }

    @Test
    fun `write writes to tmpPath and atomically moves to path`() = runTest {
        val cut = createCut()
        cut.write("{\"saved\":\"settings\"}")

        fileSystem.exists(path) shouldBe true
        fileSystem.exists(tmpPath) shouldBe false
        fileSystem.read(path) { readUtf8() } shouldBe "{\"saved\":\"settings\"}"
        cut.read() shouldBe "{\"saved\":\"settings\"}"
    }

    @Test
    fun `write overwrites existing settings in path`() = runTest {
        val cut = createCut()
        cut.write("{\"version\":1}")
        cut.read() shouldBe "{\"version\":1}"

        cut.write("{\"version\":2}")
        fileSystem.exists(tmpPath) shouldBe false
        cut.read() shouldBe "{\"version\":2}"
        fileSystem.read(path) { readUtf8() } shouldBe "{\"version\":2}"
    }

    @Test
    fun `write failure during temporary file write leaves previously committed settings unchanged`() = runTest {
        val cut = createCut()
        cut.write("{\"version\":1}")
        cut.read() shouldBe "{\"version\":1}"

        fileSystem.failOnWrite = true
        shouldThrow<IOException> { cut.write("{\"version\":2}") }

        cut.read() shouldBe "{\"version\":1}"
        fileSystem.read(path) { readUtf8() } shouldBe "{\"version\":1}"
    }

    @Test
    fun `partial write failure during temporary file write leaves previously committed settings unchanged`() = runTest {
        val cut = createCut()
        cut.write("{\"version\":1}")
        cut.read() shouldBe "{\"version\":1}"

        fileSystem.failOnWrite = true
        fileSystem.partialWriteBeforeFailure = true
        shouldThrow<IOException> { cut.write("{\"version\":2}") }

        fileSystem.exists(tmpPath) shouldBe true
        cut.read() shouldBe "{\"version\":1}"
        fileSystem.read(path) { readUtf8() } shouldBe "{\"version\":1}"
    }

    @Test
    fun `failure during move leaves previously committed settings unchanged`() = runTest {
        val cut = createCut()
        cut.write("{\"version\":1}")
        cut.read() shouldBe "{\"version\":1}"

        fileSystem.failOnAtomicMove = true
        shouldThrow<IOException> { cut.write("{\"version\":2}") }

        fileSystem.exists(tmpPath) shouldBe true
        fileSystem.read(tmpPath) { readUtf8() } shouldBe "{\"version\":2}"
        cut.read() shouldBe "{\"version\":1}"
        fileSystem.read(path) { readUtf8() } shouldBe "{\"version\":1}"

        fileSystem.failOnAtomicMove = false
        cut.write("{\"version\":3}")
        fileSystem.exists(tmpPath) shouldBe false
        cut.read() shouldBe "{\"version\":3}"
        fileSystem.read(path) { readUtf8() } shouldBe "{\"version\":3}"
    }
}
