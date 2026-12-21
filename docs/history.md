# History — how Notekea got here

What `docs/HANDOFF.md` said about each milestone while it was the current work, kept here when it stopped being so.
For where the work stands now, read the handoff.

## Milestones, M0 to M4

- **M0 — Foundation:** ✅
- **M1 — Vault and editor:** ✅ 18 of 18 items. Its QA run (`qa/runs/M1.md`) closed on 2026-11-01 with the macOS run
  of `m1-rc1`, as the developer decided: the Windows tester is not available until M2, and Linux was not run.
- **M2 — Indexing, links and related notes:** ✅ 13 of 13 items. 2.12 Color themes is done (#107), 2.1 Markdown
  chunking (#108), 2.2 Embedding engine (#109), 2.3 Hybrid index (#110), 2.4 Related notes panel (#111) and **2.5
  Backlinks** (#112) are done; Workspace Blue is the default theme (#113). `notes` was split into features (#118), and
  **2.6 Hybrid search** (#120), the eight hand-tuned themes (#123, the six beside Workspace Blue replaced by PR E's on 2026-12-04) and **2.7 Graph view** (#122) are done. **2.10
  Vault queries** (#124) are done. **2.11 Vault tasks** (#125, a grouped list, as Reminders) is done; on
  branch `feature/tasks-view-cards` (from `feature/one-editing-mode`, to open as its own pull request after that
  one) its groups are cards, the design the developer chose on 2026-11-10 (`TaskCards.kt`: each piece of a card is
  one item of the lazy list). **2.8 Retrieval
  evaluation set** (#126) is done: recall@5 measures 0.94 and 0.90 against baselines of 0.92 and 0.86. **2.13 Packaged
  check** (#127) is done: the nightly installs and starts the app on the three systems. **2.9 M2 performance pass**
  (#128) is done: the app moved to `net.ladenthin:llama`, because java-llama.cpp 4.2.0 leaked each model it loaded;
  measures in `docs/performance.md`, Linux only.
- **M3 — Chat with citations:** started. **3.0 Parallel inference spike** (#129) is done
  (`docs/spikes/2026-11-07-llm-parallel.md`, Linux only): Qwen3.5 2B, 4B and 9B as Small, Medium and Large,
  bge-reranker-v2-m3, Vulkan or Metal for the GPU, no mmap on the CPU, slots 1 / 2 / 4 by memory. Preliminary until
  3.4. The **answer quality spike** (`docs/spikes/2026-11-08-answer-quality.md`) (#130) is done: answering in one call
  beats the extraction pipeline on every model; Small is right 53 % and wrong 13 %, Medium right 71 % and wrong 3 %;
  the reranker gate moves from −5 to −8; parallel calls and judges did not improve Small, and voting over 3 drafts
  helped only Medium (3.6's starting point). A **model tournament** on 504 questions
  (`docs/spikes/2026-11-08-model-tournament.md`) kept Qwen3.5 2B, 4B and 9B against five other open models. On 8 GB,
  Small answers with its sources first and a line asking to check them (decided 2026-11-08, in 3.3). **3.1 Model
  manager** (#132) is done: Settings → AI model downloads the recommended size and the reranker from pinned Hugging
  Face commits, checked by SHA-256, into the app data's `models` folder (`app.notekea.ai`).
  **3.2 to 3.9 in one pull request** (decided with the developer on 2026-11-10), on `feature/m3-chat` from `main`,
  one commit or more per item, in this order: 3.2 Chat engine, 3.4 Answer evaluation, 3.3 Chat panel, 3.5 Answer
  pipeline, 3.6 Deep answer, 3.8 Questions in plain words, 3.9 Actions from chat, 3.7 M3 performance pass. The
  developer took every decision up front so the work runs without stopping; a smoke list and the pull request come at
  the end, after `./gradlew check koverVerify` and a code review. Decisions:
  - **Chat panel: design A, conversation:** the question on the right, the answer on the left with citation chips
    `[1]`, its sources listed under it; the scope above the messages, Deep answer beside the send button. With the
    Small model the sources come first, as decided on 2026-11-08.
  - **3.9: every action of the roadmap but clipping a web page**, which waits for 4.4: read and find, the app's
    actions (Edit and Preview are gone: the chat turns Source on and off), writing, organizing (rename, move, trash,
    up to 50 notes), one confirmation card for the plan and one undo.
  - **A step that does not beat the baseline is dropped:** each step of 3.5 and Deep answer (3.6) is measured with
    the 3.4 set against the single call of 3.2; what does not help is not shipped (no dead code), the numbers go
    into the spike's document and the roadmap item says why. Deep answer is offered only for the sizes it helps, and
    not at all if it helps none.
  - **Memory:** if chatting with the Small model cannot get under 2.5 GB, 3.7 records how close it got in
    `docs/performance.md` and the gap goes to 5.4; the pull request is not held for it.
  - **Models and measures:** the files already downloaded for the tournament (`~/.cache/notekea-spike/models`:
    Qwen3.5 2B, 4B and 9B Q4_K_M and bge-reranker-v2-m3), on this Linux machine (RTX 5060 Ti 16 GB, and CPU only);
    no new downloads. Windows and macOS are measured in the release run. Evaluation runs by hand, never in CI.
  - **Asked by the developer the same day:** the actions must be useful, not only correct: the chat can make a note
    from other notes (a summary of a folder, of a tag, of the notes it found), and what it writes follows what was
    asked for: summing up 30 notes gives a longer summary than summing up 3, but never an enormous one (a length
    that grows with the sources, with a ceiling). The chat panel must feel alive, with motion and colour (the answer
    streaming in, the step line, the citation chips, the action card), within the design system and reduced motion.
    The actions must work perfectly: they are exercised for hours if needed, on the vaults of `smoke-data`, before
    the pull request, and every bug found gets its test. A code review closes the work.
    Added by the developer on 2026-11-10: a long pasted text can become a structure of notes (`notes_from_text`): a
    folder, up to about 15 notes that rewrite its parts (never pasted, nothing invented), an index note linking them,
    tags or properties where the text suggests them, all on the confirm card and undone at once; a text longer than
    the context is read in sections, and one too long says so instead of being cut.
    Also from the developer (2026-11-10): notes the chat writes use everything the formatting toolbar offers
    (headings, bold, italic, lists, numbered lists, tasks, quotes, callouts, tables, links, tags) where the content
    calls for it (`WritePrompt.FORMATTING`). The WhatsApp-like chat (question bubble right in the theme's color,
    answer bubble left in its accent, numbers centred in the chips) was approved.
  - **Progress:** 3.2 is done: `LlmEngine` (`core.llm`, so the chat, the queries and the actions share it) on
    java-llama.cpp (`LlamaLlmEngine`, `ai.data`), the Vulkan natives next to the CPU ones on Windows and Linux (the
    embedding model stays on the CPU, so the index keeps its vectors), and `AnswerFromNotesUseCase` (`chat.domain`):
    20 passages from the index, reranked, the gate at −8, one call over the best 5, citations checked and numbered
    again. Tests on the real model run by hand: `./gradlew :app:chatModelTest -PchatModels=<folder>` (5 tests, about
    10 s on the GPU). Not yet: the history of a conversation (each question is answered alone).
    3.4 is done: `smoke-data/eval/answers.json` (the 504 questions of the tournament) and
    `AnswerEvalChatModelTest`, run by hand per size, which grades the app's own answers strictly
    (`docs/answer-quality.md`): Small 80 %, Medium 89 %, Large 85 % right; the sample vaults are read as committed
    (`EvalVault`), so local edits to `smoke-data` change no number.
    3.3 is done: the chat panel (`chat.presentation`, design A · Conversation) in the side panel's Chat mode, one
    `ChatViewModel` per vault: the question on the right, the step line, the answer streamed with a caret and inline
    citation chips (`NotekeaCitationChip`, tooltip with the passage, click reveals it), Sources under it (above it
    for Small, with a line to check them), the scopes (Whole vault, This note, This folder), `Mod+L`, Stop (`Esc`),
    retry, the history per vault (`FileChatHistoryStore`, JSON in the app data's `chat` folder, last 100 turns) with
    Clear history, the notices without a model or memory ("Choose a model" opens Settings at AI model, the new
    `WindowDialog.AI_MODEL`), and the model's download in the status bar (`ModelDownloadStatus`).
    3.5 is measured and nothing is built: none of its steps beats 3.2's single call (`docs/answer-quality.md`, 3.5).
    3.6 Deep answer: three drafts at temperature 0.7 and a vote (`DraftVote`, the draft the others agree with; not
    found when most say so); Medium 91 % against 89 %, traps 94 against 91 %, so it is offered for Medium
    (`LlamaLlmEngine.DEEP_ANSWER_SIZES`); Small and Large are measured next. The panel shows the toggle only then.
    3.8 and 3.9 share one planner (`PlanRequestUseCase`, JSON grammar, `ActionPrompt`): a request becomes up to five
    steps of `ActionKind`; `CheckPlanUseCase` resolves names against the vault, `ComposeNotesUseCase` writes the text
    first (`WritePrompt`, length 120 + 20 words per note, at most 600; `TextNotesPrompt` for a pasted text), the card
    confirms, and the shell's `VaultActionRunner` (`shell.data`, composing the features' use cases) does it with a
    journal for Undo. Notes by their properties go through the query feature's `TranslateQueryUseCase`, also behind
    the Query tab's "Describe what you want". Evaluated by `ActionEvalChatModelTest` over `smoke-data/eval/actions.json`.
    Plans: Small 73 %, Medium 94 %, Large 91 % of 106 requests. `ActionRunChatModelTest` runs 13 requests end to end
    on a copy of the Sample Vault with the real model (files checked, Undo leaves it as it was): all pass on Medium.
    3.7: the CPU setup names no GPU device (it kept Vulkan and 1.9 GB with no layer on it); Small on the CPU peaks at
    3.3 GB, over 5.4's 2.5 GB, recorded in `docs/performance.md` as decided. The code review's nine findings are fixed.
    Not built: rewriting a note as a difference (3.9), web clips (4.4). All of 3.2–3.9 is one pull request.
    After the first smoke run (2026-11-11): design B for the chat (quiet question bubble, the answer beside the
    assistant's mark, sources as pills), replies in the question's language (`ReplyLanguage`, `replyString`, the
    `_es` strings), the chat's last four exchanges given to the planner so follow-ups stand alone, a `chat` step for
    greetings and opinions (`ConverseUseCase`), and a second try when nothing is found (`AgentAnswerUseCase`, the light
    agent; Medium 90 against 89 % right, traps 88 against 91 %). CrashBuddy shows the Swing notice only when the
    Compose one could not show. Running the app from the build folder while it is rebuilt fails with
    NoClassDefFoundError: rebuild only with the app closed.

## M4 and M4b, done on `feature/m4-sync-sources` (one pull request, awaiting review)

Where it stands (2026-11-11): 4.1–4.8 built, with the chat's help guide and the developer's chat smoke fixes.

- **Measured:** plans Medium 95 % / Small 73 % (126 requests); clips 20 of 20 pages, 91 % of sentences backed; agent
  mode Medium 83 %, Large 70 %, Small 10 %; Medium and Large offer it (`docs/answer-quality.md`). Sync under a second,
  large documents ready in 4.6 s (`docs/performance.md`).
- **Auto-Test:** 4.2-01/02, 4.4-01, 4.5-01, 4.6-01, 4.7-01, 4.7-03, 4.7-05 and 4.7-06 automated; 4.2-03, 4.4-02,
  4.5-02, 4.6-02, 4.7-02 and 4.7-04 manual (`MVP_SMOKE_TEST.md`).
- **Decided 2026-11-11:** agent mode on Medium and Large (Large at 70 %), and the chat's modes Auto, Fast, Deep
  thinking and Agent in a menu at the field's bottom right. **For the developer to decide:** Web clip moved from
  the editor's More menu to the start actions (and the chat); Tika's ~38 MB in the installers; HTTPS tokens only.
- **CI (all three systems green on fddd9e98):** it found two Windows/macOS-only bugs, both fixed with tests. Git for
  Windows' core.autocrlf rewrote pulled notes' line ends, and PDFBox scanned every system font on its first
  non-embedded font, slowing the Playground Vault's opening until Auto-Test cases timed out; it now uses its own fonts.
- **Known:** a test JVM that ran two model cases sometimes aborts at exit (native teardown), with every case passed.
- **Docs sections (added 2026-11-11, the developer's request):** clipping a page that links pages under its own path
  asks first, in the dialog and the chat: only it, or it and those (at most 30), into a folder with the page as their
  index. Tried on the Traceloop docs; 4.4-03 is the manual case.
- **Chat probe (2026-11-11, overnight):** six rounds of 62 conversations in English, Spanish and French against
  Medium (`ChatProbeChatModelTest`, `docs/answer-quality.md`): replies in the person's language, follow-ups,
  honest refusals, the memory ring with compaction, answers from properties and tables, and no claimed changes.
  Action eval 97 %. Eight rounds on Medium, two on Large; the chat also compacts itself after half an hour idle.
  4.7-05 and 4.7-06 automated and passing on the real app with Medium. Compared turn by turn with Claude's own
  answers to the same probe: every factual answer matches on both sizes (`docs/answer-quality.md`). Open: the Sample Vault's Reading list and
  `finished` properties disagree.

Decided before the work started:

One pull request for 4.1–4.8, branch `feature/m4-sync-sources`, decided with the developer on 2026-11-11, with
these choices taken before the work started:

- **Sync:** JGit, HTTPS token only (in the OS keychain through java-keyring), no SSH keys. Tests use local bare
  repositories (`file://`) only; the developer tries GitHub in the smoke.
- **Documents:** Apache Tika for every format. A citation, or opening the file, shows the document in a read-only tab
  at the cited passage, highlighted, the whole document readable: PDFs as real pages rendered with PDFBox at the
  cited page; Word, EPUB and text as extracted text with headings; Excel as one table per sheet; PowerPoint as each
  slide's text. Every one has "Open in the system's app".
- **Agent mode:** all of 4.7: at most 30 steps and 10 minutes, the plan on one card at the end, about 30 tasks in the
  evaluation, offered only for the sizes that pass.
- **Libraries approved:** JGit, Apache Tika with PDFBox, Readability4J (web clips) and java-keyring; each goes in
  `LIBRARIES.md` with its size.
- **Chat help (added):** "how do I…" and "what can you do" are answered from a guide built into the app, with the
  system's real shortcuts, never by creating a note; when the chat can do it, the answer has a button that opens the
  usual card. The guide is for the chat only (no Help page).
- **Chat fixes from the developer's smoke (added):** "what is in my notes" answers from an overview of the vault, not
  from a few passages; "in Spanish" says the last answer again in Spanish instead of searching; a question about how
  to do something or a complaint never creates a note; asking the same question again answers it again.
- **Ghost (added):** the readers of the model's JSON catch only Ghost Serializer's parse error, so a programming
  error is not taken for a bad reply.
- **Not in it:** web search (dropped by the developer for now).

## Videos and M5 on `feature/videos` (#142): the rounds that are no longer the current work

Moved from the handoff on 2026-11-14. The round of that day (the chat's work stands on what it read, the tree's drag
and Duplicate, a new note's properties) is the current work and is in `docs/HANDOFF.md`.

### The smoke of 2026-11-13: the chat and the web clips

- **Chat:** answers are drawn as Markdown (`AnswerMarkdown`, `NotekeaMarkdown(isCompact, inlineContent)`; citations
  stay chips, drawn inline through `InlineLinks`), the steps are a list of tasks with checks (`ChatTasks`,
  `ChatEntry.passed`), and the list follows the text by what it measures (`FollowNewest`: Markdown is laid out a
  moment after its text changes). The prompts ask for a shaped reply (`ReplyFormat.MARKDOWN`).
- **Web clips:** a probe of fifteen real sites drove the fixes. The article is Markdown blocks (`HtmlMarkdown`,
  `HtmlInline`, `HtmlTable`) cleaned of the site's chrome (`ArticleBlocks`, the extractor's `CHROME`); the section
  search takes links from `<a>` only, walks `..`, drops a wiki's namespaces, and offers no section for a page with
  hundreds of pages beside it in a site's first folder (`SectionLinks.mostBeside`). Notes clipped before read as
  changed at their next update and are rewritten once in the new shape.
- **Also:** the welcome waits for the vault's first scan (`OnboardingGate`, `WindowLoading`), and the YouTube
  player hides under anything drawn over the window (`WindowCovers`, told by each overlay with `CoversWindow()`).
- **A page's links (chat):** four rows (`ChatSectionQuestion`, `NotekeaOptionRow`), a deep choice counted first
  (`WebPageClipper.counted`, `ClipWords.COUNT_FIRST`, `SectionRequest`), the scan kept for the clip
  (`ClipsForChat.scan`), the whole documentation up to 1,000 pages (`SectionLinks.FULL_DEPTH`), no model summary
  past 40 pages. `SectionLinks.isIndex` suggests going deeper.
- **Agent answers:** written apart from the moves, from what they found only (`AgentFinalAnswer`): asked for
  Markdown inside the move's own summary, the model made up an answer (Auto-Test 3.3-05).
- **Follow-ups:** `FollowUps`, `ChatFollowUps`, under the last answer.
- **Not found, look in the site:** `ChatSiteSearch` (`ChatEntry.sites`, `sitePages`, `pickedPages`), the port
  `SourceSites` with `SourceSitesForChat`, `WebSourceSearch` in clips (pages not clipped yet, ranked with the
  embedding model, clipped into their section by `UpdatedSection.add`), and `AnswerFromPagesUseCase`, which answers
  from the pages just clipped since the index has not read them yet.
- **Study cards of a subject:** `CardsNamed` makes a request for cards a card step for each note it is about (five
  at most); `ActOnRequestUseCase.composed` leaves out a note that backs none. Agent mode makes no cards.
- **A move cut short:** `AgentTaskUseCase.readMove` asks again with `AgentTaskPrompt.CUT_SHORT` and more room, then
  ends on what it found (`unread`).
- **Fixed since from the code review of 2026-11-13** (each with its test):
  - **Chat:** an action never writes or moves outside the vault (`RelativePath.isInside`); a plan that throws is
    taken back (`VaultActionRunner.takenBack`); Undo says when it cannot, and leaves a note the person changed;
    Clear history cancels a compaction; a button of an older turn starts no second turn; `AnswerPrompt.SAYS_NONE`
    keeps "No hay azúcar… [1]." an answer; a question of a page's links is not kept in the history.
  - **Editor:** Locate stays in its own text; one compression at a time; FFmpeg's exit code and install lock.
  - **Settings and design:** Files reads the vault again when shown; date samples with a day over 12; the theme
    sets `surfaceContainer*`, `secondary*` and `scrim`; darker light warning and success; focus rings of the switch
    and the pop-up button.
  - **Tree:** a case-only rename leaves no ghost; an unclosed `---` keeps the note's tags; a line is read up to
    1 MB; the watcher logs when it stops; the welcome ignores clicks while a vault opens.
  - **Sync:** the status never stays at Syncing; a merge that fails goes back clean; an older conflict's copy is
    set aside (`FreeFile`); errors hide a token; fetch and push time out; a new file over 100 MB is left out
    (`LargeFiles`).
  - **Core, shell, others:** links encode `#`, parentheses and `%`; Windows device names refused; Obsidian's
    settings written atomically; the cache database kept unless it is broken; preference saves in order; the chat
    forgets a closed note; the side panel waits for its restore; three PDFs stay open; a deck's tag in any form;
    a page deleted from a section stays deleted; reserved address ranges refused; the hardware probed once; a
    selection of no case refused; releases test before packaging.
- **Fixed in the last round:** empty folders in Settings › Files (`AttachmentStore.folders`); a copy that fails
  leaves no file; two Notekeas merge what each changed into settings.properties; a comment after a YAML value
  (`YamlValues.withoutComment`); a token written in a remote's address goes to the keychain (`RemoteAddress`); a
  tree read before a rename (`TreeRenaming.withPending`); a poster is kept once made; pictures are decoded no wider
  than drawn (`decodedImage(maxWidth)`); the YouTube player joins the window by its title and hands the keyboard
  back (`MacWebView.contentView`, `yieldKeyboard`); CI counts a deleted document as code; the chat's web sources
  resolve from the real modules (`DesktopModulesTest`).
- **Left open on purpose** (none loses a note):
  - **Sync:** a repository left MERGING or REBASING by a crash is not repaired by itself: the only repair is a hard
    reset, which would discard what the person wrote since. It needs a decision, and a dialog.
  - **Editor:** a broken embed lists the vault again when the text changes. That listing is what finds a file
    added outside Notekea (`EditorAttachmentsTest`); a throttle needs the vault's watcher to tell the editor.
  - **YouTube:** the page's own full screen is not followed, and the window match was not seen on screen.
  - **Tree:** the note cache of a vault removed from the recents stays in the database (vault and tree are two
    features; it needs a port in the shell).
  - **Core:** `NoteTextCache` is one per consumer and unbounded; the three `HttpClient`s live as long as the app.
  - **Tests and CI:** `expectNoText` passes at once by design (`expectTextStaysAway` waits); milestone builds are
    versioned 1.M.K, above 1.0.0, which the first release will not install over; Koin's own `verify()` is not
    used (it needs koin-test).


## The chat's memory between conversations (2026-11-15): designed

- **The handoff said, once built:** "Next: step 1 (the memory read), measured, then step 2."
- **What happened:** steps 2 to 6 were written while step 1 was measured, as the measurement holds Gradle for an
  hour or more. The 9B's run then compiled their unfinished code and stopped.

- The loop's design had said "memory between chats is left for later: what it may keep, and how the person sees and
  deletes it, needs its own decision". On 2026-11-15 the developer asked why the agent does not learn the person;
  the decision was written as `docs/agent-memory.md`, a note of the vault written only with approval, before any
  code.
- **The handoff's first version said:** a design not yet reviewed, in four steps, with four decisions open: a note
  of its own, on by default, the model proposing lines, and the headings' language.
- **The developer's review the same day changed four things:**
  - The place became `Notekea/Memory.md`, and the instructions moved beside it.
  - Every other recommendation was accepted.
  - They asked for three more things, which became the second version: the person's region, setup without
    Markdown, and protection against false memories.
  - The web search was designed on top of the memory (`docs/agent-web.md`), in one pull request with it, the memory
    first.

## One agent loop, step 5 (2026-11-14): the held-out tasks

- The handoff said until then: "half may be used to tune if the loop falls short". It fell two short of today's
  agent on the Sample Vault's held-out tasks (51 to 53 of 70); tuned on the odd half only, it reached 53, the unseen
  even half rising from 25 to 28. A loop fault came out on the way: a change refused the same way was asked again
  until the steps ran out.

## One agent loop, step 5 (2026-11-14): the loop measured

- The handoff said until then: "Next: step 5 (`RunTurnUseCase`, the router, the toolsets, the changing tools)".
  The first measure of the loop gave 6 of 21; nine rounds of measure and fix, each in `docs/agent-loop.md`,
  brought it to 20 of 21 and 29 of 30. Step 0's limit of ten tools a set was lifted by the developer on seeing
  that missing tools cost more than more tools; the marks of 19 and more than 27 were theirs too.

## One agent loop, step 4 (2026-11-14): the tools, before the loop

- The handoff said until then: "Next: step 4 (the reading and working tools, skills, the vault's instructions)".
  Built as classes with their tests and left uncalled: today's agent names its moves in a hand-written prompt and
  a flat schema, and giving it eleven more would have gone against step 0's measure (ten tools at most, a grammar
  per tool). The setting for where the vault's instructions and skills live was left for step 5, with what reads
  them; until then `Notekea.md` and `Skills/`.
- On 2026-11-15 the developer moved the instructions into a folder of Notekea's own: `Notekea/Notekea.md`, where
  the chat's memory is designed to go too (`Notekea/Memory.md`). `Skills/` stayed where it was.

## One agent loop, step 3 (2026-11-14): the conversation in the domain

- The handoff said until then: "Next: step 3 (`Conversation` in the domain, persisted)". Before it the history
  kept, for each turn, the question, the answer and its sources (`ChatTurn`, file version 1); what the chat did
  (its moves, its card) lived in the screen's `ChatEntry` while the chat was open, and the model's memory of it
  was built in the view model (`ChatMemory`, `WorkRecord`, both removed). A request cancelled, undone or refused
  was not kept at all (`ChatEntry.isKept`), and a reloaded request said "Done in this vault" whatever it had done.
- Decided while building it: the turn under way stays in `ChatEntry` and is turned into the conversation when it
  is kept, since today's three paths (planner, question agent, task agent) each write the entry their own way and
  all go in step 6; the loop of step 5 writes the conversation itself.

## One agent loop, step 2 (2026-11-14): tokens in place of characters

- The handoff said until then: "Next: step 2 (tokens counted, `ModelProfile`, `ContextBudget`)". Done the same
  day: the shared context with admission by tokens in the engine, `countTokens`, `ModelProfile` and
  `ContextBudget`, used by the agent (which kept the last 9,000 characters of what it found) and by `NotesWriter`
  (which assumed 4,096 tokens and three characters a token). `ContextBudget` first held what it had dropped in a
  `var`; the architecture test refuses mutable state in the domain, so a fit returns it (`FittedContext`) and the
  turn hands it to the next fit. Gate: 27 of 30 and 7 of 21, unchanged.

## One agent loop on `feature/one-agent-loop`: what the handoff said of step 0 as it went

- **2026-11-14, night (after the first experiment):** the first experiment is done and written in
  `docs/agent-loop.md` ("Step 0, what was measured"): one slot of 16,384 tokens costs the memory of today's four of
  4,096 and reads a 27,000-character document right. Next, in this order: the shared context
  (`setKvUnified(true)`) against fewer slots; the model's own tool-calling format against our JSON; a grammar per
  tool against the flat schema; how many tools the model chooses well among; Koog's current documentation against a
  loop of our own; then the fixtures and the wider agent evaluation.
- **2026-11-14, after the shared context:** two experiments done (a slot of 16,384 tokens; four slots over one
  shared context, with the engine to admit calls by their tokens). Next: the model's own tool-calling format
  against our JSON; a grammar per tool against the flat schema; how many tools the model chooses well among;
  Koog's documentation against a loop of our own; then the fixtures and the wider agent evaluation.
- **2026-11-14, step 0 under way:** the handoff listed the five experiments' results as they came (the context, the
  format of a tool call, how many tools, Koog) and the fixtures; all of it is in `docs/agent-loop.md`, "Step 0,
  what was measured".
- **2026-11-15, step 6a measured on the three models:** the handoff said 6a was done and measured (the router 111
  of 120; the loop 28, 17, 53 and 63 against today's 27, 7, 53 and 31), with the 9B no better than the 4B and the 2B
  far below, and that the failed tasks were being measured again with every call in the report.
- **2026-11-15, the failures read call by call:** the handoff said the failed tasks of the three models were run
  again with every call in the report, and their kinds of failure and seven fixes written in `docs/agent-loop.md`.
- **2026-11-15, four fixes of the failures:** the handoff said items 1, 2, 5 and 6 of "Why the loop fails" were
  done and being measured on the three models.
- **2026-11-15, the four fixes measured:** the handoff said the 4B made 158 of 201 (was 161), the 9B 159 (was
  149) and the 2B 78 (was 69), the table in `docs/agent-loop.md`.
- **2026-11-15, the verifier's first checks:** the handoff said items 3 and 4 of "Why the loop fails" were done
  and being measured on the three models.
- **2026-11-15, the verifier measured:** the handoff said the 4B made 165 of 201 (was 158), the 9B 166 (was 159)
  and the 2B 81 (was 78); wrong endings fell, wrong note sets barely moved.
- **2026-11-15, the verifier on unseen tasks, and the 2B kept off the loop:** the handoff said 24 new tasks gave
  the 4B 19 → 21 and the 9B 16 → 19, and the small model keeps today's agent with the loop on.
- **2026-11-15, the branch's code review:** the handoff said Next was a code review; it found ten things, six fixed
  with a test each (the sync repair, the sums, accented names, the last step's question).
- **2026-11-16, the memory measured with steps 1 to 6:** the handoff said the 9B made 166 of 201 on step 1 (the
  same as before), and with every step the 4B 159 and the 9B 164; the changes read task by task were the runs'
  noise, and one question offering one note twice was fixed.
- **2026-11-16, the web's 50 tasks:** the handoff said the web's recorded evaluation was not done; the developer
  asked instead for 50 tasks on the real web on the three models, graded by hand, and a shortened address was fixed.
- **2026-11-16, the web graded and its failures fixed:** graded by hand the 9B and the 4B made 25 of 50 and the 2B
  9; research and deep notes had no web in the writing work, approved pages went unread and a person's phone was
  searched online, and each was fixed with a test (`docs/agent-web.md`); a role-play on the 9B found a correction
  to a proposal not yet made cannot be followed, as the history keeps only its summary.
- **2026-11-16, the web measured again after its fixes:** graded side by side by one standard, the 9B went from
  24½ to 29½ of 50 and the 4B stayed at 25; the 201 tasks did not change (164, 159).
- **2026-11-16, a memory of the turn's steps planned:** the developer asked for what each step finds to be kept
  outside the model's context and handed back in parts; written as Post-MVP 15 in `ROADMAP.md`, to be measured
  after the web's third measurement. Cloudflare's Code Mode was looked at for the same problem and left.
- **2026-11-16, the memory of the turn's steps built:** the developer asked it in this pull request, used by every
  kind of work and not only the web, and for the model to ask back what it needs rather than remember it; built
  with SQLite's full-text search in memory and a `recall` tool (`docs/agent-step-memory.md`).
- **2026-11-17, the loop's fifth and seventh runs:** the handoff said the step memory was "being measured against
  the third run". Folding old results to a line measured worse on both models (9B 203 of 259, was 212; 4B 201, was
  204) and was turned off by default. The fifth run's failures were read one by one with the developer asleep, at
  their word that the 4B "errs where it matters": invented links in nearly every answer, the memory not settling
  "my goals", questions with one option, sources of a new note dropped. Fixed and measured in the seventh run: 4B
  219, 9B 221, no invented link. The seventh's failures were read the same way (wrong sums said with confidence,
  tasks nobody asked for added to a tagging, a question asked for a plural request, the memory winning over the
  task's own words) and fixed for the eighth: 4B 225, 9B 224. Between the two runs 11 tasks of the 4B and 7 of
  the 9B went from right to wrong with no change that touches them, so a few tasks of difference is noise, and
  the measure of reliability is the kind of each failure, not the total. Asked by the developer whether the
  failures could be bugs in the feature and not the model, two were: the tag check of the commit before refused a
  translated tag every time without saying which to use, so the turn looped until it ran out, and an empty proposal
  ended as the model's own summary of a change never made. Both fixed. A per-note check of group changes by the
  model was built, measured worse on both models, and dropped. A bug hunt over the chat, tasks, query views, graph
  and search followed, before measuring again. Ten reviews, one per area, found about 110 defects with the input that
  triggers each; eight agents fixed them by area in one working tree with no build of their own, and the lead built,
  tested and committed. 107 were fixed, four partly.
- **2026-11-17, the word-list checks left for foundations:** the handoff said the loop got about 88 % on its tuned
  tasks and that "the word-list checks do not generalise". A vault written blind had scored 62 % (4B) and 74 % (9B).
  The developer set the rule of no patches and asked for the foundations of `ROADMAP.md` post-MVP 16 instead: the
  task's frame, figures worked out by the app, and a topic read whole. They also asked for nine more blind exams,
  then a pool of 50, to measure against.

## Finished plans and spikes, removed on 2026-12-21

These documents described work that is done. Each one is summed up below; the other documents cite them by the
names of these sections. The full text, with the sections and steps those citations name, is in git:
`git show 072523280:<path>`.

### Ghost and llama spike

`docs/spikes/2026-10-23-ghost-llama.md`. Before M1, it checked the riskiest pieces of the stack on Linux: the
desktop app, Ghost (JSON and YAML through KSP) and java-llama.cpp. Decisions: the Properties view (1.14) patches
the raw frontmatter text and uses Ghost only to read typed values, since Ghost would drop unknown keys and re-quote
strings; the chat engine builds prompts with `applyTemplate`; Windows ARM64 is not supported by java-llama.cpp;
the desktop app runs with `--enable-native-access=ALL-UNNAMED`.

### Embedding models spike

`docs/spikes/2026-11-01-embedding-models.md`. It chose the bundled embedding model (2.2), which has to be
multilingual. The developer chose `granite-embedding-107m-multilingual` Q8_0: the best results, the fastest and the
smallest, Apache 2.0. bge-m3 was no better and an order of magnitude slower and larger. `TokenEstimate` counts one
token per two characters, and at least two per word, so a chunk of at most 400 estimated tokens always fits the
model's 512, whatever the model's tokenizer does.

### Notes feature split spike

`docs/spikes/2026-11-04-notes-feature-split.md`. Before M3, `notes` held 25.7k of the 41.5k lines of `commonMain`.
It was split into features with packages guarded by Konsist, not Gradle modules, because a full compile took 20 s
and modules would not have paid for themselves yet. Done on 2026-11-04 in one pull request.

### LLM parallel spike

`docs/spikes/2026-11-07-llm-parallel.md` (3.0, Linux only). It measured parallel slots, the GPU route, prompt time,
memory, grammars, the reranker and picking actions, and chose the first defaults: Qwen3.5 2B, 4B and 9B as Small,
Medium and Large, and bge-reranker-v2-m3. Slots by memory (1 on 8 GB, 2 on 16 GB, 4 with a GPU); 4,096 tokens a
slot, since the pipeline uses about 2k; no mmap on the CPU; the Vulkan natives beside the CPU ones on Windows and
Linux; a model's size checked against free memory before it loads. Gemma 4 later replaced Qwen (the Gemma plan).

### Answer quality spike

`docs/spikes/2026-11-08-answer-quality.md`. It graded the answers of the 3.0 defaults on 79 questions. Answering in
one call over five reranked chunks, with numbered citations and NOT_FOUND, beat every extraction, filter, vote and
judge tried. The reranker gate moved from −5 to −8, and a low temperature was kept so answers say what the notes
say. Small got one answer in eight wrong, so on 8 GB it shows its sources first (decided with the developer).

### Model tournament spike

`docs/spikes/2026-11-08-model-tournament.md`. Eight open models on 504 questions, after 79 proved too few. Qwen3.5
2B, 4B and 9B stayed the defaults. Grading is strict: the facts, the question's language and no pasted excerpt, so a
model that pastes its chunks does not look good.

### One editing mode spike

`docs/spikes/2026-11-09-one-editing-mode.md`. It checked whether the editor's one text field could hide the
Markdown marks of every line but the cursor's. It holds for the notes people write (50 ms per line change on the
longest real note) and not for a 2,000-line note, where hiding the marks cost 1,380 ms per key against 6 ms in
Edit. It also found that `isBasicTextFieldStyledTextEnabled` made adding styles cost time squared.

### macOS redesign

`docs/macos-redesign.md` (PR #142). The developer approved every pick of the macOS Human Interface Guidelines review
on 2026-11-11: the macOS type scale with Inter, sidebar and chrome color roles, a source list, push buttons, a
unified title bar on macOS, the note's page, the chat as a document, a compact alert and springs without bounce,
plus the menu bar and an optional system accent. The window's close, minimize and maximize buttons stay the
system's own on every platform. The rules that came from it are in `PLATFORM_GUIDELINES.md`.

### Gemma plan

`docs/gemma-plan.md`. On 2026-11-23 the developer chose Gemma 4 QAT as the one model family in place of Qwen3.5.
The plan tuned the loop for it and kept the model's replies on disk (`ReplyCache`) so a round asks the model only
where the code changed (section 7); `scripts/loop-eval/fastset.py` narrows a round to the tasks that can move. It
measured the study cards with a judge in code and the developer's review of 40 cards (section 8). Section 9 took the
blind pool to its targets on 2026-11-29 (`df91a9e7`): E2B 66.97 %, E4B 82.92 %, 12B 90.66 % against 65, 80 and
90 %. It also measured the modes and dropped three drafts and a vote, never better than one draft on Gemma.

### Loop-frame plan

`docs/loop-frame-plan.md` (branch `refactor/loop-frame`, PR #153). The goal of 2026-11-30: a loop easy to
understand and robust. Step 1 split the frame from the search and records its decisions (`FrameSnapshotChatModelTest`)
so `FrameSnapshotTest` replays them in seconds with no model; step 2 added invariants the exams do not cover; then
one explicit pipeline, pruning, names. Section 7 built the web research benchmark with its reliability
(`Reliability`, "Failed for the person"). Where it ends (2026-12-04, `291fc571`): the 12B at 86.24 % on the sealed
chat and 90.21 % on the pool, the web at 75.25 %, with no number moved down by the refactor. The PRs after it
(reliability, cards by folder, suggestions, premium themes) were set there.

### Premium themes

`docs/premium-themes.md` (PR E). Six crafted themes, each in light and dark, replaced the ten beside the default
(then Workspace Blue),
approved by the developer on 2026-12-04. Each takes the mood of a reference app and none of its colors, names or
branding. A theme that is gone gives the default; Forest kept its id. `ThemeColors` gained `onSelection` and
`divider`, and `ColorThemeSchemesTest` checks every pair the app draws for contrast.
