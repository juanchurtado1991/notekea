package app.notekea.chat.eval

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.documents.data.TikaDocumentReader
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.data.DocumentAwareContentStore
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.LuceneVectorIndex
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.web.domain.FakePageBrowser
import app.notekea.core.web.domain.PageProblem
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.core.web.domain.WebSearchProvider
import app.notekea.feature.ai.data.LlamaLlmEngine
import app.notekea.feature.ai.domain.ModelSetup
import app.notekea.feature.cards.data.GhostCardsReader
import app.notekea.feature.cards.domain.making.MakeCardsUseCase
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.CompactChatUseCase
import app.notekea.feature.chat.domain.FakeChatHistoryStore
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.answer.PassageSearch
import app.notekea.feature.chat.domain.finish.ProposalCheck
import app.notekea.feature.chat.domain.frame.TaskFramer
import app.notekea.feature.chat.domain.frame.TurnFrames
import app.notekea.feature.chat.domain.loop.LoopTools
import app.notekea.feature.chat.domain.replies.AnswerHelpUseCase
import app.notekea.feature.chat.domain.replies.ConverseUseCase
import app.notekea.feature.chat.domain.replies.DescribeVaultUseCase
import app.notekea.feature.chat.domain.replies.HelpGuide
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.feature.chat.domain.sources.FakeSourceSites
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.turn.RunTurnUseCase
import app.notekea.feature.chat.domain.understand.TurnRouter
import app.notekea.feature.chat.domain.writing.CardMaker
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import app.notekea.feature.chat.domain.writing.PageReader
import app.notekea.feature.chat.presentation.ResourceReplyLines
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.search.domain.index.FakeIndexStateStore
import app.notekea.feature.search.domain.index.IndexVaultUseCase
import app.notekea.feature.search.domain.index.PlanIndexUseCase
import app.notekea.feature.tree.data.OkioNoteMetadataReader
import app.notekea.shell.data.chat.CardsForChat
import app.notekea.shell.data.chat.VaultActionRunner
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okio.FileSystem
import org.junit.Assume.assumeTrue

/**
 * The chat as a person uses it: the app's [ChatViewModel] over the real models and a copy of the Sample Vault, fed the
 * conversations of `smoke-data/eval/chat-probes.txt` (`@open`, `@confirm` as directions) and written out as Copy
 * chat writes them, with the loop's calls, to `build/reports/chat-probe-<size>.md`. A tool to read, not a pass or fail.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatProbeChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size = ModelSize.fromId(System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()
    private val fileSystem = FileSystem.SYSTEM
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private val embedder = LlamaTextEmbedder(
        System.getProperty("notekea.embedding.model").orEmpty(),
        natives
    )

    private val setup = ModelSetup(
        size,
        folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        folder.resolve("bge-reranker-v2-m3-Q4_K_M.gguf").toString(),
        GPU_SLOTS,
        ModelSetup.CONTEXT_TOKENS,
        true
    )

    private val engine = LlamaLlmEngine(
        { Outcome.Success(setup) },
        natives,
        dispatchers
    )

    // The calls the loop's model wrote for each conversation, written under it in the report to tell why a reply went
    // wrong.
    private val calls = mutableListOf<String>()
    private val replies = StepReplies()

    private val calling = object : LlmEngine by engine {
        override fun generate(
            messages: List<ChatMessage>,
            options: GenerationOptions
        ): Flow<String> = flow {
            val call = StringBuilder()
            replies.next(messages)?.let { calls += "reply: $it" }

            engine
                .generate(messages, options)
                .collect {
                    call.append(it)
                    emit(it)
                }

            calls += call.toString()
        }
    }

    @AfterTest
    fun tearDown() {
        engine.close()
        embedder.close()
        Dispatchers.resetMain()
        main.close()
    }

    @Test
    fun `the probe conversations are written out as the chat answers them`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))
        Dispatchers.setMain(main)

        val probes = File(
            System.getProperty(PROBES_PROPERTY)?.takeIf { it.isNotBlank() } ?: DEFAULT_PROBES
        ).readText()
            .split(Regex("(?m)^---\\s*$"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val report = StringBuilder("# Chat probe (${size.id})\n")

        probes.forEachIndexed { index, probe ->
            val vault = CommittedVault.own() ?: CommittedVault.copy()

            val lines = probe
                .lines()
                .map { it.trim() }
                .filter {
                    it.isNotEmpty() && !it.startsWith("#")
                }

            val earlier = lines
                .firstOrNull { it.startsWith(HISTORY) }
                ?.removePrefix(HISTORY)
                ?.trim()
                ?.toInt() ?: 0

            val chat = chatOf(vault, earlier)

            val started = System.currentTimeMillis()
            val start = System.nanoTime()

            lines.filterNot { it.startsWith(HISTORY) }.forEach { line ->
                play(chat, line)
            }

            val seconds = (System.nanoTime() - start) / NANOS_PER_SECOND

            chat.second.onIntent(ChatIntent.OnCopyChat)
            awaitIdle(chat.second)

            report.append("\n\n<!-- probe ${index + 1}, $seconds s -->\n")

            report.append(
                chat.third.copied
                    .lastOrNull()
                    .orEmpty()
            )

            report.append("\n<!-- ${ProbeMemory.of(chat.second)} -->")
            calls.forEach { report.append("\n<!-- call: $it -->") }

            report.append(
                CommittedVault.writtenSince(vault, started)
            )

            // The audit compares with the committed Sample Vault: a vault of one's own has nothing to compare with.
            if (CommittedVault.own() == null) report.append("\n<!-- audit: ${VaultAudit.of(vault)} -->")

            vault.deleteRecursively()
        }

        File("build/reports/chat-probe-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(report.toString())
        }
    }

    private suspend fun play(chat: Triple<File, ChatViewModel, FakeTextClipboard>, line: String) {
        val viewModel = chat.second

        when {
            line.startsWith(OPEN) -> {
                viewModel.onIntent(
                    ChatIntent.OnActiveNoteChange(
                        RelativePath(line.removePrefix(OPEN).trim())
                    )
                )
            }

            line == CONFIRM -> {
                viewModel
                    .state
                    .value
                    .entries
                    .lastOrNull()
                    ?.let { viewModel.onIntent(ChatIntent.OnActionConfirm(it.id)) }
            }

            else -> {
                // A backslash and an n written in a line are a line break: a pasted message of several lines.
                viewModel.onIntent(ChatIntent.OnQuestionChange(line.replace("\\n", "\n")))
                viewModel.onIntent(ChatIntent.OnSend)
            }
        }

        awaitIdle(viewModel)

        // As the app's index, the vault read again once a change is done: a note just written can be the next one's.
        if (line == CONFIRM) {
            val notes = notesOf(
                chat.first,
                OkioNoteScanner(fileSystem, dispatchers)
            )

            viewModel.onIntent(
                CommittedVault.notesChange(notes, chat.first)
            )

            awaitIdle(viewModel)
        }
    }

    private suspend fun awaitIdle(chat: ChatViewModel) {
        delay(SETTLE_MILLIS)
        while (chat.state.value.isAnswering) delay(SETTLE_MILLIS)
        delay(SETTLE_MILLIS)
    }

    private suspend fun chatOf(
        vault: File,
        earlier: Int
    ): Triple<File, ChatViewModel, FakeTextClipboard> {
        val store = OkioNoteContentStore(fileSystem, dispatchers, NioNoteFileAttributes(), NoteLocks())
        val scanner = OkioNoteScanner(fileSystem, dispatchers)
        val texts = DocumentAwareContentStore(store, TikaDocumentReader(dispatchers))
        val cache = NoteTextCache(texts)

        val notes = notesOf(vault, scanner)

        val indexFolder = Files.createTempDirectory("notekea-probe-index").toString()
        val index = LuceneVectorIndex(indexFolder, dispatchers)
        val sections = NoteSections(OutlineFinder())

        IndexVaultUseCase(
            planIndex = PlanIndexUseCase(),
            chunkNote = ChunkNoteUseCase(sections),
            noteContentStore = texts,
            textEmbedder = embedder,
            vectorIndex = index,
            indexStateStore = FakeIndexStateStore()
        )(
            vault.path,
            notes.map { it.file }
        ).last()

        val clipboard = FakeTextClipboard()

        val viewModel = viewModelOf(
            vault,
            ProbeRunner.of(
                store,
                scanner,
                cache,
                engine,
                fileSystem,
                dispatchers
            ),
            PassageSearch(embedder, index, cache, engine),
            cache,
            // The app's study cards, as the chat makes them: without them every request of cards ended NoCards.
            CardsForChat(
                MakeCardsUseCase(
                    engine,
                    GhostCardsReader(),
                    texts,
                    sections
                )
            ),
            clipboard,
            CommittedVault.earlierChat(vault, earlier)
        )

        viewModel.onIntent(ChatIntent.OnShown)

        viewModel.onIntent(CommittedVault.notesChange(notes, vault))

        viewModel.onIntent(ChatIntent.OnIndexChange(true))
        awaitIdle(viewModel)

        return Triple(vault, viewModel, clipboard)
    }

    private fun viewModelOf(
        vault: File,
        runner: VaultActionRunner,
        answer: PassageSearch,
        cache: NoteTextCache,
        cards: CardMaker,
        clipboard: FakeTextClipboard,
        history: FakeChatHistoryStore
    ): ChatViewModel {
        val guide = HelpGuide.of(File(GUIDE).readText())

        return ChatViewModel(
            vault.path,
            ConverseUseCase(engine, cache),
            AnswerHelpUseCase(
                engine,
                { guide },
                GhostModelJson()
            ),
            DescribeVaultUseCase(
                engine,
                cache,
                ProbeFindings.of(),
                GhostModelJson()
            ),
            PreviewPlatformConventions.linux,
            CompactChatUseCase(engine),
            runner,
            JvmLocalCalendar(),
            Clock.System,
            history,
            clipboard,
            engine,
            AnswerFromPagesUseCase(engine),
            loopOf(runner, answer, cache, cards),
            TurnRouter(calling, GhostModelJson()),
            FakeAppPreferencesStore(),
            ResourceReplyLines(),
            FakeSourceSites(sites = emptyList()),
            TikaDocumentReader(dispatchers),
            VaultGuide(cache)
        )
    }

    // The loop as the app builds it, offline unless -PchatWeb=live, its calls kept by [calling].
    private fun loopOf(
        runner: VaultActionRunner,
        answer: PassageSearch,
        cache: NoteTextCache,
        cards: CardMaker
    ): RunTurnUseCase {
        val vaultGuide = VaultGuide(cache)

        val pages = pagePassagesOf(calling, embedder)

        // The web the web's evaluation reads, its pages kept in -PwebPages: research is probed as a person sees it.
        val web = WebEvalTools(engine = calling, embedder = embedder, dispatchers = dispatchers)
            .takeIf {
                System.getProperty("notekea.chat.web") == "live"
            }

        val tools = LoopTools(
            calling,
            answer,
            cache,
            runner,
            web?.clips ?: PageReader { Outcome.Failure(PageProblem.OFFLINE) },
            pages,
            JetBrainsMarkdownLinkFinder(),
            web?.search ?: WebSearchProvider { _, _ ->
                Outcome.Failure(WebSearchProblem.OFFLINE)
            }
        )

        return RunTurnUseCase(
            calling,
            tools.toolsets(),
            vaultGuide,
            ProposalCheck(
                CheckPlanUseCase(),
                ComposeNotesUseCase(
                    engine,
                    cache,
                    GhostTextNotesReader(),
                    GhostModelJson(),
                    cardMaker = cards,
                    chartMaker = probeCharts(fileSystem, dispatchers)
                )
            ),
            Clock.System,
            GhostModelJson(),
            FakePageBrowser(),
            frames = TurnFrames(
                TaskFramer(calling, GhostModelJson()),
                answer,
                vaultGuide
            ),
            replyLines = ResourceReplyLines()
        )
    }

    private suspend fun notesOf(vault: File, scanner: OkioNoteScanner): List<NoteEntry> {
        val listing = (scanner.scan(vaultPath = vault.path) as Outcome.Success).value
        val reader = OkioNoteMetadataReader(fileSystem, dispatchers)

        val documents = listing.attachments.filter {
            DocumentFormat.of(path = it.path) != null
        }

        return listing.files.map {
            NoteEntry(it, reader.read(vault.path, it.path) ?: NoteMetadata.NONE)
        } + documents.map { NoteEntry(it, NoteMetadata.NONE) }
    }

    private companion object {
        const val GPU_SLOTS = 4
        const val SETTLE_MILLIS = 300L
        const val NANOS_PER_SECOND = 1_000_000_000L
        const val OPEN = "@open"
        const val CONFIRM = "@confirm"
        const val HISTORY = "@history"
        const val PROBES_PROPERTY = "notekea.chat.probes"
        const val DEFAULT_PROBES = "../smoke-data/eval/chat-probes.txt"
        const val GUIDE = "src/commonMain/composeResources/files/guide/guide.md"
    }
}
