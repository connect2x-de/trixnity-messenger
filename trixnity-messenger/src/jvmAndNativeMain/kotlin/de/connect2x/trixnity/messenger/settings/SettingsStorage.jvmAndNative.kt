package de.connect2x.trixnity.messenger.settings

import de.connect2x.trixnity.messenger.util.IOOrDefault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path

class FileSystemSettingsStorage(private val path: Path, private val tmpPath: Path, private val fileSystem: FileSystem) :
    SettingsStorage {
    init {
        path.parent?.let { if (!fileSystem.exists(it)) fileSystem.createDirectories(it) }
    }

    override suspend fun write(settings: String) =
        withContext(Dispatchers.IOOrDefault) {
            fileSystem.write(tmpPath) { writeUtf8(settings) }
            fileSystem.atomicMove(tmpPath, path)
        }

    override suspend fun read(): String? {
        val finalPath = if (fileSystem.exists(path)) path else if (fileSystem.exists(tmpPath)) tmpPath else null
        return if (finalPath != null) {
            withContext(Dispatchers.IOOrDefault) {
                val result = fileSystem.read(finalPath) { readUtf8() }
                if (finalPath == tmpPath) {
                    write(result)
                }
                result
            }
        } else null
    }
}
