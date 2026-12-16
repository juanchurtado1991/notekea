package app.notekea.chat.eval

import app.notekea.ai.data.LlamaLlmEngine
import app.notekea.ai.domain.ModelSetup
import app.notekea.ai.domain.ModelSize
import app.notekea.cards.data.GhostCardsReader
import app.notekea.cards.domain.MakeCardsUseCase
import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.CompactChatUseCase
import app.notekea.chat.domain.FakeChatHistoryStore
import app.notekea.chat.domain.agent.ProposalCheck
import app.notekea.chat.domain.answer.ConverseUseCase
import app.notekea.chat.domain.answer.DescribeVaultUseCase
import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.chat.domain.help.AnswerHelpUseCase
import app.notekea.chat.domain.help.HelpGuide
import app.notekea.chat.domain.loop.ChatLoop
import app.notekea.chat.domain.loop.RunTurnUseCase
import app.notekea.chat.domain.loop.frame.TaskFramer
import app.notekea.chat.domain.loop.frame.TurnFrames
import app.notekea.chat.domain.loop.steps.LoopTools
import app.notekea.chat.domain.plan.CardMaker
import app.notekea.chat.domain.plan.CheckPlanUseCase
import app.notekea.chat.domain.plan.ComposeNotesUseCase
import app.notekea.chat.domain.plan.PageProblem
import app.notekea.chat.domain.plan.PageReader
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.AnswerFromPagesUseCase
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatSources
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.documents.data.DocumentAwareContentStore
import app.notekea.core.documents.data.TikaDocumentReader
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.notes.data.GhostFrontmatterParser
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.LuceneVectorIndex
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.preferences.domain.FakeAppPreferencesStore
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.core.web.domain.WebSearchProvider
import app.notekea.search.domain.FakeIndexStateStore
import app.notekea.search.domain.IndexVaultUseCase
import app.notekea.search.domain.PlanIndexUseCase
import app.notekea.shell.data.chat.CardsForChat
import app.notekea.shell.data.chat.VaultActionRunner
import app.notekea.tree.data.OkioNoteMetadataReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okio.FileSystem
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Clock

/**
 * The chat as a person uses it: the app's [ChatViewModel] over the real models and a copy of the Sample Vault, fed the
 * conversations of `smoke-data/eval/chat-probes.txt` (`@open`, `@confirm` as directions) and written out as Copy
 * chat writes them, with the loop's calls, to `build/reports/chat-probe-<size>.md`. A tool to read, not a pass or fail.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatProbeChatModelTest {
    private val folder = Path.of(System.getProperty("notekea.chat.models").orEmpty())
    private val size =
        ModelSize.fromId(id = System.getProperty("notekea.chat.size")) ?: ModelSize.STANDARD
    private val dispatchers = JvmAppDispatchers()
    private val natives = Files.createTempDirectory("notekea-natives").toString()
    private val fileSystem = FileSystem.SYSTEM
    private val main = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private val embedder = LlamaTextEmbedder(
        modelPath = System.getProperty("notekea.embedding.model").orEmpty(),
        nativeFolder = natives
    )

    private val setup = ModelSetup(
        size = size,
        modelPath = folder.resolve(EvalModels.FILES.getValue(size)).toString(),
        rerankerPath = folder.resolve("bge-reranker-v2-m3-Q4_K_M.gguf").toString(),
        slots = GPU_SLOTS,
        contextTokens = ModelSetup.CONTEXT_TOKENS,
        onGpu = true,
        // NOTEKEA_GPU_SHARE puts only that share of the layers on the GPU, as the app does on a smaller card (goal
        // point 6: 0.875 for 8 GB, 0.625 for 6 GB, from ChatModel.gpuShareOn); all of them when unset.
        gpuShare = System.getenv("NOTEKEA_GPU_SHARE")?.toFloatOrNull() ?: 1f
    )

    private val llama = LlamaLlmEngine(
        setupSource = { Outcome.Success(value = setup) },
        nativeFolder = natives,
        dispatchers = dispatchers
    )

    // -PchatReplies keeps the model's replies and reads them back, as the pools do: a branch run asks the model only
    // what its code changed (it was passed and never read, 2026-12-11).
    private val engine = ReplyCache.around(engine = llama, modelPath = setup.modelPath)

    // The loop's engine for one conversation, its calls kept in [calls] to write under it: why a reply went wrong.
    // Each conversation has its own, as they run side by side (the calls of every earlier one were written under each).
    private fun callingOf(calls: MutableList<String>): LlmEngine = object : LlmEngine by engine {
        private val replies = StepReplies()

        override fun generate(
            messages: List<ChatMessage>,
            options: GenerationOptions
        ): Flow<String> = flow {
            val call = StringBuilder()
            replies.next(messages = messages)?.let { calls += "reply: $it" }

            engine
                .generate(messages, options)
                .collect {
                    call.append(it)
                    emit(value = it)
                }

            calls += call.toString()
        }
    }

    @AfterTest
    fun tearDown() {
        (engine as? ReplyCache)?.note()
        llama.close()
        embedder.close()
        Dispatchers.resetMain()
        main.close()
    }

    @Test
    fun `the probe conversations are written out as the chat answers them`() = runBlocking {
        assumeTrue(Files.isRegularFile(Path.of(setup.modelPath)))
        Dispatchers.setMain(dispatcher = main)

        val probes = File(
            System.getProperty(PROBES_PROPERTY)?.takeIf { it.isNotBlank() } ?: DEFAULT_PROBES
        )
            .readText()
            .split(Regex(pattern = "(?m)^---\\s*$"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // One conversation at a time: side by side the 12B took as long on a GPU its prompts already fill (777 s for
        // the held-out 20, serial about 720 s) and wrote 13 of 20 differently, as batches round otherwise (2026-12-11).
        val slots = Semaphore(permits = 1)

        val written = coroutineScope {
            probes
                .mapIndexed { index, probe ->
                    async {
                        slots.withPermit { conversationOf(index = index, probe = probe) }
                    }
                }
                .awaitAll()
        }

        val report = StringBuilder("# Chat probe (${size.id})\n")
        written.forEach { report.append(it) }

        File("build/reports/chat-probe-${size.id}.md").run {
            parentFile.mkdirs()
            writeText(text = report.toString())
        }
    }

    // One conversation of the probe file played on its own copy of the vault, as the report writes it.
    private suspend fun conversationOf(index: Int, probe: String): String {
        val report = StringBuilder()
        val calls = java.util.Collections.synchronizedList(mutableListOf<String>())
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

        val chat = chatOf(vault = vault, earlier = earlier, calling = callingOf(calls = calls))

        val started = System.currentTimeMillis()
        val start = System.nanoTime()

        lines.filterNot { it.startsWith(HISTORY) }.forEach { line ->
            play(chat = chat, line = line)
        }

        val seconds = (System.nanoTime() - start) / NANOS_PER_SECOND

        chat.second.onIntent(intent = ChatIntent.OnCopyChat)
        awaitIdle(chat = chat.second)

        report.append("\n\n<!-- probe ${index + 1}, $seconds s -->\n")
        report.append(chat.third.copied.lastOrNull().orEmpty())
        report.append("\n<!-- ${ProbeMemory.of(chat = chat.second)} -->")
        calls.toList().forEach { report.append("\n<!-- call: $it -->") }
        report.append(CommittedVault.writtenSince(vault = vault, started = started))

        // The audit compares with the committed Sample Vault: a vault of one's own has nothing to compare with.
        if (CommittedVault.own() == null) report.append("\n<!-- audit: ${VaultAudit.of(vault = vault)} -->")

        vault.deleteRecursively()
        return report.toString()
    }

    private suspend fun play(chat: Triple<File, ChatViewModel, FakeTextClipboard>, line: String) {
        val viewModel = chat.second

        when {
            line.startsWith(OPEN) -> viewModel.onIntent(
                intent = ChatIntent.OnActiveNoteChange(
                    path = RelativePath(value = line.removePrefix(OPEN).trim())
                )
            )

            line == CONFIRM ->
                viewModel
                    .state
                    .value
                    .entries
                    .lastOrNull()
                    ?.let { viewModel.onIntent(intent = ChatIntent.OnActionConfirm(id = it.id)) }

            else -> {
                // A backslash and an n written in a line are a line break: a pasted message of several lines.
                viewModel.onIntent(intent = ChatIntent.OnQuestionChange(text = line.replace("\\n", "\n")))
                viewModel.onIntent(intent = ChatIntent.OnSend)
            }
        }

        awaitIdle(chat = viewModel)

        // As the app's index, the vault read again after each message: a note just written can be the next one's, and a
        // memory is kept with no card to confirm (practice 26, 2026-12-16: the next message ran without it).
        val notes = notesOf(
            vault = chat.first,
            scanner = OkioNoteScanner(fileSystem, dispatchers)
        )

        viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = notes))
        awaitIdle(chat = viewModel)
    }

    private suspend fun awaitIdle(chat: ChatViewModel) {
        delay(timeMillis = SETTLE_MILLIS)
        while (chat.state.value.isAnswering) delay(timeMillis = SETTLE_MILLIS)
        delay(timeMillis = SETTLE_MILLIS)
    }

    private suspend fun chatOf(
        vault: File,
        earlier: Int,
        calling: LlmEngine
    ): Triple<File, ChatViewModel, FakeTextClipboard> {
        val store = OkioNoteContentStore(fileSystem, dispatchers, NioNoteFileAttributes())
        val scanner = OkioNoteScanner(fileSystem, dispatchers)
        val texts = DocumentAwareContentStore(store, TikaDocumentReader(dispatchers = dispatchers))
        val cache = NoteTextCache(contentStore = texts)

        val notes = notesOf(vault = vault, scanner = scanner)

        val indexFolder = Files.createTempDirectory("notekea-probe-index").toString()
        val index = LuceneVectorIndex(indexFolder, dispatchers)
        val sections = NoteSections(outlineFinder = OutlineFinder())

        IndexVaultUseCase(
            planIndex = PlanIndexUseCase(),
            chunkNote = ChunkNoteUseCase(noteSections = sections),
            noteContentStore = texts,
            textEmbedder = embedder,
            vectorIndex = index,
            indexStateStore = FakeIndexStateStore()
        )(
            vaultPath = vault.path,
            notes = notes.map { it.file }
        ).last()

        val clipboard = FakeTextClipboard()

        val viewModel = viewModelOf(
            vault = vault,
            runner = ProbeRunner.of(
                store = store,
                scanner = scanner,
                cache = cache,
                engine = engine,
                fileSystem = fileSystem,
                dispatchers = dispatchers
            ),
            answer = PassageSearch(embedder, index, cache, engine),
            cache = cache,
            // The app's study cards, as the chat makes them: without them every request of cards ended NoCards.
            cards = CardsForChat(
                makeCards = MakeCardsUseCase(
                    llmEngine = engine,
                    reader = GhostCardsReader(),
                    noteContentStore = texts,
                    noteSections = sections
                )
            ),
            clipboard = clipboard,
            history = CommittedVault.earlierChat(vault = vault, earlier = earlier),
            calling = calling
        )

        viewModel.onIntent(intent = ChatIntent.OnShown)
        viewModel.onIntent(intent = ChatIntent.OnNotesChange(notes = notes))
        viewModel.onIntent(intent = ChatIntent.OnIndexChange(isReady = true))
        awaitIdle(chat = viewModel)

        return Triple(vault, viewModel, clipboard)
    }

    private fun viewModelOf(
        vault: File,
        runner: VaultActionRunner,
        answer: PassageSearch,
        cache: NoteTextCache,
        cards: CardMaker,
        clipboard: FakeTextClipboard,
        history: FakeChatHistoryStore,
        calling: LlmEngine
    ): ChatViewModel {
        val guide = HelpGuide.of(markdown = File(GUIDE).readText())

        return ChatViewModel(
            vaultPath = vault.path,
            converse = ConverseUseCase(engine, cache),
            answerHelp = AnswerHelpUseCase(
                llmEngine = engine,
                guideSource = { guide }
            ),
            describeVault = DescribeVaultUseCase(llmEngine = engine, noteTextCache = cache),
            conventions = PreviewPlatformConventions.linux,
            compactChat = CompactChatUseCase(llmEngine = engine),
            actionRunner = runner,
            localCalendar = JvmLocalCalendar(),
            clock = Clock.System,
            historyStore = history,
            clipboard = clipboard,
            llmEngine = engine,
            sources = ChatSources(
                answerFromPages = AnswerFromPagesUseCase(llmEngine = engine),
                sourceSites = null
            ),
            loop = ChatLoop(
                runTurn = loopOf(
                    runner = runner,
                    answer = answer,
                    cache = cache,
                    cards = cards,
                    calling = calling
                ),
                preferencesStore = FakeAppPreferencesStore()
            )
        )
    }

    // The loop as the app builds it, offline unless -PchatWeb=live, its calls kept by [calling].
    private fun loopOf(
        runner: VaultActionRunner,
        answer: PassageSearch,
        cache: NoteTextCache,
        cards: CardMaker,
        calling: LlmEngine
    ): RunTurnUseCase {
        val vaultGuide = VaultGuide(noteTextCache = cache)

        val pages = pagePassagesOf(engine = calling, embedder = embedder)

        // The web the web's evaluation reads, its pages kept in -PwebPages: research is probed as a person sees it.
        val web = WebEvalTools(engine = calling, embedder = embedder, dispatchers = dispatchers)
            .takeIf {
                System.getProperty("notekea.chat.web") == "live"
            }

        val tools = LoopTools(
            llmEngine = calling,
            passageSearch = answer,
            noteTextCache = cache,
            actionRunner = runner,
            pageReader = web?.clips ?: PageReader { Outcome.Failure(error = PageProblem.OFFLINE) },
            pagePassages = pages,
            linkFinder = JetBrainsMarkdownLinkFinder(),
            webSearch = web?.search ?: WebSearchProvider { _, _ ->
                Outcome.Failure(error = WebSearchProblem.OFFLINE)
            }
        )

        return RunTurnUseCase(
            llmEngine = calling,
            toolsets = tools.toolsets(),
            vaultGuide = vaultGuide,
            proposal = ProposalCheck(
                checkPlan = CheckPlanUseCase(),
                composeNotes = ComposeNotesUseCase(
                    llmEngine = engine,
                    noteTextCache = cache,
                    notesReader = GhostTextNotesReader(),
                    cardMaker = cards,
                    chartMaker = probeCharts(fileSystem = fileSystem, dispatchers = dispatchers)
                )
            ),
            clock = Clock.System,
            modelJson = GhostModelJson(),
            frames = TurnFrames(
                framer = TaskFramer(llmEngine = calling, modelJson = GhostModelJson()),
                passageSearch = answer,
                vaultGuide = vaultGuide
            )
        )
    }

    private suspend fun notesOf(vault: File, scanner: OkioNoteScanner): List<NoteEntry> {
        val listing = (scanner.scan(vaultPath = vault.path) as Outcome.Success).value
        val reader = OkioNoteMetadataReader(fileSystem, dispatchers, GhostFrontmatterParser())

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
