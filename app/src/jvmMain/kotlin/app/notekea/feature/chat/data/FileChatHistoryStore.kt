package app.notekea.feature.chat.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.notes.data.writeWhole
import app.notekea.core.platform.data.Sha256
import app.notekea.feature.chat.domain.ChatHistoryStore
import app.notekea.feature.chat.domain.conversation.Conversation
import co.touchlab.kermit.Logger
import com.ghost.serialization.Ghost
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path

/** A file that cannot be read is an empty chat, set aside before the next write, never written over. */
class FileChatHistoryStore(
    private val fileSystem: FileSystem,
    private val folder: Path,
    private val dispatchers: AppDispatchers
) : ChatHistoryStore {
    private val logger = Logger.withTag(LOG_TAG)
    private val writing = Mutex()

    private val unread = mutableSetOf<Path>()

    override suspend fun load(vaultPath: String): Conversation = withContext(dispatchers.io) {
        val file = fileOf(vaultPath)
        val isFile = fileSystem.metadataOrNull(path = file)?.isRegularFile == true
        if (!isFile) return@withContext Conversation()

        try {
            val json = fileSystem.read(file) { readUtf8() }
            val stored = Ghost.deserialize<StoredChatHistory>(json)
            ChatHistoryMappers.toDomain(stored)
        } catch (exception: IOException) {
            unreadable(file, exception)
        } catch (exception: RuntimeException) {
            unreadable(file, exception)
        }
    }

    private suspend fun unreadable(file: Path, exception: Exception): Conversation {
        logger.w(exception) { READ_FAILED_MESSAGE }
        writing.withLock { unread += file }
        return Conversation()
    }

    override suspend fun save(vaultPath: String, conversation: Conversation) = withContext(dispatchers.io) {
        writing.withLock { write(vaultPath, conversation) }
    }

    private suspend fun write(vaultPath: String, conversation: Conversation) {
        val file = fileOf(vaultPath)
        val json = Ghost.encodeToString(ChatHistoryMappers.toStored(conversation))

        try {
            fileSystem.createDirectories(folder)
            if (file in unread) setAside(file)
            fileSystem.writeWhole(file, json)
        } catch (exception: IOException) {
            logger.w(exception) { WRITE_FAILED_MESSAGE }
        }
    }

    private fun setAside(file: Path) {
        val aside = generateSequence(1) { it + 1 }
            .map { folder / "${file.name.removeSuffix(JSON_SUFFIX)}$ASIDE$it$JSON_SUFFIX" }
            .first { !fileSystem.exists(it) }

        if (fileSystem.exists(file)) fileSystem.atomicMove(file, aside)
        unread -= file
    }

    override suspend fun clear(vaultPath: String) = withContext(dispatchers.io) {
        writing.withLock {
            try {
                val file = fileOf(vaultPath)
                val own = file.name.removeSuffix(JSON_SUFFIX)

                fileSystem
                    .listOrNull(folder)
                    .orEmpty()
                    .filter { it.name.startsWith(own) }
                    .forEach { fileSystem.delete(it, false) }

                unread -= file
            } catch (exception: IOException) {
                logger.w(exception) { WRITE_FAILED_MESSAGE }
            }
        }

        Unit
    }

    private fun fileOf(vaultPath: String): Path {
        val hash = Sha256.hexOf(Sha256.of(vaultPath.encodeToByteArray()))
        return folder / "$hash$JSON_SUFFIX"
    }

    private companion object {
        const val JSON_SUFFIX = ".json"
        const val ASIDE = ".unread-"
        const val LOG_TAG = "FileChatHistoryStore"
        const val READ_FAILED_MESSAGE = "A chat history could not be read"
        const val WRITE_FAILED_MESSAGE = "A chat history could not be written"
    }
}
