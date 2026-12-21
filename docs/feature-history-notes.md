# Feature code history notes

The stories behind rules in the code of the features other than the chat and the editor: the AI models, cards, charts,
clips, core, documents, graph, query, settings, shell, sync, tree and vault, and the app's own files
(`app/src/*/kotlin/app/notekea/`). They moved out of its comments so these say only what the code does and why
(`GUIDELINES.md` §6: the history goes to `docs/`), as `chat-history-notes.md` and `editor-history-notes.md` do. Grouped
by file, paths relative to the package root; each line keeps the run, review, request or date that led to the rule.

## ModelsAtExit.kt

- The crash report at quit and the code review of 2026-11-13: a chat model still on Metal when the native library's exit
  ran aborted it.

## ai/data/ChatParameters.kt

- One context shared by the slots, and TokenRoom: measured on 2026-11-14 (docs/agent-loop.md, step 0).

## ai/data/JsonFence.kt

- The cards' set of 2026-11-26: none of 172 replies that began with an empty thought was read.

## ai/data/LlamaLlmEngine.kt

- The code review of 2026-11-13: the crash at quit, the native library's exit aborting with a model on Metal; and a
  reply stopped while another waited for the lock never gave its use back.

## ai/data/RerankText.kt

- 2026-12-01: a web page's paragraph of 7,400 tokens went unread by the reranker 65 times in one run of the web exams.

## ai/domain/ChatModel.kt

- 2026-12-10: the 12B with half its layers on the GPU was 1.6 times slower than with all.

## ai/presentation/ModelManagerContent.kt

- The models not measured offered apart: the developer, 2026-12-10.

## cards/domain/CardFormat.kt

- The plugin skipping the line after a comment was read in its parser on 2026-11-26.
- New cards apart by a blank line: 2026-12-07, lines one under another read as one paragraph.
- A fact by its name, however short: suite3 16, batch 17b, 2026-12-12, no card of "servings: 6" was made.

## cards/domain/CardKind.kt

- The kinds of card are the developer's rule of 2026-12-02.

## cards/domain/CardKinds.kt

- Sorting each card in a call of its own: 2026-12-02, choosing a note's lines in one call let through 94 of the 12B's
  300 cards nobody studies.

## cards/domain/CardLimits.kt

- The words of limit, an exception to the rule of no word lists, were chosen by the developer on 2026-11-30.

## cards/domain/CardsPrompt.kt

- The developer's review of 2026-12-02: of forty cards, twelve asked two things at once.

## cards/domain/ChoiceShape.kt

- Dogfood 2026-12-08: "más de 7 años" among three long phrases gave itself away.

## cards/domain/ChoicesPrompt.kt

- Multiple choice cards: the developer's design of 2026-11-13.

## cards/domain/MakeCardsUseCase.kt

- The note's own properties studied by the code's choice: suite3 15 and a fresh batch's 13, 2026-12-13, the model left
  "season: spring" and "status: planning" out.
- The note's name judged before the question but not written: the developer, 2026-12-07.

## cards/domain/NamedCard.kt

- Judging a card with its note's folders and title, never writing them: 2026-12-07.

## cards/domain/OwnProperties.kt

- Obsidian's own properties not studied: the developer's rule of 2026-12-02.

## cards/domain/StudiedText.kt

- Which properties say a fact: the review of the properties studied, 2026-12-13.
- The code review of 2026-12-03: "# A", "### B", "### C" put C under B, as a level was skipped.
- The developer's review of 2026-12-03: "What is the renovation budget?", "Renovation budget", of a link in Home; "¿Cuál
  es la renta mensual?", "[IMPORTE] euros".

## cards/domain/StudyDecks.kt

- Cards studied by folder: the developer's choice of 2026-12-14.

## cards/domain/TableLines.kt

- The developer's review of 2026-12-02: three cards of forty asked for a cell nobody could tell from the one beside it.

## cards/domain/WholeLines.kt

- The 12B's cards of 2026-12-02: one in eight came from a paragraph cut at the editor's width.
- Dogfood 2026-12-08: a PDF's column cut "cronogramas de todos los" from "proyectos".

## cards/domain/WorthPrompt.kt

- The rule of what is worth studying is the developer's of 2026-12-02.
- Parts of 4 000 characters, not 8 000 (PR B, 2026-12-05): the E4B's long notes got 372 cards, not 216, and covered 49 %
  not 29 %, the judge passing 91 % of them as before (92 %).

## cards/presentation/StudyCardView.kt

- The card view: the developer's design A of 2026-11-13.
- The card's sentence under its answer: the developer's design A of 2026-11-26.

## cards/presentation/StudyContent.kt

- Bug hunt 2026-11-11: the Study tab showed a date in its code form.

## cards/presentation/StudyDeckChips.kt

- The deck chips: design B of 2026-12-14.

## cards/presentation/StudyViewModel.kt

- The code review of 2026-11-13: a deck read beside an answer being written brought the card back.
- The code review of 2026-11-22: without the text before, unsaved edits took a card's schedule out again.

## charts/domain/ChartGroups.kt

- Charts of groups: dogfood 2026-12-07.

## charts/domain/ChartScript.kt

- Suite3 14, 2026-12-15: "Recipes", "-> Arepas", "-> Pancakes" was drawn as a chain of steps named "-> …".

## charts/presentation/view/ChartsContent.kt

- The Charts tab: design A of 2026-12-14.

## clips/data/DuckDuckGoSearch.kt

- The bug hunt of 2026-11-17, E6: DuckDuckGo's challenge for bots read as nothing found.
- 2026-11-16: the eval saw an ad's DuckDuckGo click address ticked as a source and read as nothing.

## clips/data/HtmlMarkdown.kt

- Clips as Markdown that reads well: the developer's request of 2026-11-13.

## clips/data/KtorPageFetcher.kt

- The developer's try of 2026-11-11: a CNN page weighed 4 MB with its scripts.

## clips/data/PageBody.kt

- The bug hunt of 2026-11-17, E5 and E11: a page's body read whole into memory, and in the wrong charset.

## clips/data/PageDescription.kt

- 2026-12-07: the developer's github.io playground, drawn by JavaScript, had no article.

## clips/domain/ArticleBlocks.kt

- The live probe of 2026-11-13, fifteen sites: what sites write around every page.

## clips/domain/DescribeSectionUseCase.kt

- A section described in a sentence: the developer's idea of 2026-11-11.

## clips/domain/FindSectionUseCase.kt

- Finding a section's pages before clipping: the developer's choice of 2026-11-11.
- 2026-11-13: a Wikipedia article offered 395 pages as its section.
- 2026-11-13: WordPress's llms.txt listed the site's general pages, none of its documentation.

## clips/domain/PageVideos.kt

- A page's YouTube videos in its clip: the developer's request of 2026-11-11.

## clips/domain/SectionLinks.kt

- Decided 2026-12-02: a short Wikipedia article asked whether to clip the 15 it links.
- 2026-11-13: WordPress's feeds and API were offered as pages.
- 2026-11-11: CNN's day folders and WCK's /es/news/ were offered as sections.
- A section's levels: the developer's request of 2026-11-13.
- 2026-11-13: docs.python.org's empty href="" stopped the search.

## clips/domain/UpdatedSection.kt

- The code review of 2026-11-22: an editor with unsaved edits put the old page back after an update.
- The code review of 2026-11-13: a page whose note the person deleted was clipped back at every update.

## clips/domain/WebClipSection.kt

- 2026-11-11: the Traceloop docs repeated their menu on every page and their name after each title.

## clips/domain/WebClipWriter.kt

- The code review of 2026-11-22: a clip the disk refused was taken as written, and the dialog closed on nothing.

## clips/domain/WebSourceNote.kt

- Updating the web sources (WebSourceNote, UpdateWebSourcesUseCase, AutomaticWebUpdate, WebSourceSearch, the update's
  dialog and status): the developer's request of 2026-11-13.

## clips/presentation/ClipViewModel.kt

- The code review of 2026-11-22: an update that threw left its dialog on "Looking at the notes…" for good.

## core/data/PropertiesFileSettingsFactory.kt

- 2026-11-13: two Notekeas writing one settings file undid each other's settings. The full check of 2026-11-14: one key
  of 400 was lost. The code review of 2026-11-22: a save that failed was never tried again, and the setting went back at
  the next start.

## core/data/SqliteDatabaseFactory.kt

- Only a file that is no database made again: the code review of 2026-11-13.

## core/domain/figures/BackedFigures.kt

- The developer, 2026-11-25: a right total was taken for a made-up one and written out of the note.

## core/memory/domain/MemoryNote.kt

- The memory kept in Notekea's own folder: 2026-11-15.

## core/memory/domain/MemorySection.kt

- The code review of 2026-11-22: "##  Sources" got a second section.

## core/notes/data/ObsidianVaultSettingsWriter.kt

- The code review of 2026-11-22: a move refused (Windows, while Obsidian reads the file) failed at once and left
  `app.json.notekea-tmp` behind.

## core/notes/data/OkioAttachmentStore.kt

- The code review of 2026-11-13: a failed write left half a picture, its name taken for good.

## core/notes/data/ProcessFileOpener.kt

- Never opening a file through cmd: 2026-11-13.

## core/notes/data/VaultFiles.kt

- Notekea's lowercase folders: the developer's choice of 2026-12-14.

## core/notes/domain/ChartFile.kt

- Charts as JSON Canvas files in the vault's folder: the developer, 2026-12-14.

## core/notes/domain/NoteParts.kt

- The review of 2026-12-11: a code block with a blank line in it went to the model in two parts, a table cut in the
  middle of a row.

## core/notes/domain/RelativePath.kt

- Paths made of words a model or a page wrote checked first: the code review of 2026-11-13.

## core/notes/domain/StudyDeck.kt

- The code review of 2026-11-13: a deck tagged among its properties had no cards.

## core/notes/domain/VaultSettingsWriter.kt

- Settings → Files written where Obsidian keeps them: the developer's choice, 2026-11-11.

## core/notes/domain/frontmatter/AddTagUseCase.kt

- The bug hunt of 2026-11-17: two tags added to one note in a plan lost the first.

## core/notes/domain/frontmatter/FrontmatterPatch.kt

- Seen on a blind evaluation vault, 2026-11-17: `record: off` was rewritten as `record: "off"`.

## core/notes/domain/frontmatter/KnownProperty.kt

- The properties Notekea knows: the developer, 2026-12-14.

## core/notes/domain/frontmatter/PropertyType.kt

- Lists and checkboxes no longer made as custom properties: the developer, 2026-12-14.

## core/notes/domain/frontmatter/YamlValues.kt

- The code review of 2026-11-13: a value's comment stayed in it, which then was no number, date or checkbox.

## core/notes/domain/links/LinkPaths.kt

- The code review of 2026-11-13: a note renamed "C# (draft)" broke every link to it.

## core/preferences/data/HeldSetting.kt

- The code review of 2026-11-22: two quick changes left the file on one and the windows on the other.

## core/preferences/domain/CustomProperty.kt

- Custom properties and their start value: the developer, 2026-12-14.

## core/preferences/domain/WebUpdateEvery.kt

- Updating the web sources on their own: the developer's request of 2026-11-13.

## core/presentation/designsystem/components/NotekeaOptionRow.kt

- The developer's smoke of 2026-11-14: a badge squeezed beside its title broke its word in two.

## core/presentation/designsystem/components/NotekeaStatusPill.kt

- The status pill: design 2B of 2026-12-14.

## core/presentation/designsystem/components/attachments/NotekeaDocumentCard.kt

- A PDF's card shows what it is: the developer's request of 2026-11-13.

## core/presentation/designsystem/components/attachments/NotekeaVideoCard.kt

- The video card: the developer's design B of 2026-11-11.

## core/presentation/designsystem/components/feedback/NotekeaTooltip.kt

- The crash report of 2026-11-14: a press on a selectable tooltip crashed while the selection sorted texts of two
  layers.

## core/presentation/designsystem/components/fields/NotekeaTextField.kt

- The developer's smoke of 2026-12-14: "Folder name" wrapped under the chat's Save in.

## core/presentation/designsystem/components/layout/NotekeaToolbarGroups.kt

- The outlined capsule with no fill: design A of 2026-12-18.

## core/presentation/designsystem/components/menus/NotekeaPopUpButton.kt

- The menu under the button: the developer's choice of 2026-11-23, as it opened over it.

## core/presentation/designsystem/components/settings/NotekeaSettingsGroup.kt

- Groups as macOS's System Settings draws them: the developer's choice, 2026-11-11; the box with no fill: 2026-12-18.

## core/presentation/designsystem/images/ImageDecoding.kt

- The code review of 2026-11-13: a camera's photo held a hundred megabytes of memory to be drawn a few hundred points
  wide.

## core/presentation/designsystem/theme/NotekeaTypography.kt

- The interface scale after macOS: the macOS redesign 3A of 2026-11-11.

## core/presentation/designsystem/theme/palette/FixedPalette.kt

- Contrast for text and icons: the code review of 2026-11-13.

## core/presentation/platform/LocalWebSourceUpdater.kt

- Updating the web sources from the tree's menu: the developer's request of 2026-11-13.

## core/presentation/platform/UiZoomViewModel.kt

- The code review of 2026-11-22: the load put the old zoom over one just chosen.

## core/presentation/platform/WindowWebSources.kt

- The web sources in Settings → General: the developer's request of 2026-11-14.

## core/web/domain/WebHost.kt

- The code review of 2026-11-22: cut only at `/` and with its capitals kept, `https://fao.org?lang=en` and
  `https://FAO.org/` were sites of their own.

## di/JvmPostersModule.kt

- The pictures of the files a note embeds: the developer's request of 2026-11-13.

## documents/data/PdfBoxPages.kt

- The code review of 2026-11-13: two tabs side by side closed each other's PDF at every page.

## documents/presentation/DocumentViewerIntent.kt

- Pages let go when their tab leaves the screen: the memory leak hunt of 2026-11-11.

## documents/presentation/DocumentViewerViewModel.kt

- The code review of 2026-11-22: a page whose drawing threw stayed in `drawing`, never drawn again; a document whose
  reading threw left its tab on the spinner for good.

## graph/presentation/GraphContent.kt

- The developer's smoke of 2026-12-14: what the note's graph tab said covered the note's own dot and name.

## query/presentation/QueryContent.kt

- The Kanban tab: design C of 2026-12-14.

## query/presentation/kanban/KanbanBoard.kt

- The Kanban board: design C of 2026-12-14.

## query/presentation/kanban/KanbanCard.kt

- The Kanban card: design B of 2026-12-14.

## query/presentation/kanban/KanbanHeader.kt

- The top of the Kanban tab: design C of 2026-12-14.

## query/presentation/viewmodel/QueryViewModel.kt

- Filtering or describing shows the table: the developer, 2026-12-14.

## settings/domain/SettingsHelpSource.kt

- Ask about Settings: the developer's request of 2026-11-11.

## settings/presentation/SettingsDialog.kt

- Ask about Settings as a card beside the dialog: the developer's review of 2026-11-11. Settings as macOS's System
  Settings: the developer's choice of 2026-11-11.

## settings/presentation/files/DateFormatChoice.kt

- The developer's request of 2026-11-13: the date format's field was not understood.

## settings/presentation/files/FilesSettingsViewModel.kt

- Settings → Files in Obsidian's files: the developer's choice, 2026-11-11. One pause for each field: the bug hunt of
  2026-11-11. The code review of 2026-11-22: a load over a choice not saved yet put the old value back, which the save
  then wrote.

## settings/presentation/memory/MemorySettings.kt

- Settings → Chat memory drawn as a System Settings pane: chosen by the developer, 2026-11-15.

## settings/presentation/preferences/WebUpdateSetting.kt

- The web sources first in Settings → General: the developer's requests of 2026-11-13 and 2026-11-14.

## settings/presentation/properties/NewPropertyCard.kt

- "+ New property": design E of 2026-12-14.

## settings/presentation/properties/PropertyCard.kt

- The property card: design E of 2026-12-14.

## settings/presentation/properties/PropertySettings.kt

- Settings → Properties: design E, the developer's pick of 2026-12-14.

## settings/presentation/properties/PropertySettingsViewModel.kt

- What Settings → Properties holds: the developer, 2026-12-14.

## settings/presentation/properties/StatusSettings.kt

- The statuses in Settings: design E of 2026-12-14.

## shell/data/chat/AppendedText.kt

- Held-out 2, 2026-12-12: a total row after the budget table started a new table after a blank line.

## shell/data/chat/NoteWriter.kt

- The developer, 2026-12-14: only notes created empty had their creation date.

## shell/data/chat/UnderHeadings.kt

- Held-out 20, 2026-12-12: "## Agenda" went below a meeting template's own empty Agenda.

## shell/data/chat/VaultActionRunner.kt

- The code review of 2026-11-13: only a step that said it failed was taken back, and the steps were kept after the app
  closed though nothing was left to take back with. The memory leak hunt of 2026-11-11: every plan kept the notes as
  they were. The third held-out batch, 2026-12-10: a task added at the note's end went under "## Risks".

## shell/presentation/follow/FollowWork.kt

- Where the person is, told to the chat: the developer's choice of 2026-11-13.

## shell/presentation/follow/VaultChat.kt

- The code review of 2026-11-13: the chat kept asking about the last note the editor showed.

## shell/presentation/follow/WindowLoading.kt

- The developer's smoke of 2026-11-12: the first-run welcome showed over a window still loading.

## shell/presentation/onboarding/OnboardingGate.kt

- The developer's smoke of 2026-11-12: the welcome's card came up before the program finished loading, over the splash
  and then over a vault still being read.

## shell/presentation/onboarding/OnboardingViewModel.kt

- The first-run welcome: the developer's design of 2026-11-11.

## shell/presentation/tabs/VideoTab.kt

- A video's tab: the developer's request of 2026-11-13.

## shell/presentation/workspace/SwitchVaultDialog.kt

- The developer's request of 2026-11-13: a click on the rail's button changed the whole window at once.

## shell/presentation/workspace/WorkspaceViewModel.kt

- The code review of 2026-11-22: a panel read that failed left every later toggle, resize and mode waiting for good. The
  code review of 2026-11-13: a change made before the panel was restored was undone by the restore.

## sync/data/JGitRepository.kt

- The code review of 2026-11-22: a note beside its copy in .trash was a conflict nothing settled. The code review of
  2026-11-14: importing a read-only repository failed after its notes were brought.

## sync/data/LargeFiles.kt

- The code review of 2026-11-13: a file over 100 MB, once committed, had every push refused.

## sync/data/SyncEngine.kt

- The code review of 2026-11-14: a refused token was sent again when the field was later left empty.

## sync/domain/RemoteAddress.kt

- 2026-11-13: a remote's address kept whole showed the token in Settings and in errors.

## sync/presentation/LargeFilesDialog.kt

- Telling of the files over 100 MB left out: the code review of 2026-11-22.

## sync/presentation/SyncSettingsContent.kt

- The GitHub notice only for a GitHub remote: 2026-11-11.

## sync/presentation/SyncStatusItem.kt

- The ring while syncing: the developer's request of 2026-11-13.

## tree/data/OkioNoteMetadataReader.kt

- The code review of 2026-11-13: a frontmatter never closed lost the note's tags and tasks; a file that is one line of
  hundreds of megabytes was read whole into memory to find its tags.

## tree/domain/ObserveVaultTreeUseCase.kt

- The code review of 2026-11-13: a note renamed only in its case stayed in the tree beside the new one.

## tree/presentation/view/EntryMenuArea.kt

- The developer's requests: trashing the entries chosen together and a note's own graph (2026-12-14), Update from the
  web (2026-11-13), a copy of a note (2026-11-14).

## tree/presentation/view/TreeDragging.kt

- Dragging in the tree: the developer's request of 2026-11-14; the drag's start distance: the code review of 2026-11-14.

## tree/presentation/viewmodel/TreeMarks.kt

- Several entries chosen in the tree: the developer's request of 2026-12-14.

## tree/presentation/viewmodel/TreeRenaming.kt

- The code review of 2026-11-13: a tree scanned a moment before a rename put the old name back until the next change.

## tree/presentation/viewmodel/VaultTreeViewModel.kt

- The code review of 2026-11-22: asked until the trash ended, a second Enter trashed the entry again.

## vault/data/OkioVaultFileSystem.kt

- A failed import removed whole: the code review of 2026-11-14.

## vault/domain/ImportVaultUseCase.kt

- Importing a vault from a Git repository: the developer's request of 2026-11-14.

## vault/presentation/welcome/ImportVaultPanel.kt

- The inline import panel: the developer's choice of 2026-11-14.

## vault/presentation/welcome/WelcomeImport.kt

- The welcome screen's import: the developer's request of 2026-11-14; the screen busy until the import ends: the code
  review of 2026-11-14.
