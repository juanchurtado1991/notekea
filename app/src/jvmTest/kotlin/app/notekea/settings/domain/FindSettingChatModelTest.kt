package app.notekea.settings.domain

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.chat.eval.EvalModels
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.settings.domain.SettingsPlace
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The setting the real model picks for a question, where lists of words did. Run by hand, `./gradlew
 * :app:chatModelTest -PchatModels=<folder> -PchatSize=<size> --tests "*FindSettingChatModelTest"`, skipped without the
 * files.
 */
class FindSettingChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.COMPACT
    private var engine: LlamaLlmEngine? = null

    @AfterTest
    fun tearDown() {
        engine?.close()
    }

    @Test
    fun `a question finds the setting it is about, in any language, and none when it is about none`() = runBlocking {
        val find = FindSettingUseCase(engine())

        val missed = QUESTIONS.mapNotNull { (question, place) ->
            val found = find(question)
            if (found == place) null else question to found
        }

        assertEquals(emptyList(), missed)
    }

    private fun engine(): LlamaLlmEngine {
        val model = folder.resolve(EvalModels.FILES.getValue(size))
        val reranker = folder.resolve(EvalModels.RERANKER_FILE)
        assumeTrue(Files.isRegularFile(model) && Files.isRegularFile(reranker))

        val setup = ModelSetup(
            size,
            model.toString(),
            reranker.toString(),
            1,
            ModelSetup.CONTEXT_TOKENS,
            System.getProperty("notekea.chat.gpu") != "false"
        )

        return LlamaLlmEngine(
            setupSource = { Outcome.Success(setup) },
            nativeFolder = Files.createTempDirectory("notekea-natives").toString(),
            dispatchers = JvmAppDispatchers()
        ).also { engine = it }
    }

    private companion object {
        val QUESTIONS = listOf(
            "¿dónde pongo el token?" to SettingsPlace.SYNC_TOKEN,
            "wo trage ich das Zugriffstoken ein?" to SettingsPlace.SYNC_TOKEN,
            "how do I change the language?" to SettingsPlace.GENERAL_LANGUAGE,
            "comment mettre l'application en français ?" to SettingsPlace.GENERAL_LANGUAGE,
            "la letra se ve muy chica" to SettingsPlace.EDITOR_TEXT_SIZE,
            "le righe sono troppo larghe" to SettingsPlace.EDITOR_LINE_WIDTH,
            "quiero el modo oscuro" to SettingsPlace.APPEARANCE_MODE,
            "comment passer en mode sombre ?" to SettingsPlace.APPEARANCE_MODE,
            "the animations make me dizzy" to SettingsPlace.APPEARANCE_REDUCE_MOTION,
            "como mudo o tema de cores?" to SettingsPlace.APPEARANCE_THEME,
            "¿en qué carpeta se guardan las imágenes que pego?" to SettingsPlace.FILES_ATTACHMENTS,
            "in welchem Ordner liegen die Vorlagen?" to SettingsPlace.FILES_TEMPLATES,
            "which folder do my daily notes go to?" to SettingsPlace.FILES_DAILY_FOLDER,
            "make the chat forget everything it knows about me" to SettingsPlace.CHAT_MEMORY_FORGET_ALL,
            "que el chat no recuerde nada entre conversaciones" to SettingsPlace.CHAT_MEMORY_ON,
            "¿qué versión tengo?" to SettingsPlace.ABOUT_VERSION,
            "do you send my data anywhere?" to SettingsPlace.ABOUT_PRIVACY,
            "où sont les raccourcis clavier ?" to SettingsPlace.SHORTCUTS_LIST,
            "¿cada cuánto busca cambios al sincronizar?" to SettingsPlace.SYNC_INTERVAL,
            "ich möchte einen neuen Status hinzufügen" to SettingsPlace.PROPERTIES_STATUSES,
            "where are the AI models stored on my disk?" to SettingsPlace.AI_MODEL_FOLDER,
            "¿cuál es la capital de Francia?" to null,
            "what can I change here?" to null,
            "schreib mir ein Gedicht" to null
        )
    }
}
