package app.notekea.chat.data

import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.writeWhole
import co.touchlab.kermit.Logger
import com.ghost.serialization.Ghost
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import java.security.MessageDigest

/**
 * [ChatHistoryStore] as one JSON file per vault in [folder], named by a hash of the vault's path, written whole as a
 * note is ([writeWhole]), so a crash never leaves half a history; writes go one at a time. A file that cannot be read
 * is an empty chat: the chat goes on.
 */
class FileChatHistoryStore(
    private val fileSystem: FileSystem,
    private val folder: Path,
    private val dispatchers: AppDispatchers
) : ChatHistoryStore {
    private val logger = Logger.withTag(tag = LOG_TAG)
    private val writing = Mutex()

    override suspend fun load(vaultPath: String): Conversation =
        withContext(context = dispatchers.io) {
            val file = fileOf(vaultPath = vaultPath)
            val isFile = fileSystem.metadataOrNull(path = file)?.isRegularFile == true
            if (!isFile) return@withContext Conversation()

            try {
                val json = fileSystem.read(file = file) { readUtf8() }
                val dto = Ghost.deserialize<ChatHistoryDto>(json)
                ChatHistoryMappers.toDomain(dto = dto)
            } catch (exception: IOException) {
                logger.w(throwable = exception) { READ_FAILED_MESSAGE }
                Conversation()
            } catch (exception: RuntimeException) {
                // A file written by another version or damaged: its turns are lost, not the chat.
                logger.w(throwable = exception) { READ_FAILED_MESSAGE }
                Conversation()
            }
        }

    override suspend fun save(
        vaultPath: String,
        conversation: Conversation
    ) = withContext(context = dispatchers.io) {
        writing.withLock { write(vaultPath = vaultPath, conversation = conversation) }
    }

    private suspend fun write(vaultPath: String, conversation: Conversation) {
        val file = fileOf(vaultPath = vaultPath)
        val json = Ghost.encodeToString(ChatHistoryMappers.toDto(conversation = conversation))

        try {
            fileSystem.createDirectories(dir = folder)
            fileSystem.writeWhole(file = file, content = json)
        } catch (exception: IOException) {
            logger.w(throwable = exception) { WRITE_FAILED_MESSAGE }
        }
    }

    override suspend fun clear(vaultPath: String) = withContext(context = dispatchers.io) {
        writing.withLock {
            try {
                fileSystem.delete(path = fileOf(vaultPath = vaultPath), mustExist = false)
            } catch (exception: IOException) {
                logger.w(throwable = exception) { WRITE_FAILED_MESSAGE }
            }
        }

        Unit
    }

    private fun fileOf(vaultPath: String): Path {
        val hash = MessageDigest
            .getInstance(SHA_256)
            .digest(vaultPath.toByteArray(charset = Charsets.UTF_8))
            .joinToString(separator = "") { "%02x".format(it) }

        return folder / "$hash$JSON_SUFFIX"
    }

    private companion object {
        const val SHA_256 = "SHA-256"
        const val JSON_SUFFIX = ".json"
        const val LOG_TAG = "FileChatHistoryStore"
        const val READ_FAILED_MESSAGE = "A chat history could not be read"
        const val WRITE_FAILED_MESSAGE = "A chat history could not be written"
    }
}
