# Cards, charts, clips and AI code history notes

The stories behind rules in the code of the cards, charts, clips and the AI models (`app/src/*/kotlin/app/notekea/`),
moved out of its comments so they say only what the code does and why (`GUIDELINES.md` §6: the history goes to
`docs/`), as `chat-history-notes.md` and `editor-history-notes.md` do. Grouped by file, paths relative to the
package root; each line keeps the run, review or date that led to the rule.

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
