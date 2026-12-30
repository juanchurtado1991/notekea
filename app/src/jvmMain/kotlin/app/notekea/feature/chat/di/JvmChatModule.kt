package app.notekea.feature.chat.di

import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.chat.data.FileChatHistoryStore
import app.notekea.feature.chat.data.SqliteStepMemory
import app.notekea.feature.chat.domain.ChatHistoryStore
import app.notekea.feature.chat.domain.context.StepMemory
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.dsl.module

val jvmChatModule = module {
    single<ChatHistoryStore> {
        FileChatHistoryStore(
            fileSystem = FileSystem.SYSTEM,
            folder = get<PlatformConventions>().appDataDirectory.toPath() / CHAT_FOLDER,
            dispatchers = get()
        )
    }

    single<StepMemory> { SqliteStepMemory() }
}

private const val CHAT_FOLDER = "chat"
