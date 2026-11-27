package de.connect2x.trixnity.messenger

import de.connect2x.trixnity.messenger.settings.FileSystemSettingsStorage
import de.connect2x.trixnity.messenger.settings.SettingsHolder
import de.connect2x.trixnity.messenger.util.RootPath
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

actual fun platformMatrixMessengerSettingsHolderModule(): Module = module {
    single<MatrixMessengerSettingsHolder> {
            val rootPath = get<RootPath>().path
            MatrixMessengerSettingsHolderImpl(
                FileSystemSettingsStorage(
                    path = rootPath.resolve("settings.json"),
                    tmpPath = rootPath.resolve("settings.json.tmp"),
                    fileSystem = get(),
                )
            )
        }
        .bind<SettingsHolder<*>>()
}
