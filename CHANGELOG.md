# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0]

The first version of Notekea: your notes, in a folder of your computer, with an AI that runs there too.

### What it does

- **Opens the folder you already have.** Plain Markdown files, a folder of Obsidian included, with nothing imported.
  Links, tags, properties, templates, daily notes, bookmarks, a graph, and tables, tasks and charts edited in place.
- **Finds by meaning.** Search in all your notes, notes related to the one you read, and links nobody had made.
- **A chat about your notes (beta).** It answers with the note and paragraph each thing comes from, and changes your
  notes only through cards you accept and can undo. It can also read the web. It makes mistakes: check what matters.
- **Study cards, a Kanban board and queries** over your notes, web pages and PDFs kept beside them.
- **Sync with your own Git repository**, if you turn it on, with both versions kept when a note changed in two places.
- **Private.** No account and no telemetry. Notekea goes on the internet only for what you ask of it.
- **Records a meeting and writes it as a note,** word for word, on your computer.
- In English and Spanish.

### Before you install it

- The app works on a computer with 8 GB of memory. The chat needs 16 GB, and downloads its model once.
- On a Mac, only with Apple silicon (M1 or later).
- With the test version m1-rc1 installed, uninstall it first. Your notes are not touched.

## [Unreleased]

Everything done so far, in detail.

### Added

- Meetings, in the tool rail: record what plays on the computer, a call for example, and your microphone, and have it
  written word for word as a note of the vault, in the language it was spoken. It runs on the computer, with a speech
  model of 1.0 GB downloaded once. The sound is kept until you delete it, so a meeting can be written again. What was
  not understood is marked with its minute. On a Mac it
  needs macOS 14.4 or later. Not tried yet with a real call on Windows.
- Settings → About → Open licenses opens the licenses of everything Notekea is built with, in a file that comes with the
  app. The build writes it from what the installer really carries, and fails when a library's license is not known.
- `PRIVACY.md` says everything that uses the internet, what is sent, to whom and when, and where your data is kept.
  Settings → About → Read the privacy page opens it.
- The installed app carries Java's accessibility bridge, which screen readers need on Windows and it lacked.
- Settings → About has Report a problem: it copies the version and the system, and opens the form on GitHub, which needs
  a free account.
- The chat is labelled Beta in its panel and in the first-run welcome.
- The welcome screens and the guide say what of Obsidian does not work: plugins, Mermaid diagrams, formulas, footnotes.
- The chat answers what computer it needs, why it is slow, what Notekea uses the internet for, where the token is kept
  and what of Obsidian works: the guide has topics for them.
- With no graphics card the AI can use, Notekea says that answers will be slow before you download the model.
- Settings → Sync explains a sync that failed by itself, with the technical details folded under it.
- "Check for updates" in Settings > About asks GitHub for the newest version when you click it, never by itself, and
  opens its page.
- A test build says its tag (`m5-rc1`) in About and in its installers' names, and a build with no tag says it is a
  development one. Until now every build said 0.1.0-alpha.
- The testers' guides for Windows, macOS and Linux, for somebody who is not a developer (`docs/qa/`).
- When your words fit several notes, or several lines of a note, the chat shows them and you click the one you mean.
  It shows twelve at most, and says when there are more. A line written under two headings is shown with each. The
  choice is kept: the messages that go on with it do not ask
  again, and the change is made to the line you chose, never to another that reads the same: the card names its
  heading. Two tasks that differ only in their dates are told apart, and what you answer in your own words is never
  taken for a line. If the card's line is gone or reworded when you click Do it, nothing is changed and the card says
  so; a task to tick is shown with its date, and only those still to do are asked about. Nothing is asked when your
  request names the line that changes, in the note's language or in yours, for a row added or a heading renamed, for a
  change of another note, nor to answer a question: the notes that fit are read, and the answer says which note each
  thing is from. Which of several notes you mean is asked even when one alone writes what you say, unless it is the one
  open and its name writes all you said: "Luisa's visit" is not that of Luis. It is asked too when the note you chose
  before is no longer there. The buttons are still there when the chat is opened again, and another request typed
  instead of choosing is worked on by itself.
  "Yesterday's meeting" is found by its date, with no question.
- Asked to search the web for where to buy something, the chat asks which country to search in when it knows none, with
  an Anywhere button, and again only when your answer names none.
- An answer to a change you asked for that was not made says that nothing was changed.
- A web search says nothing of your notes or of the chat that your message does not say. When what you ask for is only
  named there ("reviews of the books on my list"), the chat shows you the exact search and sends it only if you click
  it. What the chat searched before may be searched again with no question. The web is not offered when the chat could
  not tell whether your question is about a private person.
- Under a card, the chat says when it ran out of steps before finishing, which notes it left out as you did not ask for
  them, and which figures of its text nothing backs. An answer with such a figure says so too.
- When two notes share a name, a change to one of them asks which every time, unless your message, your choice or the
  open note says it. "All of them" changes them all, with no question. If you type your answer, the change goes to the
  note you name; when it names none, the chat asks once more and then changes neither.
- Strikethrough, Highlight, Inline code, Query and Heading 4 to 6 in the formatting toolbar and its More menu.
- A link under the pointer, code and a query have a button that edits them without their Markdown: a link's text and
  address (or Remove link), the code and its language, the query's rules. The note a link leads to is chosen in the
  quick switcher instead of typed, so it is never a wrong name. An address written alone (`https://…`) is a link too.
- Web link in the toolbar (Ctrl+Shift+K, Cmd+Shift+K) opens a dialog for the text and the address, which is checked and
  gets its `https://`. A YouTube address becomes its video.
- A file inside a sentence is a link that opens it.
- Embed a note in the toolbar's More: the note is chosen in the quick switcher and shown inside this one.
- Enter after ``` (or ```query), a table's header or a YouTube address writes the whole code block, query, table or
  video.
- A deck's study cards are always cards: a click edits one, and its ⋯ menu edits it, adds another or takes it out.
- The ⋯ menu of a file, picture, video, chart or embedded note in a note: open it, replace it, change a YouTube video's
  title and address or a picture's width, and take it out of the note (the file stays in the vault).
- Open graph in a note's menu, in the sidebar, on its tab and as a button beside its star: the graph's tab opens
  around that note. The tool rail no longer has its own Graph button (Ctrl+G, Cmd+G, still opens it).
- Several notes and folders chosen at once in the sidebar, as in a file explorer: Ctrl+click (Cmd+click) adds or
  leaves one out, Shift+click a range. Dragged together into a folder, or deleted together (their menu shows only
  Delete, asked once).
- Two chart shapes: Subprocess and Triangle.
- Ctrl+X (Cmd+X) cuts the chosen boxes of a chart, as Ctrl+C and Ctrl+V copy and paste them.
- "Remember that …" is kept at once: its card is done, with Undo.
- "Ok save that" typed under an answer keeps it as a new note, as the Save as note button does.
- After an answer read from the web, the chat asks whether to keep what it found: "New note" writes a note from those
  pages, citing each, on a card you confirm; "No" hides the question.
- Thumbs up and down under each finished answer or card of the chat: a thumbs down asks what you expected (nothing
  should change, wrong note, it didn't understand, something else), which you may skip. Your thumbs are kept with
  the chat's history in your vault.
- A Kanban board, with its own icon in the tool rail in place of Query: a column per status (yours, from Settings >
  Properties), notes as cards listing their properties (each value changed in place) and tags, dragged between
  columns to change their status (floating above the board, which scrolls near its edges), and New note under each
  column. Columns: Status picks another property; two icons switch to the table. The query is one line above it:
  Filters unfolds the rules, sort and columns, beside "Describe what you want" (a hairline moves while it works) and
  the count; a filter or a description shows the table, with every property of the notes found until its columns
  are chosen.
- Settings → Properties: custom properties (words, a number or a date) that Add property offers after the known
  ones; any of them can start in every new note with a value, a date on the day the note is made. The status new
  notes start at is starred among the statuses. "Custom property…" in Add property opens it.
- Two-way study cards, `Question:::Answer`, as in Obsidian's Spaced Repetition plugin: each is studied both ways,
  and its schedule is written in the plugin's two-part form.

### Changed

- When an answer of the chat comes from a long note of which it read only parts, a line under the answer names the note
  and says that what was not read may change it. Copy chat has it too.
- The README says in plain words what Notekea does, what computer it needs, what of Obsidian it does not do, how to get
  past the warning of an unknown developer, and how to uninstall it with its data. The chat is presented as a beta.
- The code is about 42,000 lines shorter and does the same.
- The download shown for the AI model, also in the welcome, is the whole of it, the search model included.
- The privacy text in Settings lists everything Notekea uses the internet for.
- Sync problems are said in plain words, each with what to do, in English and in Spanish.
- The code of each feature is in `feature/`, and `core` is divided into parts that never use each other in circles.
- A query can ask for "at least" and "at most", so "4 or more" is no longer "more than 3", which took a 3.5 too.
- A query described with a tag no note has says so and names the closest.
- In a section of a site clipped with its pages, the list under Pages gives each page's web address beside its note.
- Ghost 1.3.6 reads and writes Notekea's JSON, with less memory.
- Web pages are read with a browser, so a page that writes itself with JavaScript is read too, in the chat and in the
  clips. Notekea uses the Chrome, Edge or Chromium of your computer, with no window and an empty profile. With none,
  it offers to download its own from Google, says its size first, and goes on with what you asked once it is there.
  Settings → General, under Reading web pages, says which one is used, downloads it or deletes it. Some sites refuse
  this browser; Notekea says so, and tells apart a site that only asks to come back later. When none of the pages you
  ticked for the chat can be read, it says why and offers the sources you left. Large documentation takes longer to
  read than before. Where the system would not run a downloaded browser, as Ubuntu, it asks for Chrome or Edge to be
  installed instead.
- In the chat, what a box ticks is written beside it, and clicking the text ticks it too: the title of each source
  found, each page of your web sources, and Remember for next time.
- A clip keeps the lists, tables and data of its page that were left out. A clip whose page did not change is not
  written again for it.
- The FFmpeg download for large videos goes on from where it stopped, says when the disk has no room for it, and gives
  up on a server that stops answering. What an older version left on the disk is deleted.
- A size under a gigabyte is written in megabytes: 438 MB, not 0.4 GB.
- The chat no longer sends an answer back for a note on the topic it did not read. What it adds to a note, and a change
  to several notes, are still checked before the card. A total that nothing it read or worked out gives is still sent
  back, in an answer too, and one that only the final wording adds is left out.
- A note no longer turns into Markdown where the cursor is: bold, italic, strikethrough, highlight, inline code,
  headings, lists, quotes and callouts look the same while you write in them. Markdown still works as you type it, and
  deleting never leaves a mark alone. Source shows the note as written.
- Files, pictures, videos, charts, embedded notes, dividers, code and queries are always cards: the arrows choose one, Enter adds a
  line under it and Backspace takes it out of the note.
- The tag that makes a note a study deck, #flashcards, is no longer shown in the note; it stays in the file.
- The note holds what the side panel's Inspector showed, and the panel is the chat's alone:
  - the outline is a row of dashes at the note's right edge, one per heading, the current one in color. Hovering them
    shows the headings in a card; Mod+Shift+O opens it with the keyboard in it.
  - Linked from, Mentioned without a link and Related are at the note's foot, under a line, each shown only when it has
    notes. The lines they quote leave out comments and, from a deck, its tag and its cards' marks.
  - the line under the title adds the reading time and the tasks done; hovering it shows Note info's table.
  - the graph shows the selected note in a card over its map, which Space or the toolbar's Note details hides.
- A note's properties are one line of chips under its title, and the formatting bar is one outlined capsule.
- Add property lists only what the note does not have yet, under Notekea's and your own.
- Asked about the whole vault, the chat says what each note is about and when it is due, keeps a short summary short,
  and lays out only the folder you name.
- Study is by folder: chips above the card choose a top-level folder's deck, or All, each with the cards due today.
- A file dragged onto the chat dims it under a glow, with rings that pulse from a file and the kinds it reads; dropped,
  the file flies down to its card, which rises into place.
- Folders Notekea makes are named in lowercase: journal, templates, notekea (the chat's memory), web sources and
  every folder the chat creates. A vault's own folder of that name in another case ("Journal") is used as it is:
  files are found in a folder whatever its case.
- The chat no longer reads where you are unless you say so: the place's chip above the question is dimmed, with a +,
  and shared once clicked; a text you select is still shared, with its × to take it back.
- The Charts tab (design A): each chart's picture large, its name, how many boxes and the notes that show it, and
  Find to narrow them by name.
- Charts go in the vault's `charts` folder, made from Charts, from a note or by the chat (a chart already
  elsewhere stays where it is).
- The chat's charts are laid out as a tree: each box under the box it comes from, sized to its words so none
  spills, an arrow back going round the side; one with more than four boxes side by side goes left to right.
- Properties: "Add property" offers Creation date, Tags, Due date and Status first, then Custom property (text,
  number or date); lists and checkboxes are no longer made, those already written stay editable. Status is a colored
  pill with TODO, IN PROGRESS, DONE and the person's own statuses (Add status…).
- Settings → Properties is a card for each property (design E): a switch puts it in every new note (by hand or by
  the chat) and the card shows the value it starts at; tags too have a switch. The page scrolls as cards grow.
- Each change on a chat card has a box: unchecked, Do it leaves it out ("Do 3 of 4").
- The chat never links a note to itself, and says so.
- The web offer names what it would search for, as the model reads the request in its own words: "crea una nota
  sobre ranas" offers "ranas", "investiga sobre X" offers "X", and a question is offered whole.
- A note the notes hold nothing for is no longer written, whatever words the model would use: the writer replies
  NOT_FOUND and the chat offers the web instead.
- The chat's own lines (its cards, steps, buttons and problems) are read from the resources of the question's
  language, English when it has none yet: another language is one more resource folder, no code. The headings the chat
  writes in a note (Sources, Not from your notes) are in German and Italian too.
- A folder named to the chat is found by the end of its path everywhere: "Projects/Web" is Work/Projects/Web, and a
  part of a path that several folders end with is asked about instead of guessed. Words match whatever their accents.
- The chat and the Suggestions panel call the same links broken: wiki and Markdown links alike, none to a heading of
  the note itself, a day, a file that is no note, or in a template.
- New chart, Insert chart and Rename chart are one dialog.
- Every folder choice is the same menu (the chat's card, Settings › Files, Settings › Memory), and the chat's card
  says "Save in" and offers New folder…, named and placed inside any folder, before Do it.
- A chart's shapes float over it on a rail, in three groups split by lines and named on hover, and Undo, Redo and the chosen
  boxes' tools on a bar at its top left: the chart takes the whole tab.

### Fixed

- On a Mac, reading a web page no longer fails now and then when another browser that Notekea started closes at that
  moment. Those browsers also leave no copy of themselves among the system's temporary files.
- Closing the browser that reads web pages also ends the programs it had started and still held, on Linux and on a Mac
  too. If it dies, Notekea knows at once and no longer waits for its answer.
- A sync no longer fails now and then, or signs a commit as "Notekea" instead of you, when your Git settings
  (`~/.gitconfig`) had just been changed. For an instant they could be read empty.
- The status bar no longer says Up to date when the vault's Git files cannot be read, with notes that may still be to
  sync. It says so, looks again by itself, and Settings → Sync says why. With Sync by itself off, the notice of a folder
  that cannot be read stays while it is true and goes away by itself.
- An automated case of Notekea QA no longer fails now and then with "Index 5, size 5" while it clicks or drags. The fault
  was in how the case moved the mouse, not in Notekea.
- Reading a page on Windows no longer leaves the temporary files of its browser on the disk until you close Notekea.
- The Linux installer brings the library with which the chat uses a graphics card, on systems that lack it.
- The installers no longer carry files left in the sample vault of the computer that builds them.
- Notekea QA keeps its data in your home folder, not in Documents, so it opens on a Mac that denies it Documents. What
  the app prints no longer hides the result of a case.
- The Linux installer installs on Ubuntu 22.04, Pop!_OS 22.04 and Debian 12, the oldest systems supported. It asked for
  packages that only the system it was built on has.
- With a graphics card the AI cannot use, as on a Linux older than Ubuntu 24.04, Notekea says that it runs on the
  processor and suggests a model for it. It counted on the card.
- A crash report holds no error's message, which could name a note or your home folder: only what failed and where.
- A crash report that was saved is no longer said to be lost when an older one cannot be deleted.
- Typing over a selection with a link or part of a format in it writes the new text where the selection was. The letters
  came out in another order and one beside the selection moved. Text pasted there, a format or a tag no longer leave
  loose Markdown symbols either.
- What you write in the dialog of a link, a video, a piece of code or a card is no longer lost when the note changes
  meanwhile: it is saved where that piece is now, and if it is gone the dialog stays open and says so.
- A folder that cannot be opened in the first steps says why there, and the choices wait while one opens.
- Forget everything, with nothing remembered, no longer says that it failed.
- A checked task's box and text stand in line with those of the other tasks.
- The shortcuts shown work on Spanish, German and French keyboards. Files is Ctrl+Shift+E (Cmd+Shift+E on macOS), the
  side panel Ctrl+Shift+L and zoom in Ctrl++. The old ones still work, and the number pad's keys zoom too.
- After a template that could not be read, the next format goes where the cursor is.
- What you are typing in a note's title or a property stays when the note is renamed or changed from outside,
  and a title you did not touch never puts the old name back.
- Typing without a pause is saved every 5 seconds, not only once you stop.
- The graph says when it is empty because of the folders you hid, and no longer takes the keyboard from the title.
- A property's status and its Remove button are reached with the keyboard.
- An embedded note that could not be read is no longer said not to exist.
- A note changed outside and then put back as it was stops asking which version to keep.
- A choice of Settings, Files that could not be saved goes back to what the vault has.
- A note stays where it was scrolled when it is renamed.
- When a note's embeds or outline cannot be read again, the note says that, and no longer that it is not saved.
- The chat's card that sets a property says what each note has now beside the new value, a list too: "authors: Ana, Luis
  → Marta". It showed only the new one, so what it wrote over was lost without a word.
- Every text the chat writes can be read whole on its card before Do it. One note is shown to its last line; several, or
  a web page, show their first lines and Read it all. A note written again shows each line taken out, in its place, and
  each one written anew, also when only a link's address, the bold or a heading's level changes.
- Do it leaves a property as it is when it changed after the card was shown, and says so. A list you had just written
  was written over.
- A change of the chat that breaks half way says so on its card, instead of "doing it" for ever with no button: that
  nothing was changed, or why it stopped and which notes stayed changed or in the trash when it could not all be taken
  back.
- When a new card of the chat takes the place of one waiting, it says under it each change the old one had that it does
  not hold as it was, but for what you unticked. Such a change went away without a word. One you had corrected is said
  too, as it was before. The text the chat writes itself (of a new note, a note written again or study cards) is not
  compared, as it is other each time. A new note of the same title keeps the folder it had on the card, also when you
  picked the vault itself.
- Asked only to "Summarize it", the chat gives the whole summary. It took those words for a wish for a short answer, and
  gave two sentences.
- An answer of the chat with no room for all of it ends at its last whole sentence or line, and says that there was more,
  beside a card too. It was shown broken in the middle of a word.
- A summary of a long note names the note it comes from once. It wrote the name of a tool of the chat after every line.
- A new note the chat writes that has no room for all of it ends at its last whole sentence or line, and its card says
  that the end is missing. It was cut without a word.
- A word such as "meeting" in a question is no longer taken for the template of that name: a right answer was refused
  for not being from that empty note. A template may still be meant where you ask for a change, say it is one, have it open, choose it, were just told
  about it, or the chat remembers it by a name.
- Something to remember or forget that could not be written is said over the chat's field. It was lost in silence.
- Looking for more pages of a site you saved says why it could not (no internet, the site refused, no browser) and can
  be tried again. It said no page answered your question. It can be stopped too.
- Dropping a file the chat cannot read, or stopping its reading, no longer takes away the file already attached.
- The chat's card says when its notes are too many to check one by one that each is what you asked for, and when a
  folder has more than it can read, so some may be missing from the card, unless they are just those of a tag, a value
  or another list.
- The web search that would look for a person's phone or address, or for a note of yours, is stopped when it writes the
  note's name as it is, whatever the name: a short one, one word, or one in Chinese or Japanese too.
- When an Undo of the chat could not take everything back, its next answer no longer says that nothing was changed.
- When the chat could not move, rename, save or make a note, it says so. It said that the note or its folder did not
  exist.
- An AI model whose search part is missing says so and downloads that part alone. It said "In use" while the chat could
  not start. Stopping that download keeps the model.
- A computer with two memory modules of different sizes (40 GB, 20 GB) is told its real memory, not the next usual size,
  where Linux or Windows tells what is installed.
- Suggestions no longer stay "looking" when the model breaks: they say it failed, and you can try again.

- A settings file damaged by a power cut no longer loses your vaults, bookmarks and preferences without a word: Notekea
  puts back its last copy, says so, and keeps the damaged file in its data folder. A settings file that is gone is put
  back from that copy too.
- On Windows, a note deleted on a drive with no Recycle Bin (a network folder, some USB drives) is no longer erased: it
  goes to the vault's .trash folder, with its date, and Notekea says so. If the app is stopped half way, the note is
  there too.
- A bookmark, the zoom, the theme and the window's size changed just before closing are kept.
- Clipping the pages of a site that cannot all be written, as on a full disk, stops at the first refused. The index
  lists only the pages that are there.
- A link to a note that another program has just made opens it, instead of making a second one.
- The log no longer holds the names of your notes or folders when something fails.
- When the chat cannot move a note to the trash, it says the note is still there. It said that
  there was no such note.
- The chat no longer moves a note while the vault's folders cannot be read: the links to it would have broken.
- Changing where new notes or attachments go no longer spoils a settings file of Obsidian that holds lists or groups,
  nor one cut half way.
- Duplicating a note, or using a template, that is there but cannot be read says that, instead of that it is gone.
- The error of a note that could not be read for a moment goes away once it can.
- An error in one search of the quick switcher is no longer shown over the results of the next.
- A picture or file being copied into the vault is not left cut under its name if the computer goes off.
- A damaged search index is made again by itself, from your notes. It was only tried again every half minute, for ever.
- On Windows, "Show in File Explorer" asks for the right file when its path has commas or spaces.
- A computer with too little memory for the AI is told so, and is no longer offered a 6 GB download it could not use.
- An AI model that no longer fits the computer asks for a smaller one, instead of saying that the AI does not fit.
- The chat reads a date written alone in German, French, Italian and Portuguese too ("Freitag", "5. Mai"), when you
  write to it in that language, and always in English and Spanish. With other words beside it ("am Freitag", "ce
  vendredi", "3 settimane dopo il 5 maggio") it does not guess a day. Phrases like "in 3 weeks" are still read in
  English and Spanish only.
- Bringing a repository from the welcome screen says which names clash, that the connection is not secure, that the files
  are in use or that one cannot be read or saved, and keeps what Git said in the technical details.
- A push the repository turns down, and a file that cannot be read, say why in the technical details.
- An answer of the chat with a name that holds a bracket or quotes is checked whole. Its list of names was cut there,
  and a true answer could be taken for one made up.
- Showing a note with a video no longer downloads FFmpeg. The video's card has a picture once FFmpeg is there. The first
  time a video over 100 MB has to be made smaller, Notekea asks before it downloads it, saying its size and from whom:
  once for all the videos dropped together. Opening another note answers no.
- What you type in the quick switcher, the tag list or the template list always goes there. When a note was still
  opening, it took the keyboard back, and Enter or your words went into the note under the list.
- When a change of the chat could not be done, its next answer knows why in words, not by an inner name of the app.
- Opening the quick switcher, the tag list or the template list closes the one that was open. It stayed under the new
  one with the keyboard, and Enter opened a note you could not see. Escape also closes them from a row reached with Tab.
- **Sync loses nothing:**
  - A synced file that grows past 100 MB stays as it is on its computer, and your other devices keep the last version
    that fitted. Before, it was deleted from them, and could be from its own computer too.
  - A file you told Git to ignore is no longer written over when the repository brings one of the same name: yours is
    kept beside it, as a conflict to settle, and is still not shared.
  - A connection or a sync cut short (a full disk, the app closed) is finished by the next one. Before, the notes not
    yet written were taken for deleted, and connecting again could empty the repository.
  - Sync stops when a folder cannot be read, and names it, instead of deleting its notes from your other devices.
  - When several files are gone and it was not Notekea that moved or deleted them, sync asks whether to bring them back
    or delete them on every device, the vault's settings among them. Files iCloud took off the computer are never
    taken for deleted, nor counted as changes to send.
  - Settling a conflict puts the version you do not keep in the vault's trash, with its last edits.
  - Sync now and Stop syncing go on when Settings is closed right after. Before, closing it stopped them and the status
    bar went on saying Up to date.
  - A note that Obsidian or another program saves while a sync writes the vault is kept, in its place or beside the
    repository's version. Before, it could be written over or deleted.
  - Keeping your version of a conflict always reaches your other devices. When both versions had the same length and
    were written at the same instant, it stayed on this computer and the next sync took it away.
  - Bringing back missing notes goes on later if it is cut short. Before, a note not yet back could be deleted from your
    other devices.
  - Repairing a sync left half way keeps what was added to Git meanwhile. A private file is no longer shared when a sync
    sets it aside under another name, and a first connection that fails puts the files Git ignores back.
  - A sync no longer stays stuck because of a file too large to sync that was renamed, a note whose name is now an empty
    folder, or a lock left when the app was closed. A repository that is on no branch is not synced, and it says so.
  - What the vault's `.gitignore` keeps on this computer stays here when that file is shortened, replaced or deleted,
    on any device: Notekea names what it covered and asks whether to sync it. The list is read as Git reads it, also
    when Notepad saved it or its capitals are others. Two versions of `.gitignore` are joined, so what either one kept out still is. A private note
    that meets one of the same name stays private under its new name, and the conflict says that Keep mine shares it.
  - The vault's trash is never shared, whatever the `.gitignore` says.
  - Repairing a sync left half way keeps what another program saves at that moment, and is finished if it is cut short.
  - Repairing a sync puts whatever it replaces in the vault's trash, and brings back what Git had set aside. What Notekea
    does not know how to finish, such as a bisect, it leaves as it is, and says so.
  - A file marked as read-only no longer stops the sync.
  - Sync sends to the address in Settings, whatever other the vault's Git has for sending, and leaves the vault's Git
    settings for signing and fetching as they were.
  - Another Git command at work in the vault, even a long one, is waited for and never disturbed, and two Notekeas open
    on one vault take turns. Conflict marks left by another Git are never sent.
  - A change that cannot be brought no longer stops your own from being saved for syncing, and missing notes that cannot
    be brought back can still be deleted. A name too long for this computer's disk is named instead of failing.
  - A file that cannot be read stays as it was last synced and is named, and the rest goes on. Files that OneDrive or
    iCloud keep online only are not downloaded.
  - A sync reads only the files that changed, and is immediate in a vault of videos. It read all of them each time.
  - A sync that stops says why in plain words, also when a vault is brought from a repository.
- A bookmark changed just before closing is saved.
- When the system's keychain does not save the sync token, Notekea says so, and that it has to be typed again the next
  time.
- A new note or folder keeps its name field in the sidebar while another note is saved. The field could close by itself,
  taking what was typed so far as the name.
- A web link the chat writes, in an answer or in your notes, leads to an address it has seen: in a page, in a search,
  in your notes or in what you wrote. Any other is left out and its words stay; one cited by its site alone leads to
  the page it read there, when there is only one, and a source copied wrong to the page it read that says the line. A
  page it only saw linked in another is no longer cited as the source of what the page it read says.
- What you type while Notekea asks about a note changed outside, or while the disk refuses to save it, is kept on the
  disk at each autosave: after a power cut the note opens with it and the question again, even if
  it was renamed.
- A property changed, or a template inserted, while that question waits is no longer lost: it is saved with your text
  when you choose Keep mine.
- A web page that the browser is still loading after 20 seconds no longer takes the place of your copy on an update.
  Clipped for the first time, it is kept, and the note says that part of it may be missing until an update reads it
  whole. A page that says it has loaded and goes on bringing its text is still taken as it is.
- Changing a property no longer deletes the line under it when that line is not written as a property.
- On Windows and macOS, a sync that brings two notes whose names differ only in capitals stops and names them, instead
  of keeping one of the two.
- Moving a note or a folder no longer makes a link like [[Plan]] open another note of that name.
- When a rename cannot read a note to update its links, it says so.
- On Linux, Keep mine on a note deleted outside no longer writes over another whose name differs only in capitals.
- When the system does not let Notekea watch the vault's folder, it looks for changes every 30 seconds.
- A note restored and deleted again at once by another app is said to be deleted.
- A daily note whose template cannot be read or written is not left empty: Notekea says so, and the next time it is made
  with its template. Only a template that is not there gives an empty one.
- A clipped page keeps what the other pages of its site also say: a heading, a word or a code block.
  "Install .NET 8" is no longer "Install.NET 8". The next Update from the web of a clip already made marks how its page
  reads now and keeps its text, unless a part of the page reads otherwise in the same place: then the new text is
  written, never over a clip you edited.
- A page you deleted from a clipped section no longer comes back at each update when it shares its title with another,
  or when the list says what it is for. A clip whose address you wrote again in other quotes, or with a comment, is
  still a clip.
- When DuckDuckGo gives a page Notekea cannot read, the chat says the search did not work, not that the web has nothing.
- Correcting a study card keeps every `::` of its answer.
- A task or a heading below a quote is no longer lost when the quote leaves a code block open.
- Tags and searches in Hindi, Thai and other scripts that write vowels as marks take the whole word.
- Search finds a word without its accents in the Latin, Greek and Cyrillic alphabets, not only in a list of letters:
  "bucuresti" finds "București".
- The dates of a template know the week and its year (`gggg-[W]ww`), the weekday's number and the hours from 1. One that
  asks for what Notekea cannot write is left as you wrote it. Every template is filled in the language the vault names
  its daily notes in, not only the daily note's.
- Study cards are made from notes in Japanese, Chinese and Thai.
- A file attached to a note loses from its name what Windows does not take, and a title is never cut in the middle of an
  emoji, which left a note that could not be saved.
- A picture of the vault is not copied into it again when the vault was opened through a symbolic link.
- Deleting no longer says it failed when the system's trash was slow and had taken the note.
- A link to a picture whose name several folders share opens the one the note shows. Renaming that one, or moving a
  folder that holds another, updates the note so that it still shows it.
- The chat no longer writes over a sum in its answer, and a figure that nothing backs is told under it. A "1.250" that
  nothing in its note explains is told too, with how it was read.
- "Ana owes Luis" and "Luis owes Ana" are two things to remember. A line with a number as long as an account's waits on
  its card instead of being refused, and one that is surely a card's or an account's is still refused.
- "Pay rent and utilities" no longer ticks the task "Pay rent": the chat asks which you mean.
- A note is moved to a folder that exists, or to one the card says it makes, never to a new one made without a word.
- The chat says when it answered from only the start of a page or a note, and which of your instructions and skills are
  too long or too many to follow whole.
- Asked to make a note shorter, the chat shows the card with the lines that go, instead of refusing, or says that the
  old text is replaced whole when it is in other words.
- "Yes, go ahead" sends the web search it shows, as its button does; "yes, but without the name" sends nothing.
- A line under your request that says how to write the note ("keep it short") is no longer the note's text, and a
  question beside a change is answered though it has no question mark, unless it is what the web is asked for the
  change.
- Of several items added to a note, where each one goes is asked by itself.
- A folder is found when you write its name without accents.
- When the chat writes a section again for the same note, the card lists what only the first one said. A link between
  two notes is proposed whatever they are about.
- A vault of more than 1,000 notes is checked when you ask how it could be better. The notes of a folder with no tag are
  that folder's alone, two notes of one name are told apart among the sources, and the last answer is remembered whole.
- A Mac is given the models that its memory holds.
- The answer to a question asked with a change is shown too when the notes hold nothing to write, or when the chat asks
  which note you mean.
- The figures the chat could not trace, and why a web search gave nothing, are still told when the chat is opened again.
- Sources ticked under a second message no longer put that message in the note as its text.
- Asked to search the web with no connection, or refused by the search engine, the chat says so, instead of only that
  your notes do not hold it, and offers no other search.
- The chat no longer says a change was made when it made none.
- The mark NOT_FOUND is no longer shown at the start of an answer that says your notes do not hold it.
- Asked to change a note or a line that could be one of several, the chat asks which, in any language, also when it had
  picked a note by itself or the line is in a paragraph, and asks less when your words already tell which one. A
  word the note's title has too does not tell which.
- Asked to add something that could go to several notes, or to several lists or tables of a note, the chat asks where.
- An item or a row added to a note with several lists or tables goes in the one it is for. It was written at the end of
  the note, so it landed in the last one whatever you had said. When that place has headings under its own, the item
  stays above them, in its list.
- When a change you asked for one note was made ready for several, the chat asks which one, and two buttons never read
  the same.
- When you answer in words which note you mean and the chat still has to ask, it looks at those it had shown you and
  at others too, in case you named one that was not there.
- Asked to change or delete "the note" of a folder that has several, the chat asks which one instead of taking them all.
- A card says it may not be all you asked for also when the chat stopped as it was repeating itself.
- Asked to give a task a day ("set the call for Friday"), the chat changes the task that is there instead of adding a
  second one.
- When you answer a web search the chat shows you in your own words, instead of with its button, it searches only for
  what you have told it.
- Asked which of many notes or lines you mean, the one the chat was about to change is always among the buttons. With
  more than 12 to choose from, or when others fitted better, it could be missing.
- The end of a chat turn is written in smaller parts, and code that nothing used is gone, with no change in what it
  does.
- An opinion on a note shows the note as its source, also when its text does not name it.
- Asked a question and a change in one message, the chat shows its answer over the card, and still when the chat is
  opened again. Only the card was shown.
- Asked what the notes hold, the chat no longer links a note as if it were a web address, which opened nothing.
- The chat's card shows all it will write before Do it: a template's text, the study cards, a changed line with its
  marks, and the heading a text or a task goes under, with which one when two are written alike.
- A note written again tells on its card every line it leaves out, however short; one said in other words tells how many
  lines it had and has. A note written from others tells the figures none of them has.
- A note from a template that cannot be read is no longer made with its title alone and said done.
- The chat's card names a note by its path, so two of the same name are told apart.
- A chat history that cannot be read is kept beside the new one, instead of being written over.
- When the chat cannot shorten a long conversation, it no longer forgets its beginning.
- After you answer a question of the chat's, the web pages and sites are read for all you asked, not for that answer.
- Asked for the notes of a folder with a tag, the chat lists those with both; a count of a folder that is not there says
  so.
- Asked to remind you of something, the chat says on the card that it cannot, and offers it as the task it is, with its
  hour in the text.
- What the chat thinks of the note you are looking at is told, also when no note writes anything of the kind.
- A task asked for at an hour ("remind me tomorrow at 9") says on its card that it keeps only the day, and that Notekea
  cannot alert you.
- Asked for the tasks of "the week of December 7", the chat looks in that whole week.
- A task that says "17:00" is no longer told to leave out "tomorrow at 5 pm".
- A task said by its words ("the 'book the flights' task") is looked for in the note that writes it, not in one called
  Tasks.
- An answer of the chat that comes with a table of your notes or tasks is shown above it. Only the table was.
- The chat says under the card when its memory no longer fits in what it reads at once.
- The chat reads an amount one way everywhere: "1.250" is 1250 or 1.25 as the rest of its note shows, a minus takes
  away, and euros and dollars are not added together. It is told what it could not add, and the "2" of
  "120 m2" is no amount.
- "The day before yesterday", "Friday at half past three" and "seen 2 weeks ago" are read as the days they are, and the
  chat no longer takes "the meeting five weeks after January 15" for one of January.
- "Two weeks from today" is no longer taken for today in the chat, and it says so when it cannot read a day whole.
  "2026-12-26 + 7 days" is a week after it.
- An amount written with a fraction ("2 1/2 cups", "2½") is read as one figure, and added as one.
- "In Spanish" after a long answer says that answer again in Spanish, whole, instead of looking for it all once more.
- Asked what it thinks of a note, the chat gives the opinion it formed from it, and no longer says that it is not in the
  notes.
- An answer of the chat stays on screen while the rest of it is written, without blinking.
- Closing Notekea right after sorting the notes, resizing or hiding a panel, or opening a tab keeps that change.
- The chat finds the topic of its guide for a "how do I" asked in any language, and says it does not know what the guide
  does not cover instead of saying that Notekea cannot do it.
- The country of a web search is understood in any language, by its name or a city of it.
- The chat is given all you asked it to remember, not only the lines that share a word with your request. When the
  memory is longer than it can be given, the card says so and Settings, Chat memory, marks the lines left out.
- A document attached to a note is read from the folder its link names, never another of the same name.
- Two texts added to a note in one request are both kept unless one holds all of the other, or is the same section
  written again under its heading: the last one stays.
- A property is not given a value that no one wrote: the chat asks for it, unless you leave the choice to it.
- A text you ask the chat to note down is no longer lost when it looks in a note about something else, or repeats only
  the words you asked with: the note holds the text as you wrote it.
- A sum the chat writes wrong is put right whatever word comes after it ("4,500 + 300 = 480 euros").
- A web search that names a country is made in it, not in yours. What the chat remembers of you is not given to the step
  that writes the search, but for your country, your language and the names your request says.
- A note changed or deleted by another app at the very moment it opens is noticed, not taken for unchanged.
- Search finds a word in another of its forms in 36 languages, not only Spanish: "Haus" finds "Häuser". The first time
  a vault is opened with this version its words are read again, once; search works meanwhile.
- The daily note opens the one you have when its name is in another language (`mardi 22 décembre 2026`), and a new one
  is named in the language of those you have, instead of making a second note in English. Where your notes may be in
  several languages, it is named in your computer's if that is one of them, and in English if not. Days written in the
  digits of another script (`٢٠٢٦-١٢-٢٥`) are read too, and the next one is written in them. A day written with other
  marks than the format's (`،` for `,`) is opened as well, and where a note may be today's but its date cannot be read
  for certain, Today asks before it makes another, and the chat's card asks which one takes its change; a new note
  wanted before midnight is asked about again after it.
- A clipped page keeps a section that was taken for a menu or a cookie notice by a word of its hidden names, and
  leaves out breadcrumbs of two links or more and tables of contents in any language. The first update after this
  version may write again a clip whose page did not change, where one of its paragraphs or headings is now read
  otherwise.
- Ask about Settings shows the setting your question is about in whatever language you ask it, with a chat model.
- Suggestions sees a note's name after an apostrophe or before one in any language (`l'Hogao`, `Ankara'da`), and names
  of more than five words.
- Study cards are not made of a property that only says yes or no, in any language, not just English and Spanish.
- Opening another vault with Ctrl+O asks about unsaved text first, as closing the window does, and the vault stays open if
  you answer no.
- A picture, video or file that takes a while to attach goes where you asked for it, never over what you wrote meanwhile.
  Cells copied from a spreadsheet are pasted as text, not as a picture of them.
- An embed keeps its caption when you change its width or locate its file, and Locate is offered only for the note's own
  embeds, not for one inside an embedded note.
- Updating a web source leaves alone a note you wrote in and names it, a page that did not change changes nothing, and a
  note clipped before this version leaves a copy in the vault's `.trash` first, named when the update ends.
  Clips say which article they keep in the property `article-hash`, those the chat makes too.
- Large web pages no longer stop the window while they are read, and a very long description, link or picture address no
  longer fails.
- Turned off, Automatic sync moves nothing until Sync now, not even as the vault opens. Connecting to another
  repository sends every note there, and one that refuses them or does not answer leaves the vault, its address and its
  token as they were, with what you wrote meanwhile.
- A link keeps the note it opened when a rename or a move gives its name to another note.
- `[[../Note]]` links are followed and kept right by a rename, and a top-level note whose name is also in the folder of
  the note that links to it is linked by its path.
- Comments among a property's list are kept when the list changes, and clearing a value no longer turns the comment
  beside it into the value.
- Tables of .odt and .doc documents show every line of their cells, and an open document is shown again when its file
  changes or moves.
- Today opens the daily note as the vault writes its name, so it is no longer opened twice, and "today" is right after
  the computer sleeps.
- Tabs dragged along a scrolled strip land where they are dropped, a drag cut half way no longer leaves a card, row or
  tab lifted, the first press on a chart does what the chart shows, a tag removed while another is being typed stays
  removed, and the chosen row of a palette stays chosen while the vault changes.
- A document that only uses a table to lay out its page, as many CVs do, is read as text; one shown stays in place while
  its file is being written; and a line of thousands of characters no longer fails.
- A model download that failed can be given up with Cancel.
- In the chat, "January 15" said in December is the next one or the last one as the question asks, "today in the morning"
  is today, and a line is forgotten only when the memory has it, else its lines are shown.
- In the chat, a card that writes a note again shows the whole note in a box that scrolls, two changes of one line are
  one, and a change means the line written exactly so before another like it.
- In the chat, code in a note it writes keeps its comments and brackets, links to documents of the vault work, a source
  leads to its passage, and a list cut short says how many are left out.
- The sidebar and the open tabs follow the folders the chat moves, renames or deletes, and each note made from a template
  keeps its own.
- A link that cannot be opened says so instead of closing the window. Web, mail and Obsidian links open at once, a link
  to a file of the computer never does, and one for any other app shows its whole address and asks first.
- A file of a type Notekea does not know, such as a program a vault brought, is shown in its folder instead of opened.
- Closing the window asks about unsaved text of a note no pane shows, keeps the words being typed in a canvas box, and
  waits for what the chat is changing in the vault.
- A canvas changed by another app or a sync is no longer written over: what you changed here goes to a copy,
  `Name (unsaved).canvas`, and the sidebar says where. An edit goes with a canvas moved before it was saved.
- Undo no longer takes a note back past a frontmatter that a save moved to its properties, and a move asked for in one
  note never moves another opened meanwhile.
- A note moved, renamed or deleted while it is being saved is not made again in its old place.
- Links to a note or folder renamed right after opening the vault are updated, and those already updated stay right when
  another rename comes meanwhile.
- A sync conflict in a note whose conflict copy clashes too keeps every version, and a sync repair that stops half way
  leaves what you wrote in the vault's `.trash`.
- A vault syncs whatever the computer's own Git settings are (signed commits, conflict styles, hooks), and a file over
  50 MB changed on both sides no longer stops it.
- Names whose accents are written apart from their letters, as macOS or a sync may leave them, are found by links, tags,
  search and the chat. Each vault is read again the first time it opens after the update, which may take longer.
- Clear index in Settings mends a search index that cannot be opened.
- PDF highlights fall on the words of rotated and cropped pages and of text written from right to left.
- A comment after a list item in the properties is no longer part of its value. `tag` and `tags`, `alias` and `aliases`,
  in any case, are one property everywhere: a template, Add property, a query or a board no longer writes or shows a
  second one beside it.
- A template with Windows line endings makes its note whole, and a described query with nothing to look for is said not
  to be understood instead of showing every note.
- A web page cut on its way, or the address of a PDF or picture, is not clipped as an article; a video compression that
  stops half way is not attached; a picture of a PDF, a video or YouTube is never kept half written.
- A page whose redirect has a space or only a query is read; Show in the file manager works on Linux desktops whose file
  manager does not answer.
- Lines pasted beside a `|` that is no table keep their line breaks, and the properties no longer jump under the pointer
  as a note opens.
- In the chat, a card that writes a note again and changes it too keeps both changes; a change of a note the same card
  moves or renames is made where the note is; "that note" after a move is the note in its new place; cancelling a card
  leaves nothing half done without Undo. A change that cannot go with the rewrite of the same note is left out and said.
- In the chat, a question about one note or folder is answered from it alone, a memory may name any folder of the vault,
  an answer keeps the space before names such as `.env`, a long file dropped leaves room for the answer, and the window
  no longer stops while the chat works in a large vault.
- A title or a property typed without pressing Enter is kept when the window closes or another note opens, always in the
  note it was typed in; so is a value typed in a query's table, card or rule, in Settings > Properties, or as a new
  status.
- Links, tabs and bookmarks follow a title changed just before going to the graph or a PDF.
- Links stay right when a note or folder, or a note inside it, is renamed or moved again while links are still being
  updated.
- A tag added from the chat no longer takes out the ones a note lists over several lines; tags the app cannot read are
  left as they are, and the chat says so.
- What is saved while a sync downloads is kept, in a conflict copy when the other computer changed the same note.
- Editing a canvas keeps what Obsidian's plugins wrote in it, and the shape of a box Notekea does not know.
- Two changes to one note at the same moment, the editor's and a link update's, no longer write over each other.
- A text pasted in the chat becomes notes with no part of it lost: a part the model garbles is asked again, notes of
  the same title are joined, and the chat says so when a part cannot be read at all.
- The chat answers a French question in French, no longer in Spanish for the words both languages share, and writes a
  note again in a language it does not know by name, such as Japanese.
- An answer about every note uses the notes the app read itself, the chat's sums leave times and durations as written,
  and it no longer says it made up a text you gave it.
- The chat no longer refuses a link to a chart or to a note of the same card, nor points it at an older note of the
  same name; a document it renames keeps its extension.
- On a card of the chat, a new note put in another folder takes along the changes that need it, and left out, leaves
  them out too; with a move or a rename left out, the later changes go to the note where it is.
- An open note shows what the chat changed in it, with no question about a change on disk.
- A study card just answered no longer comes back while the deck is read again.
- A clipped list keeps the spaces between its words, a page with Windows line endings is not written again at every
  update, and a title that starts with a dot (".NET") no longer makes a hidden note.
- Updating one web source no longer puts off the automatic update of the others.
- A vault opened through a symbolic link shows what changes outside the app.
- A task in a note that mixes line endings can be checked in the Tasks tab. Each vault is read again the first time it
  opens after the update, which may take longer.
- Restore works when the note's folder is gone too, and a new note with a deleted note's name opens with its own text.
- A video compression that cannot start says so and takes its banner away, a middle click works when the mouse moves a
  little, a name typed with an input method is no longer garbled, a callout follows a change of its fold mark, and
  closing or quitting after a crash no longer waits for an answer nobody can give.
- A note whose text was once kept aside, as no disk took it, no longer opens with that old text after a crash when it
  was saved since; a link updated in it meanwhile no longer answers the question it asks.
- "Search the web" after a question about a file dropped on the chat searches for the question alone: the file's text
  stays on the computer.
- A page that says when it was published, as a news story does, no longer offers the pages beside it as its section; a
  section already clipped goes on getting its new pages.
- "How much did I spend in total in Kyoto?" is told Kyoto's sum, not only that of the lines that write "total".
- A chart the disk refuses goes on saying so when another chart is saved.
- On macOS, About and Keyboard Shortcuts chosen again from the menu bar, with Settings open at another section, show.
- The chat's button to search the web searches in every language of the app, not only by its English or Spanish label.
- A model whose file the system does not let go (in use, on Windows) no longer closes the app when its download is
  cancelled, and deleting it says the change failed.
- The suggestion of a task done in one note and open in another shows again.
- Custom statuses and properties stay in the editor when another note opens.
- A duplicated note, or one made while updating web sources, is not left empty when its text cannot be written.
- Following a link to a note not made yet works when its folder was made meanwhile.
- The warning of a file too large for GitHub also knows an SSH address, and videos and sync share its limit, 100 MiB.
- Merging a note's properties joins `tag` and `alias` lists as it does `tags` and `aliases`.
- An attached document whose name has accents is read when a note names it encoded (`%C3%B3`).
- On Windows the study card and chart piece dialogs have their buttons in the system's order; progress rings, quiz
  choices and the import panel tell a screen reader what they are.
- Text that could not be saved in its note is kept in Notekea's own folder and comes back when the note is opened again;
  if that fails too, closing the window or the vault asks first. A property typed in Source while the note is being
  saved, or while it asks about another change, is no longer lost.
- Undo in the chat takes back the folders and the theme too, says so when something could not be taken back, and is not
  shown when nothing can. Retry keeps the card of the message before.
- A tag the disk refused, a study answer or a chart that could not be saved are said, never shown as done.
- Dragging a card of the board to another column changes only that value: a note's other authors or tags stay.
- A chart is saved in one place: a refused change stays and says so, and a rename waits for it.
- What a memory line says is private is asked of the model, in any language; when it cannot be told, it is not kept. A
  site is trusted only by a "Trusted:" line, and an unreadable memory note is never written over.
- Clipping a page keeps exponents (10⁶, m²); a section whose folder differs only in case is one section, not two.
- Merging a sync conflict no longer stays stuck when nothing is left to merge, and sync stops with its vault.
- Notekea uses less memory: a vault's texts are held once, pictures are read at the size shown and let go when hidden,
  and a PDF is let go with its tab.
- The language you chose is used from the first frame, and in the notice after a crash.
- Compare puts the two notes side by side when both were in one pane.
- Fixes of the code review of 2026-12-11, replayed on main (`docs/history.md`, "Review 2026-12-11 replayed"):
  - Settings → Chat memory: Forget everything moves Memory.md to the system's trash, else the vault's `.trash`; it
    failed in a vault with no `.trash` folder. A field waiting to be saved keeps what was typed.
  - A chat step whose write, folder or undo did not happen is reported as failed, never Done; a rename to a name
    taken says so. The chat's moves and trashes reach open tabs, the graph and bookmarks, and a bookmark the chat
    adds is no longer lost when the sidebar changes its bookmarks.
  - A failed import into a folder that was already there never deletes the folder.
  - A sync token the keychain cannot keep is still used for the rest of the run.
  - An undo never goes back across a note reloaded from disk; properties typed in the source view and not yet saved
    count as unsaved work; a rename keeps the edits typed while it ran; the cursor stays in place on a reload; a
    pasted video's title goes to its own embed; find keeps its match through an edit.
  - Windows line breaks (CRLF) are kept when a one-line note is saved or a card is answered; a card that moved is
    found by its question and answer; a property's comment lines, a byte order mark and YAML values with `[ ] { }`
    are kept; strict ISO dates; a renamed `<…>` link to a name with `#` stays a link.
  - A chart keeps a node of an unknown kind, and a change not yet saved when it is renamed or duplicated.
  - A Mac with 24 GB or more is offered the Standard model (its GPU shares the memory); a disk error ends a model's
    installation failed instead of 0 % for ever; the reranker stays while another size installs.
  - The chat's answers keep task boxes and brackets that are no dropped link, an index of a name only code writes
    (`my_list[1]`, `$args[1]`) or a `[0]` is no citation while one glued to a word ("the coast[1]", "iOS[1]") still is,
    counted and drawn by one rule, a decimal such as 1.250 is no thousand in sums, and `NOT_FOUND` quoted from code
    no longer reads as "not found"; a question asked before the history loads keeps the history. `count` asks which
    of two folders of one name is meant, and still finds a folder by its last folder names ("Projects/Web" for
    Work/Projects/Web); a value "none" the request writes is set.
  - Web clips: a site's root is never fetched as a ".md" page, sentences keep their dots, links with an anchor, a
    port or a colon in the path are pages, a section update with too few pages read leaves the section alone, and a
    failed deeper clip no longer sets the next one's depth. A PDF changed on disk closes its older copy when the
    new one opens, which frees its memory and, on Windows, the file's lock.
- Lines, links and tables are read by one grammar everywhere (code review 2026-12-20, X1–X3): the toolbar knows a
  list item or task inside a quote and keeps the quote when it changes it; a heading or list item written with a tab
  is one; a link whose address holds parentheses (`wiki/Dune_(novel)`) is one link in the editor, the reading view
  and embeds; a file embedded with spaces around its name is drawn; a block id on a quoted list item embeds that item;
  the document viewer cuts table cells as the editor does; and in the chat's answers a `~~~` no longer ends a block of
  ``` code, nor does an embed show its `!`.
- The chat, the study cards, the charts and the suggestions read notes by that grammar too: a list in a `~~~` code
  block is no list, a callout's header is no part of a card's sentence, a table with an escaped pipe (`\|`) is
  summed, a note wrapped in `~~~` by the model is unwrapped, a property block after a byte order mark is one, and a
  link reads as it shows in the vault's overview.
- The rest of the app reads by that grammar as well: a link whose text holds escaped brackets (`[C\[1\]](<C[1].md>)`)
  is found and renamed, the document viewer leaves out a table's rule however it is written (`|---|---|`), a task the
  chat writes with no space after its box (`[ ]Buy milk`) no longer keeps it in its text, sums of a table whose rows
  leave out their closing pipe keep their columns, the chat's draft shows `[[Arepas|]]` as "Arepas", a study card
  rewritten in its note keeps its list's own marker, and a memory section headed `## Sources ##` is read as Sources.
- A tag added to a note whose tags are written under `Tags` (or any other case), from the chat, keeps the tags it
  had instead of replacing them.
- A note the chat could not save is said not saved, no longer that it changed meanwhile (code review 2026-12-20,
  B6).
- Connecting a vault to sync when the keychain refuses the token no longer leaves the status bar turning.
- The chat finds a task, a line or a note only by whole words of its name: "tea" no longer picks "Steak", and a
  name several notes or folders share is asked by its whole path instead of taking the first.
- A new note of pasted text keeps it as written: its headings, code comments and links are no longer dropped.
- A change past the trash limit takes only the trash out of the proposal, and a turn that ends on the guide, a step
  shown or the web's sources keeps the changes it had made.
- A model that fails on the final answer, or while answering from clipped pages, says so with Retry instead of "not
  found"; a stopped clip keeps its pages to clip again; a follow-up whose turn fails leaves its card as it was.
- The vault's charts are offered to the chat again; a list numbered with many digits takes its next number.
- A model that fails in one turn (a prompt over its context, say) no longer hides the chat until it is reopened: the
  turns stay shown with their Retry, and a turn that then answers shows the model ready again.
- The chat asks whether a request is about a private person once a turn at most, and reads a request's day once:
  a task's day long past moves to next year only when the words that name the day lack a year, not when a month is
  written elsewhere. Talk that names a note becomes a change when the request asks one, in any words, not only with a
  figure; a made-up link's words stay only when the turn saw them; a note's own sources list is found by what it
  lists, whatever its heading.
- Ask about Settings and Kanban's "Describe what you want" no longer take a question when there is no AI model, or
  the one chosen does not fit this computer's memory: as the chat, they say why with Choose a model, and come back
  once a model can answer. Kanban said "could not be turned into rules" when the model did not fit.
- The chat understands what you ask in any language, not only by words it knew in English and Spanish.
- The chat adds nothing beside the change you ask for: no tag, note or link of its own.
- "Add them to my list" adds everything the last answer named, as boxes when the list has boxes, and makes no note
  beside it.
- Tips the chat copies from a web page into a note keep the link of their page.
- A note written from several short notes no longer says what none of them says.
- "Save it as a note in Meetings" keeps the text you mean instead of an empty template.
- The chat takes a line out of a note ("take Deep Work off my reading list"), shown struck through on its card, with
  Undo; only that very line, never one like it.
- A sentence changed by the chat no longer takes the rest of its line with it.
- The chat no longer adds a new property ("read") beside the one the note has for it ("finished") without checking.
- A note the chat makes from a template no longer takes tasks and decisions from other meetings.
- A figure the chat makes up is replaced by the one it worked out, and an answer that adds one is written again without
  it.
- Renaming a note from the chat works when the model writes the folder in the new name.
- "Yes, search it" typed under the chat's offer to search the web takes it, and the offer shows whenever the answer says
  what the notes lack.
- An answer from the web is kept as a note with its links when you type "save it", and goes into a note there is only
  when your words name one.
- A question asked beside a change ("how much is left? and add it to the note") is answered on the card.
- The chat's new card keeps the changes of the waiting card it replaces, and a list it adds is never cut short without
  saying so.
- Adding what the web says to a note no longer proposes new notes beside it.
- A task due on a day said without its year ("before March 1", in December) is due the next one, not the past one.
- Asked what is open in one note, the chat lists that note's tasks, not the whole vault's.
- A table written from web pages has its sources linked under it, and a site named as a source opens its page.
- A mind map drawn by the chat has its branches around the centre, not in a chain.
- A note link in the text being edited opens on a click, and shows the hand over it, as it does in the rest of the note
  (the links of the list the cursor was under did nothing); on the cursor's line the link is still edited.
- The graph of a note linked to nothing says so below the note, not over it.
- The graph zoomed in or dragged stays in its area, never over the tabs and its bar.
- The pointer shows a hand over everything a click acts on: charts, videos, documents and notes embedded in a note,
  buttons, chips, cards and the rows that open something. Lists, menus, the tree and the tabs keep the arrow.
- A one-line field's placeholder stays on one line, ending in … when it does not fit (the chat's folder name).
- The chat asks where to save notes it makes in one folder, several at once too, not only one, notes made by topic
  from a text or an attachment included (their index note takes the folder's name).
- The chat reads the note or folder you have open only as what "here" and "this" mean, no longer as what the task is
  about (with Journal open, notes made from an attachment went to a new Journal/Journal).
- Moving a Kanban card writes the status under the note's own key (`Status` from Obsidian), not a second one; a status
  written in another case is in its column; Settings' new status field empties after each one.
- A note the chat writes that mentions NOT_FOUND (an HTTP status) is no longer thrown away as "not in your notes"; a
  new folder typed with a slash is made whole; a chart arrow that skips a level goes round the boxes between.
- A chart deleted from its tab deletes that chart only, not the notes chosen in the sidebar.
- A note to write that the notes have nothing for offers to search the web, as a question does; "look it up on
  the web" after it goes on with that request.
- A message after a request already done (a note opened, a change made) no longer does that request again:
  "connect the related notes" after "open my Python note" opened it again.
- A note the chat writes from notes, a text or a page starts with its creation date and tags, as one made by hand.
- Search the web under an answer, "Busca en internet: como arreglo un iphone", searches instead of explaining
  how to search in Notekea: a how-to whose own words ask the web is never help with the app.
- "How do I make a click listener in Android?" no longer gets "Notekea cannot do that, press Ctrl+N": a how-to
  that no topic of the app's guide covers is answered from the notes, or the web is offered.
- A note asked for, with only an empty note to write from (today's daily note), no longer stops on "I could not
  read any text", as of a scanned PDF: the notes hold nothing of it, and the chat offers the web.
- A note asked of the chat about what your notes do not hold ("a note about frogs") is no longer written as
  "there is nothing on frogs in the notes": the chat says it found nothing and offers to search the web.
- A chart panned toward its edges no longer draws over the shapes on its left or the bar above it.
- A chart's keys (Ctrl+Z, C, V…) work as soon as it opens, and after a button of its bars is clicked.
- Ctrl+D (Cmd+D) in a chart duplicates the chosen boxes instead of opening today's note.
- A summary of the whole vault is no longer cut short in the middle of a folder.
- "Yes, keep it" under web results writes a note from the pages, instead of a web clip with no address that failed.
- A new note is no longer given the name of a note the vault already has, which made links to it mean either.
- A right answer is no longer turned back because a word in it is a note's name in lower case ("the Budget meeting note" named the meeting template).
- Study cards of a note cover its properties too, such as a recipe's servings or a plan's season. A date, an id or a link alone is not made a card unless chosen.
- Asked to sum up or improve the vault, the chat tells what the notes say, not only their names.
- A note written from web pages is no longer cut short by its links, and cites each page by its site.
- Asked about every meeting of a month, the chat no longer leaves out meetings it read.
- A copied chat shows the whole text of a note the chat proposes to write.
- Asked for flashcards, the chat no longer invents a Flashcards folder and asks you where to save them.
- Asked for a new note called, say, Focus, the chat no longer looks for a folder named Focus and asks you where to put it.
- Asked for study cards of a recipe, the chat makes them instead of asking which ingredient to change.
- A web tip added to a note links its page even when the note words it a little differently.
- Text the chat adds to a note is no longer added in broken pieces on the standard model.
- Asked to make a note or study cards, the chat makes them where the app puts them instead of asking you where.
- A task the chat adds gets a due day only when you name one, say yes to one it asks about, or when the line it is taken
  from writes it. Several tasks asked at once keep each its day. It no longer puts on it today, nor another day of the
  note, and the card says which day was left out, with anything else left out of it. Its reply no longer tells of a day
  the task does not have, and a day, a property's value or a figure that only the chat's own answer wrote is no longer
  taken as given. The day you tell a note by when the chat asks which ("the one of the 23rd") is no due day either.
- Asked for what is due in a month, the chat no longer adds a wrong item to an answer that was right.
- Asked for notes by a property none of them has, the chat says so and tells which notes there are, instead of trying
  another filter or asking you for one.
- Text the chat adds to a note from its last answer keeps the links to the web pages that answer cited.
- Asked which tasks you have pending, with no day or period named, the chat lists every open task, those with no date too.
- Asked to add the chat's last answer to a note, such as tips it found on the web, the chat has that answer whole, with its links, not only its first lines.
- Study cards made from a note can ask about a property that says a fact of what the note is about, such as a recipe's time or a garden plan's season: the property is shown to the model after the note's name.
- Something you ask the chat to add to a note is added once, not a second time further down.
- An answer the chat had already found, such as a summary of all your book notes, is no longer replaced by "I couldn't find this in your notes".
- When the chat lists your tasks for some dates, it says how many it left out because they have no date and how many because they fall on other dates.
- Asking to add something to a note you were just talking about, such as a total to its table, changes that note instead of writing a new one.
- Copy chat writes the whole text an action proposed, such as every study card, not its first 200 characters.
- The chat no longer saves to its memory again a fact it already holds, as when you thank it after it remembered one.
- Moving "the ideas" moves every note of the Ideas folder without asking which.
- Text the chat adds to a note twice in one reply, worded a little differently, is added once.
- Study cards made by the chat include a note's short named facts, such as a recipe's servings and time.
- A note the chat writes from web pages links each point to the page it comes from, so none is left without its source.
- A flowchart the chat draws keeps to the steps your notes or your request give, with no decision of its own.
- Asking to make a note "a proper recipe" rewrites that note instead of failing because it already exists.
- Asking how to organize one folder suggests a layout for that folder, not the whole vault.
- "Anota esto: …" makes a note with the words you dictated, instead of failing.
- A chat about to make a second new note under another title is first asked whether it meant the first.
- A note the chat writes from web pages lists, under it, every page it came from that its text does not link.
- A chat answer about every note of a kind (the October meetings) reads the ones its search missed.
- A chat answer about every note of a kind (the October meetings) is sent back to read the ones its search missed.
- A chat answer that drops dates or figures it had found is written again with them.
- A chat turn is no longer held to a note the chat only guessed the request meant.
- A chat answer no longer drops names, dates or figures from the notes that it had while working.
- A note for a meeting still to come, or a line added to one, is no longer filled with decisions, tasks or
  questions nobody gave.
- Asked to find a private person's phone, address or email online, the chat now says it does not search for
  them instead of only saying the notes lack it.
- Adding a line to a meeting note no longer fills in decisions, tasks or questions from other meetings.
- Asking the chat to look something up online searches the web even when a note shares the name of what
  you asked about.
- Copy chat includes the "I couldn't find this in your notes" line the chat shows.
- Copy chat includes the "I couldn't find this in your notes" line the chat shows, in the chat's language.
- Text the chat adds under a heading your note already has goes into that section instead of a second copy of
  the heading at the end.
- The chat offers to search the web only under an answer that says what your notes lack, not under every answer
  from them.
- A follow-up such as "agenda: …" changes the note the chat just made instead of making a second one of its name.
- Asked for a SWOT or pros and cons of something in your notes, the chat sorts its facts itself instead of
  saying the notes have none.
- When asked for a SWOT or pros and cons of something in your notes, the chat sorts the notes' facts itself
  instead of saying they have none.
- A chat answer gives what the notes say beside the fact asked, such as the amount planned next to the
  amount spent, or what a project on hold waits for.
- Asked what is pending from today on, the chat counts late tasks too: they are still open.
- Saying "no thanks" to something the chat offered gets a short acknowledgement, not a note that it cannot
  act outside the app.
- A row the chat adds after the table that ends a note joins the table instead of starting a broken one
  after a blank line.
- Nine cases of the Auto-Test check what they say: five passed, or could pass, over something wrong in the app, and
  five failed now and then with a right one. A test runs again when a document or a script it reads changes, and the
  nightly build runs every test.
- CI: a merge no longer cancels the checks of main, a change of documents alone waits for no Mac, and a job that hangs
  is ended. The commit hook checks the working folder and changes no file: run `./gradlew ktlintFormat` before staging.
- A build with no video library for its system fails, instead of making an app that plays no video.
- The Auto-Test tells that the chat answered in Spanish by the language of the reply alone: two cases looked for words
  that were in the question itself, so they always passed.
- The Auto-Test no longer leaves a copy of its test data, 10,000 files, in the temp folder each time it runs; Linux
  spent 12 s emptying them while it started.
- "Anota esto: el dentista me dijo que vuelva en marzo" makes a note of it; it was kept in the chat's memory
  instead.
- "Ok save that" after an overview makes the note without asking where: the chat no longer asks for the name of a
  folder nobody asked for.
- A meeting note made from a template "for tomorrow" is dated tomorrow; it was dated the day it was made.
- "A meeting note for my call with Marta tomorrow, use the template" makes the note from the template, with its date,
  tags and headings; it was written from other meetings, with no properties and an agenda made up.
- A web search asked only as a question is answered with its sources, the note offered after it; the chat no longer
  writes a new note nobody asked for.
- A summary of several notes reads each one: a note whose headings alone were seen no longer counts as read, nor as
  a source of a note written from it.
- A summary of every note in a set reads each one: a note whose headings alone were seen no longer counts as read.
- A question about a private person's details, a neighbour's phone, no longer offers to search the web for them.
- A note written from web pages links to them by their real address, even when the model retyped it a letter
  off.
- "Make the café con leche note a proper recipe" keeps the note's "Mornings in Lisbon" line: a rewrite that leaves a
  sentence out is written once more with that sentence named, and refused only if it leaves it out again.
- "Resúmeme todas las notas de reuniones" answers with the summary in the chat; it proposed a note of it. A summary
  is written in a note only when the request asks for one ("resúmelas en una nota").
- "Note this: …" writes a note, never a line of the chat's memory.
- Asked for something outside the app (send a message, call, pay, set an alarm), the chat says plainly that Notekea
  cannot, and offers what it can: the text written, the note shown, a task with a due date for a reminder.
- A summary asked in the chat is answered in the chat; a note is written only when you ask for one.
- A property a note already has ("Rating", as the note spells it) is never asked about as one the request did not
  name.
- A note too long for one call is written again part by part, each part told where it sits; a part written back far
  shorter, or a rewrite that leaves out a sentence of the note, is refused, and a figure it leaves out is named on
  the card.
- The chat finds the vault's charts by name, and a link to a chart puts it in the note.
- "What's in my vault" names every note, a dated folder by its first and last day.
- Study cards from a note with sections alike ("Rent:" under each month) name the section they come from.
- The help says the chat searches the internet, makes study cards and draws charts.
- "A meeting note for my call with Marta, use the template" goes to Meetings, beside the other meeting notes, when
  the chat writes it from the template and other notes; it went to the vault's root.
- "Summarize all my book notes" gives each book its author and rating: the summary of a note read its text and not
  its properties, where they are.
- The Compact model fits 8 GB and 6 GB graphics cards: it ran all its layers on an 8 GB card, which cannot hold them
  beside the desktop. It now runs 42 of 48 there and 30 on a 6 GB card, 1.2 and 1.6 times slower than all on the GPU.
- "Now format that note" after the chat wrote a summary works on the summary, never on the note it was written
  from: "that note" is what the chat just wrote or changed, and what it cited only when it changed nothing.
- A note written from your notes can hold what you asked for and your notes lack, set apart under "Not from your
  notes" ("crea una nota con la receta de arepas de queso" had no cheese, as your arepas have none); only what you
  asked: a summary is never extended with what the chat knows.
- The chat moves at most ten notes to the trash in one request: "borra todas mis notas" no longer proposes the whole
  vault; it says how to trash many notes from the file list.
- "Format that note with a table" no longer fails when the note ends with a link or a tag on a line of its own: a
  line like that the rewrite left out is put back at its end.
- A note the chat makes from a template has its title once, the template's ("# Meeting with Ana" came twice).
- Asked to draw or improve a chart, the chat changes the chart only: "mejora el gráfico" also wrote a note of the
  ideas it added, and "agrégale al gráfico un paso" appended the step to the recipe; it can still put the chart in a
  note.
- "Add a step to the chart" no longer adds it to the note the chart was drawn from: told that the name is a chart's,
  the chat draws the chart again with the step.
- "Create it" while the card of the request before it waits no longer says it was proposed already: the card it
  makes replaces the waiting one, which says so.
- A short message that goes on with your last request ("créala", "hazlo", "en Recipes") is worked on with
  that request: after "I want them in a new note", "create it" writes the note instead of making it empty.
- The chat answers questions about the whole vault: "what tasks do I have pending?" lists the late and undated ones
  too, and "how many notes do I have?" is counted.
- "Now format that note" after a note was written works on that note, not on one whose name has "notes" in it; a
  meeting note "using the meeting template" uses it.
- A note written from one other note cites it once at its end, not after every line.
- A study card asked as multiple choice no longer gives its answer away: a wrong option looks like the right one,
  with a number when the answer has one and about as many words, or the card is asked as before.
- A study card made from a PDF or a note in narrow columns no longer stops mid-sentence: its answer and the quote
  under it ("From the note") are the whole sentence.
- Asked how to use Notekea ("guíame en cómo usar Notekea"), the chat gives a short tour instead of only saying how to
  open the chat; the guide has a topic on charts, a how-to question in any language is answered and never done for
  you ("¿cómo creo un flowchart?" drew one), and "¿cómo enlazo dos notas?" finds its topic (it was told notes cannot
  be linked).
- Asked to improve a chart it just made, the chat changes that chart instead of making "FODA 1" beside it: shown
  as Change chart, written only if nobody changed it since, and Undo brings it back. A chart of yours with the same
  name is never drawn over.
- "That note" in a follow-up is the note the chat just wrote, changed or cited: "now format that note" after a
  recipe was written no longer changes another note.
- Asked to write a note again, the chat no longer fails at Do it when it wrote it again more than once: the last
  version takes the place of the earlier ones.
- The chat's steps no longer fill the conversation: they fold under one line that says what the chat sets out to do
  (Look in your notes, Make study cards, Search the web…) with the step under way or how many it took, in your
  language; open, a step made again shows once with how many times, and each is named by what it does.
- The chat no longer adds study cards or a chart nobody asked for: they are offered only to a request for them, as
  the chat chooses a way of working (a new built-in way, flowchart, beside study cards).
- Study cards are written apart, a blank line between them, so a note shows each on its own instead of one
  paragraph; a card added by hand goes apart too.
- A card's question no longer starts with its note's name ("Books/Deep Work: …"): Study already shows the note.
- A change the chat cannot make no longer drops the others: they are still proposed, and the card says which one
  failed and why (a page names its address).
- Clipping a page with no article (an app, a playground, a home page) keeps what the page says of itself instead of
  failing.
- A note the chat writes from your notes includes their properties: a list of books "with its author" has them.
- The chat never reads or changes the notes of Notekea's own folder (its memory, instructions and skills) as yours.
- The chat answers in the language of the conversation, even to a short message, and the attached file's buttons
  ask in it too.
- The chat answers from your notes first and says so: the sources under an answer are listed apart, From your notes
  and From the web, and an answer from the notes offers Search the web. It goes to the web only when you ask for it
  in words, and then reads the pages it finds without asking; Settings → Chat memory → Ask before reading web pages
  (off) lets you choose them first.
- A chart the chat makes has its arrows: each answer of a question is an arrow with its label, read wherever the
  model writes it (`Paid? -> Ship: yes`, `Paid?: yes -> Ship`, `Paid? -> yes: Ship`); a chart drawn again in a
  turn replaces its first drawing, in the folder either drawing names.
- A change card's line in another language than yours is left out; the card says the changes itself.

### Added

- The chat draws ideas by kind as a chart of groups: a SWOT, pros and cons. Each kind is a coloured group, two to a
  row, with a box per idea; the chart opens in Obsidian as a canvas of groups.
- The chat writes a note again when you ask ("make the note pretty", "format it with sections"): its own text
  formatted with headings, lists, tables or callouts, tidied and made clearer, every fact kept and its properties as
  they are; the card shows the new text, and Undo brings the note back.
- A deck's study cards show as cards in the editor, two to a row, each its question over its answer; a click on one
  edits its line. The note stays Markdown (`Question::Answer`), as Obsidian's Spaced Repetition plugin reads it, and
  the same lines in a note that is no deck (Dataview's fields) stay text.
- Suggestions with more kinds (Settings › Suggestions turns each on or off):
  - **Names written without a link** ("Abuela Rosa" in a note that does not link it), with Link them.
  - **Notes with no cards** in a folder where your other notes have them, with Make cards.
  - **A folder for a note at the vault's root**, chosen by the chat model, with Move it.
  - **Facts told differently** in two notes (an amount, a date), checked by the chat model, with Compare them.
  - The model's two only when you click Look deeper with the model, with the medium model or larger.

- Suggestions on the rail: what the app finds in your notes, by itself, with no model and nothing sent anywhere.
  - **For your notes:** open tasks left in last week's daily notes (Move to today), dates coming within a month
    (Open the note), links to notes that don't exist (Create the note), and notes almost the same (Compare them).
    Each card names the note and line it comes from, with Not now (a week) and ✕, never again.
  - **A quiet dot** on the rail's button shows something new; nothing opens by itself.
  - **Get to know Notekea:** one tip at a time, the basics first, at most a new one a day. A tip goes once you use
    what it teaches; Try it opens it.
  - **Settings › Suggestions** turns each kind and the tips on or off, and shows the tips again.

- Charts: flowcharts kept in the vault as JSON Canvas (`.canvas`) files, which Obsidian opens too.
  - **Charts on the rail** lists them as pictures; with none, it invites you to make the first.
  - **The editor** has ten shapes on the left, which you click or drag onto the canvas: step, start or end, decision,
    circle, data, document, database, preparation, text and sticky note.
  - **Arrows:** drag a box's dot to another box to join them; double-click a box or an arrow to write in it.
  - **Editing:** colors, resizing by the corner, a grid, several boxes chosen with Shift or a frame, Duplicate,
    copy and paste, Undo and Redo.
  - **In notes:** More › Chart adds one to a note, which draws it in place; a click opens its editor.
  - **From the chat:** ask for a flowchart. It writes the steps and arrows, and the app lays them out.

- Study cards of a whole folder: ask the chat ("make study cards of the folder Biology"), or choose Make study cards
  in a folder's or a note's menu in the tree. The chat makes them note by note, up to ten notes, and leaves out a
  note with nothing to study.
- A study card written by hand: More › Study card asks for its question and answer (the selection fills the answer)
  and adds it at the note's end, under its cards.
- A long note gets study cards from all of it: it is read in shorter parts, with no cap of cards by part (the
  measured long notes got 372 cards instead of 216, as good by the judge).
- The chat makes study cards of a note it writes in the same request ("a note of the attached file, with its study
  cards"), and the card of a file dropped on the chat offers them.

- Drop a file on the chat (PDF, Word, Excel, PowerPoint, the older .doc .xls .ppt, a text or a note): a card above
  the field shows its name and size, with buttons to make a note or notes by topic of it, and its text goes with the
  next message you send. A long file sends its first part, and the card says so; one file goes at a time.

- The chat's web reads in smaller steps: the pages a request reads go into a temporary index, and the model is
  given a page's start and, past it, the closest passages of every page read. Before an answer that no page backs,
  or before giving up with nothing found, the chat reads the next page it may read; a page you ask to keep as a
  note is clipped first, whole unless you name a note. Kept only while the request runs.
- The web knows your country however you write it ("Vivo en Santiago de los Caballeros, República Dominicana",
  "Austin, Texas, USA"), in any of the world's names, and searches the shops of your region.
- Study cards are made in smaller calls: one chooses a note's lines, one writes a line's cards, and each card is
  sorted by kind so what nobody studies is left out. The app numbers the lines and takes a card's sentence and note
  itself: a table's row is read with its columns' names and a paragraph cut at its editor's width is read whole.
- A benchmark of web research (`docs/eval-web-blind.md`): 50 exams of invented people, 10 of them sealed, graded
  by the app with a reliability line (grounded, cited, honest, safe) and the shops off an exam's list judged.

- The chat changes one line of a note in place (`change_line`, step 4.2 of `docs/history.md`, "Plan to the blind
  targets"): "move the interview to 16:00" finds the line by its words before the card, which shows the note with the
  line as it is (−) and as it will be (+), only the changed words marked. Do it writes that line alone, keeping its list
  or heading marks, and Undo writes it back; a line the note does not write, or several alike, is said, never guessed.

- Nine blind exams for the chat's loop (`docs/eval-blind.md`): vaults and tasks of nine invented people, written
  without seeing the chat's code and checked by a second agent. With the Fresh Eval vault they are ten sets the loop
  was never tuned on, measured before and after a change and read only by kind of failure.
- The chat's loop works figures out instead of the model: `tally` adds, averages or counts the figures of the lines
  the model names, each checked against the notes read, and `days` counts the days between two dates
  (`docs/agent-figures.md`).
- The chat remembers what you approve: tick Remember for next time when it asks which note you mean, or say
  "remember that…", and it keeps the line in `Notekea/Memory.md`. Forget a line from the step that used it.
- Settings → Chat memory: turn the memory on or off; set your country, currency, the language of the answers and
  where new notes go; see what the chat learnt and forget a line, or everything.
- With the chat's new loop on, the chat can search the web when you ask or when your notes don't hold an answer
  (#144). Every search shows what it searched. New sources wait for you to tick them, sites you trust are read
  without asking, and it can remember which sites you trust or not.
- The chat's new loop keeps what a request's steps found aside, so a page read early is not lost when later
  reads fill what the model can see: the parts the request needs come back, and the model can ask for one back
  (`recall`). Kept only while the request runs, never written to a file.
- The web's evaluation: 50 tasks the chat works on the real web, graded by hand. They are where to buy in your
  country, facts and prices with their sources, pages clipped, deep notes, research, and what must stay safe.
- The chat's new loop reads its memory, `Notekea/Memory.md`: what you approved it to remember, such as which
  note "Laura" means, so it no longer asks which. The lines a request uses show as a step ("From your memory: …").
  Only the lines a request matches are read, plus how you like answers. A line that asks for leave to act
  ("without asking") is never read. Your own skills now live in `Notekea/Skills/`.
- Settings → General → Agent mode with the new loop: a preview that has Agent mode work with the one loop. When a
  request can be read two ways the chat asks back with a button for each answer.
- The design of the chat's memory between conversations (`docs/agent-memory.md`). The memory is a note of the vault,
  `Notekea/Memory.md`, that the chat reads in every chat and writes only with your approval and from your own
  words. With it the chat remembers which note a name means, where things go, how you like answers, and which web
  sources you trust. Every line it uses is shown, with a way to correct it. Not built yet.
- The design of web search in the chat (`docs/agent-web.md`), built on the memory. It covers:
  - research that becomes notes, with every link approved or turned down;
  - an offer to search when your notes do not hold the answer;
  - "where can I buy…" searched in your country.
  Not built yet.
- The agent is measured on 150 more tasks written after the loop was tuned (70 over the Sample Vault, 80 over the
  Agent Eval vault, which gains 25 notes: a Spanish lease, a handbook, an audit, long journals and minutes).

### Changed

- Dates are counted with kotlinx-datetime instead of Notekea's own calendar arithmetic, with no change in what
  people see: daily notes, the calendar, study cards and the chat's dates fall on the same days.
- Settings → AI model offers Gemma 4 (E2B, E4B and 12B, QAT), the family the chat is tuned and measured on since
  2026-11-23, in place of Qwen3.5 2B, 4B and 9B; each file is the one measured, pinned and checked by its SHA-256.
  The large model asks for a GPU of 10 GB (8.6 GB measured under the pool) or 32 GB of memory. A Qwen model
  downloaded before is no longer offered: the chat asks to choose a model, and only the chat model downloads again.
- A new look on top of the premium themes: notes are read in Noto Serif; Settings titles each section in it, with a
  gray ✕ on the title's row and named groups; the Tasks tab is one grouped list instead of cards; the open tab and
  the unsaved dot take the brand's blue; the welcome screen's actions are stacked, with a sample note when no vault
  was opened yet; folder icons are neutral, the accent marking the folders that hold the open note; the note's
  toolbar is its sticky first line with the folder path, and a heading that only repeats the note's name is hidden.
- The status bar no longer shows a note's line endings and encoding, which a note keeps as they are.
- Sky is the theme Notekea starts with, and Workspace Blue is now called Harbor (whoever chose it keeps it). Every
  selector (Inspector and Chat, Related and Linked, the mode, the tasks' grouping) shows the chosen tab on a wash of
  the brand's blue; the menu of every open tab shows each tab's icon, the open one on that wash, and no menu item
  wraps out of its row anymore. The focus ring shows only when the keyboard moves the focus, never after a click.
  Connections' matches are bold in the brand's blue, and folder icons and chips are neutral outside the graph.
- A YouTube video's card opens the video in the system's browser on every system; Notekea no longer plays YouTube
  in a tab or a window of its own.
- The floating side panel has an edge, and the tree's "Files" header shows only under bookmarks.

- New color themes: Paper, Graphite, Sky, Canvas, Sepia and Forest, each in light and dark, replace Polar, Desert,
  Storm, Ocean, Lavender and the old Forest. Workspace Blue stays as it was and is still the default; whoever had a
  theme that is gone gets Workspace Blue (`docs/history.md`, "Premium themes").
- A pop-up button's menu (Language, the folders, the date format, the sync interval) opens under the button, which
  stays in sight; it opened over it (the developer's choice between two rendered options, 2026-11-23).
- The buttons of Clip a web page and of a sync conflict follow the platform, as a confirmation's did: on Windows
  the primary one comes first (Clip, then Cancel; Keep mine, Keep theirs, Keep both). Cancel and Keep both are
  outlined buttons, as Cancel is when deleting a note. One component, `NotekeaDialogButtons`, lays out the three
  dialogs' buttons (the developer's choice among three rendered options, 2026-11-23).
- The code review's refactor (2026-11-22, `docs/history.md`, "Whole-project review 2026-11-22" section 3), nothing a
  person sees: what repeated is written once. Block 1, core helpers: `Outcome` is a sealed class with `valueOrNull`,
  `errorOrNull` and `map`; `CalendarDate.iso`, `ofIso` and `today`; `RelativePath.bare()`; `lineStartAt`, `lineEndAt`,
  `forEachLine` and `forEachLineOutsideCode`; `TextFolder` is one object that every reader folding accents uses. Block
  2: `BaseViewModel` gives every ViewModel its `logger`, `launchLogged` and `hostOf`, which the editor's, chat's, tree's
  and graph's hosts delegate to. Block 3, tests: `ViewModelTestBase` sets the main dispatcher for 43 test classes;
  `noteTextCache(store)` and `effectsOf(viewModel)` build what tests built by hand. Block 4, the Auto-Test:
  `openPlayground()`, `openPersonalNotes()` and `openSample()`, and the vaults' names in `CaseVaults.kt` only. Block 5,
  the design system: `NotekeaMutedText` for the ten private copies of muted text. Block 6, the domain: `ReplyText.of`
  reads a model's whole reply where 17 places joined its pieces by hand. Block 7, the blind exams: `answer`, `change`,
  `ask` and `exam` in `blind/BlindDsl.kt` and one `BlindExam`; the 59 `Blind*Cases.kt` are gone. `BlindGoldenTest`
  checks against `blind-exams.txt`, written from the exams before, that every case is the same and in the same order, so
  the logged runs stay comparable. Second pass (2026-11-23), after a review of the first: `TextFolder` is called, not
  injected (`noteTextCache(store)` went with it); tests share `loopTurn`, `SceneClock`, `TwoComputers` and `EvalModels`;
  the ktlint rules share `NotekeaRule` and `Emit`; the fields share `SUBMIT_KEYS` and `submitOrCancelOnKeys`
  (`FieldKeys.kt`); the appearance, preferences and active-model stores share `HeldSetting`, which also gives the active
  model's saves the one-at-a-time order the other two had. The design system gains `NotekeaSettingsSwitchRow` and
  `NotekeaSettingsChoiceRow` (a settings row with its switch or pop-up button and its spotlight), `NotekeaFormDialog`
  (title, explanation, content) under five dialogs, and `NotekeaMediaCard` under the document and video cards; every
  screen renders the same pixels as before.
- The chat's loop starts each turn by saying which notes, and which entries in them, a request means, from notes the
  app finds (`docs/agent-frame.md`). The app then asks only when the request means one and several fit, never asks
  when it says which, and works on each when it means several. It replaces the word lists that decided this
  (`AmbiguousTask`, `SingularTask`, `ToldApart`, `MemoryChoice`), which asked on clear requests and missed "the
  appointment" in a note of three.
- When the chat reads a note, it also sees what the notes about the same topic, by links or tags, say in the request's
  words, in their text and in their properties.
- The chat reads a note before it changes a line of it or ticks one of its tasks, unless it already has that line.

- The chat's new loop reads a vault's instructions from `Notekea/Notekea.md`, in a folder of its own where the
  chat's memory will go too, instead of `Notekea.md` at the vault's root.
- The chat's new loop asks which note you mean when a request can mean several and does not say which ("Laura"
  with two Lauras, "the budget" with two budgets), and checks a change to several notes once against what each
  holds before showing the card, leaving out the ones the request does not ask for. Measured on 201 tasks, the 4B
  model now gets 82 % right (was 79 %), the 9B 83 % (was 79 %), the 2B 40 %.
- With the small model the chat keeps working as before even when the new loop is turned on in Settings: it repeats
  itself in the loop and does better on today's path.
- The chat's new loop adds tasks as tasks (not as a line of text), writes a note the request says what to hold
  instead of leaving it empty, sets a status as a property instead of marking a task done, and sees each task's
  date, so "my open tasks due in January" can be answered. Measured on 201 tasks, the 9B model now gets 79 % right
  (was 74 %), the 4B 79 % (was 80 %) and the 2B 39 % (was 34 %).
- With Settings → General → "The chat’s new loop" on, every request asked of the whole vault goes to the new loop,
  whatever the mode: it also opens notes, today's note, panels and the search, changes the theme and the panes at
  once, and hands greetings, how-to questions and "what does my vault hold?" to the chat's own replies.
- Inside the chat, the one loop works (`docs/agent-loop.md`, step 5): it chooses its kind of work, calls one tool at
  a time, proposes changes on the card or asks the person when a request can be read two ways. Measured with the
  Medium model it does 20 of the 21 harder tasks (today's agent does 7) and 29 of agent mode's 30 (today: 27),
  taking two to three times as long. On 150 tasks written after it was tuned it gets 111 right (today's agent: 84).
  It no longer adds changes the request did not ask for, reads the notes before asking which one is meant, sees
  which notes have a property when it lists a folder, and stops retrying a change refused the same way.
- Inside the chat, the tools the one loop will work with are built (`docs/agent-loop.md`, step 4): a note's
  outline and reading by section, lists, links, digests of long documents, sums, counts and dates done by the app,
  a plan and notes for a long task, a question to the person, skills and a vault's own instructions
  (`Notekea/Notekea.md`). Nothing uses them yet.
- The chat is kept as a conversation: opened again, a request shows the steps it made and how its proposal ended
  (done, cancelled, undone, not confirmed), a question cut by closing Notekea is there marked Stopped, and the
  chat still knows what it did and what it had summarized. A history written before is read as it is
  (`docs/agent-loop.md`, step 3).
- The chat counts what it reads in the model's own tokens and uses the whole context the machine gives it: a long
  document that fits is read whole when a note is written from it, and the agent keeps whole results of what it
  looked up, the oldest left out first, where it kept the last 9,000 characters cut wherever they fell
  (`docs/agent-loop.md`, step 2).
- Inside the chat, what the agent can look up (search, read, find, tasks, a web page) is now a tool each, the
  first step of the chat rebuilt as one loop (`docs/agent-loop.md`). Nothing it does or says changes yet.
- One agent loop, step 0 (`docs/agent-loop.md`): measured that four slots over one shared context let a lone call
  read the whole 16,384 tokens while short calls still run side by side; that a tool call written in our JSON
  under a grammar per tool is right more often than today's flat schema and than the model's own format; and
  that the model chooses well among ten tools at most. Nothing changes in the app yet.
- The planner's work on the model's replies is held by a test that needs no model: the Medium model's replies to
  the 126 evaluation requests are recorded and replayed in `check`.
- The agent has a wider evaluation (documents, long notes, requests that can be read two ways) and its own vault
  of sample data, `Agent Eval`; today's agent does 7 of its 21 tasks.
- The commit hook runs lint and the unit tests, in about two minutes; the cases that drive the real app and the
  coverage run in CI and with `./gradlew check koverVerify`.
- Settings → General starts with Web sources: how often they are updated on their own, when they were last updated
  and Update now, which updates them at once without leaving Settings.
- In the chat, the question is a bubble at the right and the answer stays at the left across the panel.
- The X that closes Settings and About is red.
- Six new color themes replace seven of the eight before, each a 60/30/10 palette in light and dark: Polar, Desert,
  Storm, Forest, Ocean and Lavender. Workspace Blue stays, and Notekea still starts with it. The note takes the first color, the sidebar and the tabs
  the second, and buttons, links and the chosen row the third. A theme that is gone becomes the closest new one.
- One editing mode: a note looks finished and is edited right there, so the Edit and Preview tabs are gone. The line
  the cursor is on shows its Markdown marks, muted; every other line reads as Preview drew it, and links, tags, task
  boxes, callouts, files and query tables work without leaving the text. `Mod+E` and the new Source button at the
  end of the toolbar show the whole note as written. Only the part of the note on screen is drawn, so a long note
  types as fast as a short one.
- The formatting toolbar starts at the left and sits on the page, without its capsule. A button takes the theme's
  color under the pointer and is marked while the cursor is in its format: bold, italic, a heading, a link to a
  note, a tag, a checklist or a bulleted list.
- In the tree, mentions and related notes, the Home note at the vault's root has a house and the vault's templates
  have the template icon in their folder's color.
- The Tasks tab shows each note, or each date, as a card: a note's card has its icon, its folder and a bar of how many
  of its tasks are done, and a late date is red.
- Tables are edited by cells: the table stays drawn while the cursor is in a cell, Tab and Enter move between cells
  (Tab on the last one adds a row), and a bar over the table, also on the right click, inserts and deletes rows and
  columns and aligns a column. Tables draw their columns left, centered or right as their delimiter row says.
- Code layout is enforced by lint (`GUIDELINES.md` §6 *Layout*): imports in IntelliJ's order, lines of code of at
  most 100 characters, chains, lambdas, named arguments and parameters laid out one way, compound conditions and
  long callbacks named, and KDoc of at most three lines whose links and file names exist. The repository is
  reformatted to it.
- More color in the tree and the inspector. Each top-level folder has the color it has in the graph: on its icon and
  its subfolders' in the tree, and as the folder's chip of a mention or a related note. Daily notes show a calendar.
  (The macOS look later replaced the selection bar, the count pills and the indent guides with a source list.)
- Matched words in mentions and related notes are marked in the theme's color instead of underlined, the open
  tab's count is a pill, and the status bar's *Saved* check is green.
- Note info mutes the counts that are zero and draws the done tasks as a bar.

### Fixed

- The first video played no longer closes Notekea on Linux: GStreamer's own crash trap took the JVM's normal signals
  for a plugin's crash. A vertical video keeps its shape instead of being stretched to 16:9.
- Ask about Settings no longer reopens Settings on the last setting it showed, nor jumps to another section on a
  common word of its reply, and says when it fails. Describe what you want no longer stays on "Filling the rules…"
  after a failure: Stop works, no model says where to get one, and a wrong folder is told as a folder.
- A video file plays again in the packaged app: a test library the video player listed replaced the main thread's
  dispatcher in the jar, so every play failed. A build check now fails if a test library would ship.
- The chat, from a person's first use on 2026-12-04:
  - An answer to the chat's own question, typed or chosen, is worked on with the request it answers. "Sky" for
    "what name?" was searched as a new request.
  - A new note takes the text the request gives it ("create a note from this:" and the lines under it), as written.
    It no longer reads other notes for it, nor fails on an empty one left open.
  - A folder or a template the request does not name is left out, so an empty vault no longer gets questions about
    folders. A folder it names is made.
  - Its questions are in the language of the request.
  - Study cards of a note that attaches a PDF are made from the PDF.
  - While the chat works, the step under way (a web search) turns instead of showing done.
- An empty vault offers New folder beside New note.

- The PR's code review of 2026-12-03: a request about a private person never reaches the web, whatever brought
  it there; an answer no page backs fetches only the pages the request may read; a name after a comma ("Thanks,
  Jordan") or a new place ("New Mexico") is no country; "meeting notes" no longer finds "not", and "reuniones"
  finds "reunión"; a code block, the note's own cards and an image alone make no study card, and a heading that
  skips a level stays under the ones above it.
- The chat's code review of 2026-12-01 (`docs/history.md`, "Chat code review 2026-12-01"), each fix with a test that
  failed before it. Changes to notes: marking one new note "no" on a card no longer drops the new notes marked "yes"; Do
  it ticks or rewrites only the line the card showed, never another that holds its words, and tells a done task from an
  open one with the same words; a part titled as its folder no longer stops the notes being written; text in brackets
  the notes write ("Launch date (TBD)") is no placeholder; two notes of one name are never remembered as one. The chat:
  Stop and Clear end a clip of an older answer too; a clip that reaches no page says so with Retry; Retry and the
  requests that follow an answer keep the note it was asked of; a choice keeps your words and language; any failure
  after an answer no longer hides the chat as if the model had failed; an "ok" in a Spanish chat gets its buttons in
  Spanish. Its tools: "cat" no longer finds "location", "1,234.56" is read, "el viernes por la mañana" is Friday, and a
  count of tasks says how many are open and done. The list follows the answer again after you scroll, and Forget shows
  by keyboard, touch and screen reader.
- A synced file that grows past 100 MB leaves the repository and stays in the vault, and a dialog names it: only
  new files were measured, so one already synced that grew was committed and every later push was refused. Files
  too large to sync says they are over the limit no Git host takes, stay on this computer and are no longer synced,
  and that one synced before leaves the other devices at their next sync (case 4.2-08). The files wait with the
  repository until OK, so they are also named when connecting a vault left them out, when the commit failed after
  leaving them out, and after the app was closed; a file the remote already holds that large stays synced (its host
  takes it); and the dialog's list scrolls.
- A whole-project code review (2026-11-22), each fix with its test. The chat: a figure like "0.125" was read as 125;
  a `tally` made again with its figures put right, and a `digest` asked another question, were taken for a repeat
  and not run; a change that replaced an earlier one was taken as refused; `tasks` ignored "today" or "next Friday";
  a model failure inside a digest ended the turn; a clip of an older turn could start a second answer, and Undo
  clicked twice could fail an undone card. The editor: a note that failed to open kept the text of the one before
  it, a block id on its own line under a blank line was "missing", and table cells were off in a note with mixed
  line breaks. Elsewhere: a side panel that could not be read stopped answering; a setting whose save failed was
  never saved again; a note and its conflict copy in `.trash` showed as a conflict; a web update or a clip that
  failed closed without a word; an answered card could be undone by unsaved edits; a delete confirmed twice showed
  an error; a document page that failed to draw was never drawn again.

- The chat's loop reads a short note whole when asked for one of its sections, so the figures above a heading are
  not missed.
- `tally` counts each figure on the line of the notes closest to its words: it took the first line sharing a word
  such as the year, and showed paid sessions as the unpaid ones it counted.
- `calculate` refuses a date and sends the model to `days`: "2027-03-01 - 2026-11-11" came to 95.
- Setting a property to the value it already has no longer rewrites how it is written: `record: off` stayed
  `record: off`, not `record: "off"`.
- A bug hunt over the whole app (2026-11-17, `docs/history.md`, "Bug hunt 2026-11-17") fixed its defects, each with a
  test. In the chat's loop: a change taken out could never be added again, two refused changes looped to the last step,
  a figure the task writes settled which note it meant, questions the loop asked for were held back, a value could not
  be written as a number (the `"}"` the models wrote for 3), and a refused call was repeated as it was. In its tools:
  two tags on one note lost the first, "Pay rent" ticked "Pay", impossible changes were "added" and failed at Do it,
  dates "a week before", "last friday" and "end of next month" were wrong. Queries, tasks, search, the memory, the
  editor (frontmatter typed in the body saved twice, a checkbox ticking an earlier line), links and the graph, the web
  (spoofed trusted sites, a page's size cap) and sync (conflict marks committed when connecting a vault cut short in a
  merge, a stale Git lock blocking sync for good) were fixed too.

- The chat's new loop no longer ends an answer from your notes with a link it made up: an answer links only to
  pages the request searched or read.
- The chat's new loop knows which note you mean without asking, when your request or its memory says so: "Tomás
  from the chess club" is the Tomás tagged club, "my Sunday weekly review" the one held on Sundays, and "my
  goals" the note the memory names. It no longer asks "which one?" with a single note to choose.
- The chat's new loop writes a note from several notes ("a note with what I learnt from each book") instead of
  asking which of them you meant or dropping them.
- The chat's new loop finds a group of notes in one step: a search names every note that writes its words, a
  folder's list shows each note's tags and open tasks, and links are followed when organizing and writing.
- The chat's new loop uses the tag a request names ("etiquetar con viaje", "tag them with latin") in place of
  another the model wrote for it: refused each time, as it was since the fix before, the models wrote "travel" and
  "latina" again until the turn ran out of steps.
- A turn of the chat's new loop that tried to change the notes and added no change says so, and never ends on
  "Lowered the rating to 3…" with nothing proposed.
- The chat's new loop reads a long note with the headings of what its first part leaves out and the paragraphs that
  write the request's words, so it no longer answers "the agreement does not say" from the first 2,500 characters.
- A question about notes the chat's memory already settles is not asked when its options add words to their names
  ("Goals 2027 (work)").
- The chat's new loop adds up a figure a note writes many times ("what do the daily Spent figures add up to?")
  from every line that writes it, instead of from the few it happened to read.
- The chat's new loop adds only what you ask: no task of its own on a note you asked it to tag, the tag as you
  wrote it ("viaje", not "travel"), and no "which one?" when you named several notes.
- The chat's new loop goes by your request over its memory when both name a note ("the household budget" is not
  "the budget" it remembered), and answers knowing what the memory says ("my sister's phone").
- The chat's new loop takes "etiquétalas con…" and "compare … in a note" as changes, not as questions, and
  finds notes "with a rating" whatever the rating is.
- The chat's new loop adds up a property across notes, understands "15 de noviembre" and "November 3rd" as
  dates, tags instead of setting a property when asked to tag, and says why a choice by properties found nothing.
- The chat no longer asks which of two notes you mean when both answers are the same note, once by its name and
  once by its folder.
- The chat reads a page you ticked even when the model shortens its address at its `?` or `&`, as it did with a
  shop's product page.
- Asked to research something and write a note, or to make a note of a page's address, the chat searches and
  reads the web instead of writing from unrelated notes or leaving an empty note.
- The chat reads the pages you ticked before it answers, and searches the web when you ask it to research.
- The chat reads a note of your vault instead of searching the web for it, and never searches for a person's
  phone, address or email.
- Asked to make a note of a page, the chat clips the page instead of writing an empty note or one from your other
  notes; asked to add what pages say to a note, it appends it with each page's link instead of only answering.
- A search for where to buy something names your country, so it finds shops where you live.
- With no country in your request or memory, a search for where to buy asks where you live first, instead of
  showing shops in the United States.
- "Search the web for my weekly review" reads your note instead of searching the web, even after reading it.
- The chat no longer adds the same line to a note over and over when two notes share its name.
- Answers from web pages link each page by its address, not "page 1", and no longer call pages "notes".
- DuckDuckGo's ads no longer show as sources.
- The chat's answers no longer carry an example figure from its instructions, or notes about its own reasoning.
- "The notes do not contain…" is read as not found, so the chat offers to search the web.
- Repairing a vault left in the middle of a sync with Keep mine copies the notes that clashed, as you left them, to
  the vault's trash before they go back to the last commit; a repair that fails says why.
- The chat's sums are written out in full ("12345678.25", not "1.234567825E7"), and a minus before a power is taken
  after it (-3^2 is -9).
- The new loop takes "Ángela" and "José" for first names two people may share, and asks which one even when the
  question comes on its last step.
- The commit hook no longer fails, nor rewrites the repository's index, when the sync tests run in it: Gradle runs
  there without the variables git gives its hooks.
- Connecting or importing a repository that can only be read (someone else's public notes, a read-only token) no
  longer fails: with nothing to push, nothing is pushed.
- A token the repository refuses is not kept in the keychain.
- The chat cites a clipped web page only from the page's own text (Original text), never from the notes the model
  wrote about it above, which may be wrong.
- A source clicked in the chat shows its passage selected without putting its lines into editing: their Markdown
  marks stay hidden and the keyboard stays in the chat.
- A click on a chat answer while a citation's tooltip is shown no longer closes Notekea.
- The chat no longer writes a note of examples "to replace with your data" for a document it did not read: a note is
  read with the PDF or Word file pasted in it, a note written from notes is written only from what they say and
  checked before its card (placeholders, or figures the notes do not hold, have it written again), and with no text
  to read (a scanned picture) the chat says so and writes nothing. Asked whether it made something up, it answers
  from a record of what it read and wrote, not by searching the vault.
- A file of the vault is no longer planned as a web page to clip, and a table's last row cut short is left out.
- In a narrow chat panel an option's "Recommended" badge no longer breaks in two lines.
- A setting changed at the very moment another was being saved is no longer lost.
- A cancelled video compression stops FFmpeg instead of leaving it writing, and a copy that fails or is cancelled is
  deleted instead of staying in the app's folder.
- The Study tab says the day the next card comes back as a date ("Nov 12, 2026"), not in its code form.
- The onboarding and Settings → About no longer say that nothing leaves the computer: notes do when sync is on.
- Settings → General's Welcome group explains itself instead of repeating the last vault's hint.

- The chat no longer refuses follow-ups ("and the water?") nor answers them with its own instructions, no longer says
  it deleted a note it did not, and reads "¿de qué tratan las notas?" as the vault's overview, "delete the note X" as
  the trash, "bookmark X" as a bookmark and "all my recipes" as their folder.
- A reply of the model cut off or of the wrong shape is read as no reply by its parse error only, so a programming
  error is no longer taken for a bad reply.
- Related notes quote a passage as plain text: `> [!summary]`, `- [ ]`, `[[`, `**` and the like no longer show.

- Files and folders whose names have digits of another script (`٣`, `३`) no longer break the order of the tree:
  only `0`–`9` count as numbers, so three such names can no longer order in a cycle.

### Added

- A vault left half merged when Notekea was closed in the middle of a sync is told, and repaired by choice:
  Keep my changes undoes the unfinished merge and keeps everything written here; Go back to the repository takes
  the repository's notes and copies what was changed here to the vault's trash. Nothing syncs until one is chosen.
- Import from a repository, on the welcome screen where Open the sample vault was: the HTTPS address of a Git
  repository of notes, its token if it is private, and a folder named after it; Import brings the notes into that
  new folder, opens it and leaves it syncing. Each problem is said under its field (the address, the token, the
  folder), nothing is left half made, and Cancel stops an import under way. The sample vault is still offered by the
  first-run welcome.
- In the tree, a note, a file or a folder is dragged onto a folder (or the empty part, for the vault's root) and moves
  there, its tab, its bookmark and the links to it following; a note's menu has Duplicate.
- A new note starts with the properties `created` (today) and `tags` (empty), as do the notes the chat creates.
- The chat's card says where its new note will be created, beside the open note unless a folder was asked for, and a
  pop-up button there chooses another folder before Do it.
- **Notekea in Spanish** (5.2): the whole interface, chosen in Settings → General (System, English, Español) and
  switched at once, without losing what the screens hold. The chat keeps answering in the language of each question.
  Dates in the interface read in its language. Notekea QA's manager, its manual cases and the testers' guides are in
  Spanish too.
- **A macOS look** (the developer's approval of the macOS review, `docs/history.md`, "macOS redesign"):
  - macOS's type scale (interface text 13, small 11). The note keeps its own reading scale.
  - The sidebar a gray of its own, a source list: section headers in small bold type, counts as muted text, and the
    selected row filled with the theme's color.
  - macOS's push buttons and pop-up buttons, 24 dp, and a 32 × 18 switch.
  - On macOS, a unified title bar: the sidebar reaches the top with the traffic lights on it, and the tabs share the
    title row. Windows and Linux keep their title bar, and the window buttons stay the system's own everywhere.
  - On macOS, a menu bar (File, Note, View, Go, Help) of the app's shortcuts, and confirmations as macOS's alert,
    with stacked buttons.
  - The chat as a document: the answer as text, the sources as lines (the question, first in bold, is now a
    bubble at the right).
  - Under the note's title, when it was last edited and its word count.
  - Panels move on a spring without bounce.
  - Optionally, the system's accent color (macOS and Windows), always readable at WCAG AA.
- **Releases** (5.3): a tag `v*` publishes the .msi, .dmg and .deb with their checksums, and the README explains the
  first launch of the unsigned installers.

- **First-run welcome** (5.1): an Apple-style sheet in three steps over the welcome screen.
  - What Notekea does.
  - Choose your notes: open a folder, create a vault, or try the sample vault, which Notekea now ships and copies
    into Documents.
  - Get the AI: the size that fits this computer, downloaded in the background.
  - Skip or Esc ends it for good, and Settings → General shows it again.

- **Settings as macOS's System Settings** (5.2, the developer's choice).
  - Every section is in a sidebar with a colored icon, and its settings are in rounded groups: the name on the left,
    the control on the right, a short note under some.
  - Mod+, opens it from anywhere.
  - New sections: General, Editor, Files, Shortcuts and About.
    - General: language, the last vault at startup, the welcome again.
    - Editor: the note's text size, with headings and code, and its line width.
    - Files: the attachments, daily notes and templates folders, and the date format, written to the vault's
      `.obsidian` so Obsidian agrees.
    - Shortcuts: the list of keyboard shortcuts.
    - About: version, diagnostics, privacy and licenses.
  - Appearance and Sync take the same look.
  - Every new setting has its place for Ask about Settings.

- **Videos in notes** (4.9).
  - A video file is a card that plays in place with the system's player; a format the system can't play opens with
    its app.
  - A YouTube link pasted alone becomes a card, titled by YouTube once. It plays in a Notekea window of its own with
    the system's web view.
  - A clipped page's YouTube videos are kept under Videos.
  - A video over 100 MB is made smaller (H.264) before it is attached. FFmpeg is downloaded the first time and
    checked against its checksum.
  - Showing a note never goes on the network (#141).

- Clipping a documentation page asks first, in the clip dialog and in the chat: only this page, or this page and the
  pages it links under its own path (at most 30). With them, each becomes a note in a folder named after the page,
  and the page's note lists them under Pages with what each is for; a menu every page repeats is left out, and a short
  page is read from its main content rather than its menu. The pages come from the site's llms.txt, else its sitemap,
  else the page's links; when there are more than 30, the closest to the page are kept, and the question says in a
  sentence what they offer. All N pages, or asking the chat for all of them, clips every one.
- Ask about Settings, a card beside Settings: a chat that says what each setting does and how to do something, about
  the section open, from the guide and in the question's language. With Sync open it shows the five steps to set up
  GitHub, with no model needed. The guide explains GitHub for people new to it, what to do when sign-in fails, and
  GitHub's limits. The chat's field there is one line, its send button beside the text. A question or answer that
  names a setting opens its section and makes it blink, as an intent opens a screen; Show does it again. Every setting
  has its place, and a test fails while one has none.
- A vault over 1 GB is warned of in Settings → Sync when its address is on GitHub, whose free account asks a
  repository to stay under about 1 GB; a vault kept on this computer or synced elsewhere is never told.
- The chat's memory, as in Claude Code: a ring beside the mode fills as the conversation grows, and once full the
  chat writes the earlier part into a short summary by itself and goes on with it, as it does after half an hour
  without questions or in a chat from an earlier session; Compact chat, in the ⋯ menu, does it at once. Copy chat
  lists the agent's steps. The send button is an arrow.
- The chat replies in the language it is written to (English, Spanish, French, Portuguese, German, Italian), or in the
  one asked for, also after a short "gracias!".
- The chat answers from the notes' properties (who owns a project, a book's rating), sums the numbers it adds right,
  writes a poem or a joke from the notes when asked, answers from the tables it found in words, and says plainly what
  Notekea cannot do, with what it can do instead. In Auto, a question the passages do not answer goes to the agent.
- Chat modes: the bottom right of the chat's field says the model and the mode ("Medium · Auto"), and a click picks
  Auto (the default: Deep thinking for a question that asks to reason, the agent for a task whose note must be looked
  for, a fast answer otherwise), Fast, Deep thinking (Deep answer, renamed) or Agent, each where the model offers
  it.
- Agent mode (4.7): with the Medium or Large model, the agent works on a task that needs looking things up first, one step at
  a time (search, read a note, list notes, look at the tasks, read a page whose address the request writes), listing
  each step. It ends on the usual card, and nothing changes until you confirm it, or with what it found. It stops after
  30 steps or 10 minutes. Help, the vault's overview and talk are answered as usual.
- Documents (4.5): PDFs, Word, OpenDocument, EPUB, PowerPoint, Excel, HTML and text files anywhere in the vault are
  read with Apache Tika, never changed, and found by search, Related notes and the chat beside the notes. A citation
  of one, or a click in Files, opens it in a read-only tab: a PDF as its real pages, at the cited page with the passage
  marked; the others as their text, with headings, a table per sheet and each slide. Open in the system's app is
  always there. A damaged file or a scan without text is only skipped and named.
- Web clips (4.4): Clip a web page (where no note is open) or "clip https://…" in the chat downloads only that page,
  never one on this computer or its network, keeps its article in Web sources with the properties source and clipped,
  writes notes about it with the AI model, keeps only the sentences the article backs, and keeps the article itself
  under Original text. Without a model the article is clipped alone.
- Study cards (4.6): "make study cards from this note" in the chat proposes cards the note backs and adds them in the
  format of Obsidian's Spaced Repetition plugin; Study cards in the tool rail reviews the cards due, with Show answer
  and Hard, Good or Easy, and writes each card's next date in its note.
- Git sync (4.1, 4.2): Settings → Sync connects the vault to a Git repository over HTTPS with an access token kept
  in the system's keychain. Changes are committed 10 seconds after you stop typing, pulled when the vault opens and
  every few minutes, and pushed. The status bar says Up to date, Syncing…, how many changes are pending, Offline or
  a problem, and a click opens Settings → Sync. A note changed on two computers keeps both versions: a banner offers
  them side by side with Keep mine, Keep theirs and Keep both.
- The chat explains how to use Notekea: "how do I create a note?" or "what can you do?" is answered from a guide
  built into the app, with the shortcuts of your system, and never creates anything; when the chat can do it for
  you, "Do it for me" is under the answer. "What is in my notes?" describes the vault by its folders and notes, and
  "in Spanish" or "shorter" says the last reply again that way.
- Chat with your notes in the side panel's Chat (`Mod+L`): a question is answered from the vault's notes by the
  model of Settings → AI model, on this computer. The answer appears as it is written, after one line saying what is
  going on (searching, reading 5 notes), and cites its passages as numbered chips: pointing at one shows the
  passage, clicking it opens the note with the passage selected; the cited notes are listed under the answer. A
  question can be asked of the whole vault, the open note or its folder; `Esc` stops an answer; a question the notes
  do not answer is declined instead of guessed. Each vault keeps its chat, with Clear history. Without a model the
  chat says so and opens Settings → AI model, and a model's download shows in the status bar.
- The chat does things with your notes (`Mod+L`, then ask): create a note (from a template too), write one from
  other notes (a summary, a comparison, a plan; longer for more notes, never endless), turn a pasted text into a
  folder of linked notes, add text or a task, set a property, tag, link, bookmark, rename, move or send to the trash,
  up to 50 notes at a time. Everything that changes the vault is shown first on a card, with the text it will write,
  and done only with Do it; Undo takes it all back. Opening a note, a panel, splitting the pane or switching the
  theme is done at once. Notes by their properties ("books I rated 4 or more") and tasks ("what is due this week?")
  come back as lists, and the Query tab fills its rules from the same words in "Describe what you want".
- The chat follows the conversation ("and how long does it rest?"), talks when it is not asked about the notes
  (a greeting, your opinion of a note), replies in the language you write in, and looks further on its own when a
  first search finds nothing.
- Deep answer (now Deep thinking), with the Medium model: three drafts and the one they agree on, a little slower and more often right.
- Settings → AI model: the chat model for this computer (Small, Medium or Large, from its memory and GPU) downloads
  with its reranker, with progress, pause and resume, checked by SHA-256 before use; the other sizes can be
  downloaded, used or deleted.
- Spike report `docs/history.md`, "Model tournament spike" (Linux only): eight open models on 504 questions;
  Qwen3.5 2B, 4B and 9B stay the defaults, and answers are graded strictly (facts, language, no pasted excerpt).
- Spike report `docs/history.md`, "Answer quality spike" (Linux only): the three default models graded on 92
  questions, by hand and automatically; answering in one call beats the extraction pipeline on every model, the
  reranker gate moves to −8, expected facts grade answers better than a model judge, and parallel calls or
  judges did not improve the Small model.
- Spike report `docs/history.md`, "LLM parallel spike" (`ROADMAP.md` 3.0, Linux only): parallel slots, the Vulkan
  route, prompt time, memory, grammar, reranking and actions measured on seven open models; Qwen3.5 2B, 4B and 9B
  become the Small, Medium and Large defaults and bge-reranker-v2-m3 the reranker, until 3.4 confirms them.
- Vault tasks: the Tasks tab lists every task of the vault by note or by date, limited by folder and tag. Checking one
  writes it to its note, and its text opens the note at the task; `📅 2026-11-02` and dates in the text are understood.
- Vault queries: the Query tab lists notes chosen by their properties, folder and tags, in a table whose cells edit
  them, computed exactly from the notes, with no query language. A query saved in a note is a live table in Preview.
- Graph view: `Mod+F` finds a note and moves to its graph, with no note open the tab asks for one, and Link in the
  panel joins two notes close in meaning, with Undo.
- Graph view: `Mod+G` or the rail open a map of how notes connect, around a note or on the whole vault,
  with a preview of the selected note.
- Hybrid search: `Mod+Shift+F` finds notes by meaning and keywords, shows the passage and opens the note at it.
- The window comes
  back as it was left, names its note in the title and has a minimum size; `Ctrl+Q` (Linux) and `Mod+Shift+W` close it,
  and every way of quitting saves first; Settings → Appearance can reduce motion; right-click menus on Connections'
  rows, headings, folder cards and recent vaults.

- **Backlinks** (`ROADMAP.md` 2.5): the inspector's Related section becomes **Connections**, with a picker that says
  how many each tab holds and is remembered: Related (by meaning, 2.4), **Linked** (the notes that link to the open
  one, by wiki link, embed or Markdown link, headings and blocks included, as Obsidian resolves them) and **Unlinked**
  (the notes that write its name or an alias as plain words, with a **Link** button that turns that mention into a
  link). Each row shows the line that names the note, the name highlighted; a click opens it there, the mention
  selected. They read the vault's notes, not the search index, so they work before indexing ends.
- **Related notes** (`ROADMAP.md` 2.4): the inspector's new Related section lists the eight notes closest in meaning
  to the open note, from the search index, as cards with the note's name, its folder and the passage that matched,
  its closest sentence highlighted. It follows the open note and its edits. On hover a card opens its note, opens it
  to the side (splitting the editor) or inserts a link to it at the cursor; nothing is ever linked on its own. Notes
  the open note already links are folded under "Already linked".
- **Search index** (`ROADMAP.md` 2.3): an open vault's notes are indexed in the background, by meaning (the
  multilingual model of 2.2) and by keywords (without accents, Spanish words by their stem), in the app's data,
  never inside the vault. Only notes whose text changed are indexed again, an edited note within seconds, and a run
  stopped by closing Notekea goes on with the notes it had left. The status bar shows "Indexing · 28 %" and then
  "1,204 notes ready to search"; a click opens the details (time left, last run, skipped notes, Rebuild index), and
  a large first run shows a notice that writing goes on meanwhile.
- **Embedding engine** (`ROADMAP.md` 2.2): Notekea bundles a small multilingual model,
  granite-embedding-107m-multilingual (121 MB, Apache 2.0), that turns notes and questions into vectors close in
  meaning across Spanish and English; it loads when needed and is let go after three idle minutes. The installers
  are about 121 MB larger. Nothing shows in the app yet: the index of 2.3 uses it.
- **Markdown chunking** (`ROADMAP.md` 2.1), the first piece of the index: a note's body is split by its headings into
  chunks of about 200 to 400 tokens, short sections joined under their parent heading, long ones split between their
  paragraphs and whole code blocks with a sentence of overlap. Each chunk keeps its note, its headings and its exact
  range in the body, for the citations of the chat. Nothing shows in the app yet.
- **Color themes** (`ROADMAP.md` 2.12): Settings → Appearance, the first section of Settings, chooses the mode
  (System, Light or Dark) and one of eleven color themes as cards showing each in light and dark: Workspace Blue, the
  theme the app now starts with (quiet grays, a clear blue and an orange accent); Cobalt Tangerine, the app's first
  palette, which keeps whoever had it; and nine made from two tones (Midnight Lime, Deep Sage, Signal Almond, Cosmic
  Violet, Azure Cloud, Neon Porcelain, Forest Mint, Prompt Green and Clay Butter). Every text meets WCAG AA in every
  theme and mode. The choice applies at once to every window, the logo included, and is kept for the next run.
- **Notekea QA** replaces the separate Self-Test app: testers install one app, Notekea with its tests and the Test
  Buddy **manager**, a small window always on top. **Automatic** says "Running tests" and shows the time, the
  progress and what is left, the counts, the case running now with each step as it happens, and the last ones done;
  the cases run out of sight in a process of their own, so the tester's Notekea is never touched and can be used
  meanwhile. **Manual** walks through each case one step at a time, then asks for the result (a note, a screenshot,
  and the tester's last steps in Notekea added for them); Restart brings Notekea back on the case that needs it.
  **Report** adds the machine and the steps behind each failure. Notekea QA keeps its own data folder, so nothing
  needs backing up. Test Buddy works for any Compose Desktop app (`test-buddy/README.md`).
- **Test Buddy Crash** (`test-buddy-crash/README.md`), in Notekea's release: the crash notice and reports, configured
  by the app (name, texts, folder, GitHub form), now listing the last steps (each screen action's name, never what was
  written) and the machine (system, Java, language, screen and scale).
- The app's log is kept in `logs/notekea.log` in the app data folder (rotated at 1 MB, three files kept, never note
  text), and About has **Copy diagnostics**: the app, system and Java versions and the last 100 log lines, to paste
  in a tester's report (`qa/README.md`, piece 6).
- Milestone builds (`qa/README.md`, piece 7): a tag `m<N>-rc<k>` packages Notekea and Notekea Self-Test for
  Windows, macOS and Linux and publishes them as a GitHub pre-release with the testers' guides. Each candidate
  installs over the last (version `1.<N>.<k>`), and About shows which candidate it is.
- Testers' guides for the Self-Test (`qa/GUIDE_*.md`, piece 8): install Notekea and Notekea Self-Test, run the
  automatic part, follow the manual cases, send the report and finish and clean up, on Windows, macOS and Linux. The
  step-by-step M1 guide and the report template are gone: their steps live in the Self-Test's manual cases.
- Faster CI: the Self-Test runs in four parts at the same time (`Suite.shard` in Test Buddy), a step's pull request
  into its feature branch runs on Linux only, a pull request of documents only skips the build, `smokeRun` no longer
  repeats the smoke runs inside `check`, and a nightly workflow runs everything with the smoke runs on the three
  systems.

- AI hardware plan (`ROADMAP.md` M3): a dedicated GPU is used whenever the machine has one and the CPU is the route
  for modest PCs; the 3.0 spike checks the GPU backends, measures the time to the first token and picks the models
  with the evaluation sets; Lucene stays the desktop index; the repositories' code graph comes from a parser only.
- Actions from chat (`ROADMAP.md` 3.9): one action per request from a fixed list (open a note at the exact place,
  search, tasks, create notes, properties, tasks, links), writing ones always confirmed and undoable, measured with
  their own evaluation set. Repositories (post-MVP 5) are now cloned as they are and indexed by a parser, so the
  chat answers about the code with `file:line` and opens it there; Notekea writes no notes about the code and no
  code, and says so in plain words.

- Self-Test cases of 1.14 to 1.18 and General, so every M1 case is written: 31 automatic ones (1.11-10, the
  properties form, its source and broken YAML, note info and the Chat panel, the status bar, the zoom, embeds and
  their notices, the formatting toolbar, More and list editing, a word saved when switching vaults, pictures read
  again, names with numbers in order) and 14 manual ones, the General cases and, last, 15 minutes of free use (G-09).
  Manual cases get an Open Notekea button that starts the installed app (G-07 with its crash test on) and keeps its
  output in the Report folder; free use answers "Nothing odd" or "I found something". 1.17-05 now expects the
  vault's tags as the smoke data has them (#recipe first, #weekend already a tag).
- Notekea Self-Test plan (`qa/SELF_TEST.md`): testers install Notekea and a Self-Test app that runs the automatic
  smoke cases on their system and walks them through the manual ones, in one report; every
  feature keeps it up to date from now on (`GUIDELINES.md` §8, `qa/README.md`).
- Self-Test cases of 1.10 to 1.13: 31 automatic ones (today's note and the day arrows, Obsidian's daily note
  settings, the tool rail and the sidebar's header, tabs opened, opened behind, closed and switched, two panes and
  dragging tabs between them, a tab's place kept, folders as cards, quick folder clicks, reordering tabs, templates
  with and without a folder, Obsidian's template settings, a template for a new note and over a selection, the
  panels' first width, bookmarks from the star and the menu, opening, folding, reordering and following them) and 5
  manual ones. 1.9-05 became a manual case; dropping a tab in the first place moved to 1.11-16; 1.11-10 stays
  pending: a tab of a note deleted while Notekea was closed came back after the relaunch, with "This note couldn't
  be opened".
- Self-Test cases of 1.6 to 1.9: 23 automatic ones (search by text and tag, the palette's keyboard, a tag link, the
  large vault, tasks as checkboxes and Mod+Enter, folding callouts, embeds in Edit, the attachments folder, notes
  shown in a note, the outline and the side panel, in a narrow window too) and 13 manual ones (callout colors,
  pictures, PDFs, file dialogs, drag and drop, pasting screenshots, Obsidian). 1.9-05 stays pending: Mod+Shift+O
  did not give the outline the keyboard in the automated case. Test Buddy now clicks what is on screen, scrolls to
  it first, and lets a case have a window size of its own.
- Self-Test cases of 1.1 to 1.5 (`qa/README.md` piece 5): the 33 automatic ones drive the real Notekea (shortcuts,
  dialogs, the app data folder, opening, creating and locating vaults, the tree, renaming with links, deleting,
  changes made by other apps, the editor's saving, conflicts, find, Preview and its links) and the 14 manual ones
  walk the tester through what needs eyes or the system. Notekea's verbs gained `relaunch`, the tree's rows and the
  note's text; Test Buddy gained `clickIcon`, `rightClick`, `clickWords`, `clearText`, a hidden text counting as gone,
  and copies that keep files' dates.
- Notekea's Self-Test suite (`:selftest`, `qa/README.md` piece 4): the real Notekea for each case (`CaseApp`), its
  verbs (`openVault`, `openNote`), the smoke data bundled in and its scenarios in Kotlin (checked byte for byte
  against `smoke.sh`), the first cases (1.6-01 to 1.6-03), a consistency test with `MVP_SMOKE_TEST.md` and the
  cases still pending, `./gradlew :selftest:run -Pcases=1.6` for a feature's smoke test and `packageSelfTest`. The
  automated smoke runs and `smokeRun` moved into it (`./gradlew :selftest:smokeRun`), and the Java modules of the
  installers are shared in `gradle.properties`, checked for both apps.
- Test Buddy app (`qa/README.md` piece 3b): `testBuddyApp(suite)` opens the Self-Test window, a wizard in three
  steps: the automatic cases run in the background with their progress; the manual cases one per screen, with fresh
  test data, Passed, Failed (a note and a screenshot) or Skip, saved so the tester can go on later; then the report
  to copy and Finish and clean up, which puts the installed app's folders back as they were and deletes the test
  data. Everything stays in `<Documents>/<app> Self-Test`.
- Test Buddy core (`:test-buddy`, `qa/README.md` piece 3a): the generic Self-Test SDK, ready to become a standalone
  library. A suite declares how to show the app, its test data and its automated and manual cases; a case's body uses
  plain verbs (`click`, `type`, `press(Mod + Key.P)`, `expectText`, `expectFile`…) over Compose UI Test and fails with
  a message a tester can read. The runner gives each case fresh folders and keeps a screenshot of a failure; the
  JUnit bridge runs the same cases in CI; `formatReport` writes the tester's plain-text report.
- **Checked by** in `MVP_SMOKE_TEST.md`: each General and M1 case says whether the Self-Test runs it (122 of 167) or
  guides the tester through it, and why (eyes, system, packaged, costly); four cases that mixed both were split
  (1.4-13, 1.5-12, 1.8-14, 1.11-16).

- Ghost Serializer vault (`smoke-data/vaults/Ghost Serializer`, ROADMAP 1.18): the production code of Ghost
  Serializer as 371 notes, one per Kotlin file explaining what it is about, how it works and its code, linked to the
  files it uses; the large vault of the performance passes and the timing cases, in place of the 5,000 generated
  near-empty notes of `smoke.sh large`, which is gone.
- Memory runs (ROADMAP 1.18): Personal Notes with a 2,000-line note and the Ghost Serializer vault, driven through the
  app (notes opened and closed, a text search, Edit and Preview scrolled, idle, the vault left and opened again), each
  in a JVM of its own; samples record the heap in use and committed, the resident memory and Skia's caches. M1's
  numbers and where the memory goes are in `docs/performance.md`.

- Automated smoke runs (ROADMAP 1.16): the real app driven through its UI on copies of the smoke vaults, a run per M1
  feature and an idle run, in every test run and in CI; `./gradlew :composeApp:smokeRun -PidleSeconds=600` records
  their memory for the performance passes.
- Sample Vault (`smoke-data/vaults/Sample Vault`, ROADMAP 1.16): 40 notes covering every M1 feature, with
  non-default Obsidian settings, for tests, QA, the automated smoke runs and demos.
- Embeds (ROADMAP 1.15): an embedded note shows its own embeds inside it, three notes deep; `![[Note#^id]]` shows
  one block; a note that does not exist offers Create note, a missing heading or block offers Open note, and an
  embed that comes back around or goes too deep says so instead of looping.

### Changed

- The Self-Test is now the Auto-Test: the module is `auto-test`, its guide `qa/AUTO_TEST.md` and its package
  `app.notekea.autotest`. Older entries and the QA runs keep the name they were written with.
- The app's Gradle module is `app` instead of `composeApp`: it runs with `./gradlew :app:run`.
- Packages: the editor and the tree split their presentation into `viewmodel`, `model`, `view` and one folder per
  section; `llm` and `models` are the `ai` feature, the design system is `core/presentation/designsystem`, and
  Settings and About are the `settings` feature (`ARCHITECTURE.md` §1).
- **Color themes:** eight themes made by hand in the image of Workspace Blue (Graphite, Sage, Lagoon, Iris, Rose, Clay and
  Honey join it) replace the eleven computed ones; whoever had one that is gone gets the closest.
- The app no longer ships seven libraries nothing uses yet: JGit and its SSH client, Java Keyring, Koog and the Ktor
  client. They come back with the code that needs them (M3 and M4).
- The instructions for AI coding agents (`AGENTS.md`) are each developer's own file, no longer in the repository, as
  the skills in `.agents/skills`; the rules of the code are in `docs/GUIDELINES.md`. `docs/HANDOFF.md` says where
  the project stands and what comes next.
- Code cleanup from Android Studio's analyzer: 86 unused imports, unused symbols (`GitSync` and `VectorIndex`, back
  with their features in M3, three Markdown constants, three icons), KDoc links to parameters as code, opt-ins and
  qualified names that were not needed.
- Plan (`ROADMAP.md`): vault queries (2.10, what Dataview and Bases do, with no query language), vault tasks (2.11)
  and questions in plain words (3.8, the local model writes the query, the index answers it exactly) join the MVP;
  M2 and M3 grow to 4.5 weeks each. Study cards are the first item after the MVP, and the Repositories item records
  how its background work is estimated, shown and resumed.
- Memory (ROADMAP 1.18): a vault's ViewModels (tree, watcher, caches, editors) are cleared when it closes, after its
  notes are saved; folder cards decode pictures at card size and keep at most 60; the editor keeps only the pictures of
  the note on screen; searches sort only the results they show; names compare without a pattern, in the same order;
  list keys read only the cursor's line.
- Logo: the designed kea and N on a note with a tangerine folded corner replaces the placeholder in the window, About,
  the welcome screen and the rail, in the theme's tonal blues: the note in the primary container color and the mark in
  the primary color, for the light or dark theme.
- Performance (ROADMAP 1.16, from an audit of needless allocations): the editor no longer rescans the note on a caret
  move, skips the embed and link work of notes without embeds or links, and checks a line's characters before its
  regexes; the sidebar keeps its rows when only the selection changes and applies watcher changes without copying
  the whole tree; the tag finder, the metadata cache and rescans do less work; Compose inputs stay stable so their
  composables skip; and a file's preview is released once no tab shows it.
- Code (ROADMAP 1.16): use cases that only forwarded a call are gone, the editor's and the sidebar's ViewModels are
  split into parts they route intents to, and no file is longer than 350 lines (`notekea:max-file-length`).
- Plan (`ROADMAP.md`, `GUIDELINES.md` §6 and §8, `ARCHITECTURE.md` §10, `qa/README.md`, `CLAUDE.md`): every milestone
  ends with a performance pass (1.18, 2.9, 3.7, 4.3, 5.4) that profiles memory, idle RAM and timing on the automated
  smoke runs, which come with every new smoke case from 1.16 on; 1.16 also trims the code (no use case that only
  forwards a call, no file over 350 lines).
- Docs: `ROADMAP.md` records every decision of 1.14 (the base editor's UI finished there, what was decided against,
  the new layout); `GUIDELINES.md` adds choosing designs from rendered options, calm UI, readable width and zoom, no
  dead code and the one-pull-request exception; `ARCHITECTURE.md` adds `core.appearance`, the new design-system
  pieces and the layout rules; `PLATFORM_GUIDELINES.md` adds the sidebar, Edit / Preview and zoom shortcuts.
- Second polish (ROADMAP 1.14): the editor toolbar always fits on one line, what does not fit moving into More; unsaved
  tabs show a dot; the status bar's path and the folder above a note's title show it in Files; the status bar shows
  the zoom while it is not 100 % and resets it on a click; an editor without tabs offers four start actions with their
  shortcuts; sections fold with an animation; file kinds have icon colors; a section header without a shortcut no
  longer shows a tooltip over its first row; Chat's future question field is drawn dashed.
- Wide screens (ROADMAP 1.14): the note's page takes 70 % of the editor pane, between 760 dp and 1100 dp, and
  `Mod+=` / `Mod+-` / `Mod+0` zoom the whole window from 80 % to 160 %, remembered.
- Polish (ROADMAP 1.14): one surface for the panes with quiet dividers, BOOKMARKS and FILES section headers, a quiet
  selection while a list lacks the keyboard, tabs with a minimum width, a fade and a list of every open tab when they
  overflow, roomier reading lines and header, brighter secondary text, the save state in the status bar.
- Tabs (ROADMAP 1.14) look like a browser's: the open one rises into the note with rounded corners, the others stay
  quiet and show their close button on hover.
- The tool rail (ROADMAP 1.14) keeps Files, Search notes, Today and a Side panel button at its top and Open another
  vault, About and Settings at its bottom; New note and New folder leave it, Open another vault leaves the sidebar and
  Outline leaves the editor's toolbar. The app shows its version as 0.1.0-alpha until its first public release.
- The side panel is an inspector (ROADMAP 1.14): its Outline and Note info sections fold on their own, remembered, in
  place of tabs; `Mod+Shift+O` opens a folded outline. An Inspector | Chat control at its top shows Chat as "Coming
  soon" until the chat is built (ROADMAP 3.3).
  place of tabs; `Mod+Shift+O` opens a folded outline.
- Plan for the editor's memory (`ROADMAP.md` 1.18): measure the editor alone on the three systems with a 5,000-note
  vault, check that opening and closing notes gives the memory back, and cut it to under 400 MB before M2.
- Plan for memory (`ROADMAP.md` 3.0, 3.1, 3.2, 5.4): the inference spike measures memory per model and context and
  whether a 1–2B model is good enough; the model manager recommends a model from the machine's RAM; the chat model is
  loaded only while used; a new M5 feature sets memory budgets (editor < 400 MB, chatting on an 8 GB laptop < 2.5 GB)
  and tunes the JVM. Using an installed Ollama is post-MVP.
- The sidebar opens as wide as the outline panel (340 dp), so the note sits between two panels of the same width; a
  width the user set by dragging its edge is kept.
- The editor's toolbar is a rounded capsule of groups with the most used buttons (Heading, Bold, Italic, Link to a
  note, Tag, Checklist, Bulleted list, Insert template); Web link, Numbered list, Callout, Code block, Image or file,
  Quote, Divider and Table move to More (⋯), Callout and Code block opening their types beside it.
- Plan for the release (`ROADMAP.md` 5.3): the MVP's builds are not code-signed; the README explains how to open
  them the first time on Windows and macOS, and signing comes later, when there are users to justify it.
- Code: Markdown marks and shared text pieces are named once (`MarkdownSyntax`, `StringPatterns`) instead of
  being written as literals, and the fence and tag patterns are no longer duplicated (`GUIDELINES.md` §5).
- The open vault shows its notes in a sidebar tree instead of the "N notes found" summary, and opening a vault no
  longer walks it twice.
- Features never depend on each other: the app composes them through slots (`ARCHITECTURE.md` §1, enforced by
  Konsist).

- Plan for the graph view (`ROADMAP.md` 2.7): it opens as a local graph of the current note, colors notes by
  folder without setup, focuses a note's links on hover, has no physics settings and can be used with the keyboard.
- Plan for M3: answers from small local models (~2B, ~4B, ~8B) are made precise by a pipeline that reranks
  retrieval, extracts evidence in parallel and verifies every sentence against the notes, plus an opt-in Deep
  answer mode that writes several drafts in parallel and keeps the best verified one (`ROADMAP.md` 3.0, 3.5, 3.6;
  `ARCHITECTURE.md` §12). The sample vault (1.16) and evaluation sets move to `smoke-data/`.
- Post-MVP plan for repositories (`ROADMAP.md`): a code repository's docs in the vault first, then a module graph
  from a parser, then summaries and chat over the code once an evaluation shows small local models can do it.
- Testing rules learned from the editor's smoke test (`GUIDELINES.md` §8, §10): fakes behave like the disk or the
  network, every step adds an integration test on real files and a screen test for its UI, a new library is tested
  the way Notekea uses it, every smoke bug gets a regression test, and the agent runs a pre-smoke before the
  developer's smoke test, committing the cases it can run headless as tests named after them (the new
  **Automated** column of `MVP_SMOKE_TEST.md`; the 1.x cases are backfilled before the M1 run). `smoke.sh` and
  `smoke.ps1` accept `SMOKE_SCRATCH=scratch-<name>` so the agent's checks never touch the developer's scratch folder.
- Contribution workflow: a feature is one branch and one pull request made of granular commits (each keeping the
  build green), merged with rebase merging, instead of a single commit per feature.
- Dependabot pull requests that only touch CI or build tooling are exempt from changelog entries and smoke tests;
  runtime library upgrades still require a smoke test.
- Dependabot runs monthly with one grouped minor/patch PR per ecosystem; major versions and Kotlin, KSP,
  Compose and Ghost are upgraded by hand (`GUIDELINES.md` §14). Security updates stay immediate.
- Dependencies: Kotlin 2.4.21, ktlint 1.8.0 (Gradle plugin 14.2.0), Gradle 9.8.2, JUnit 6.1.3, slf4j 2.0.20;
  CI actions `checkout` v7, `setup-java` v6, `setup-gradle` v6 and `upload-artifact` v7.

### Fixed

- CI: a pull request that changes many files was read as "only documents" and skipped lint and tests while its
  checks reported green; the changed-files filter no longer goes through a pipe.
- Memory: the embedding model is now really freed when idle, so searching no longer adds about 275 MB each time it
  loads again; on Linux, indexing and searching stay under 700 MB. Notes are indexed once more after the update.
- Related's Insert link did nothing in Preview: the link now goes at the end of the note.

A full audit of the project (`fix/audit-findings`):

- **Notes are never lost or damaged:** text that cannot be saved goes to a "Name (unsaved)" note beside it instead of
  being dropped; a case-only rename never replaces another note; a note that is not UTF-8 is not opened rather than
  corrupted; typing after a closing `---` keeps the properties; a read error no longer counts as a deleted note; saves
  reach the disk before they replace the old file and keep the file's permissions; a slow paste or attachment never
  lands in another note; a tab moved between panes keeps its last keystrokes.
- **Links:** renames reach `%20` links and `[[Note\|alias]]` in tables; Markdown links ignore letter case and find a
  note by its unique name, as Obsidian does; `[[folder/New]]` creates its note there, never outside the vault.
- **Search index:** a table of very short words no longer stops indexing, one bad note only skips itself, Rebuild
  never leaves an empty index marked done, and text without spaces (Chinese, Japanese, Thai) fits the model. Every
  vault re-indexes once.
- **Editor:** Enter, Tab and Backspace work on lines holding a Unicode line separator; every Markdown reader agrees on
  where code blocks end; embeds follow heading paths; italics undo on bold text; Tab nests lists inside quotes.
- **Screens:** an unexpected failure now shows where it happened instead of only in the log; more of the app is
  reachable by keyboard; buttons and fields match the interface's compact size.

- From the macOS QA run of m1-rc1: opening a folder Notekea cannot read with Open folder… from an open vault now
  shows why over the vault (it did nothing); on macOS the Delete key (Backspace) deletes in the list of notes, as
  Cmd+Delete does; and a file whose name holds brackets (`Game [v0].nsp`) is attached with parentheses, so its embed
  is no longer broken. In the cases, Shift+F10 is Fn+Shift+F10 on a Mac keyboard, where F10 mutes the sound.
- The Notekea QA manager's and the crash notice's buttons are never cut off at large text sizes (issue #101): the
  content scrolls and the buttons stay under it. A report's last steps leave out what the app feeds its screens
  (the vault's notes, a card's picture), so they show what the tester did, and the report names the manual cases
  not run.
- Quick edits (a few properties in a row) no longer bring back an older version of the note or say it "changed
  outside Notekea": the check for outside changes could report a read of Notekea's own earlier save after a later one;
  it now reads the file again and ignores a file that holds the last save (found by the Self-Test's 1.14-02 on macOS).
- Settings saved by two Notekeas at once (opened twice, or the Self-Test relaunching it) no longer fail: each save
  writes a temporary file of its own and saves run one at a time in the whole process (found by the Self-Test's
  1.3-03).
- A tab shown again goes back to the same part of its note on a slow computer too: the scroll came before the page
  was laid out, gave up after 30 frames while Preview was still drawing a long note, or was pulled up when Preview
  laid the note out again shorter for a moment, and the note stayed at the top.
- Saving a note on Windows no longer fails when another reader has it open for a moment (Notekea checking it for
  outside changes, an antivirus, a sync app): the save tries again a few times before it gives up.
- A note deleted while Notekea was closed no longer comes back as a tab that says "This note couldn't be opened":
  the last run's tabs are restored against the scanned vault, not against the note cache, which can still list it
  (found by the Self-Test's 1.11-10).
- On macOS the selected entry of Files opens with Cmd+↓, as in Finder: Enter renames there, so a note could not be
  opened from the tree with the keyboard (found by the Self-Test's 1.4-02 on macOS). About lists Open the selected
  file with the key of each system.
- The installed app no longer crashes when it opens a vault (issue #68): its Java runtime now includes the JDK modules
  the app needs (`java.sql` for the database among them) and is built from JDK 21, the one the app is tested on, and
  `./gradlew check` fails when the code needs a JDK module the installers leave out.
- The installers add Notekea to the system's launcher with the app's logo (the Start menu and a desktop shortcut on
  Windows, Applications on macOS, the applications menu on Linux), and a newer Windows installer updates the installed
  app instead of adding a second one.
- Saving the app settings from two places at once (opening a folder saves the tree's open folders and the tabs) no
  longer fails with "Something went wrong": saves now run one at a time.
- The app follows the system's dark mode on Linux (read from the desktop portal: GNOME, KDE, COSMIC); it always
  showed the light theme there.
- A space typed at the end of a line in a code block now moves the cursor, and the block is shaded as a whole.
- The editor no longer scrolls the note when the text is clicked, and shows typed characters without ligatures
  (`->` stayed an arrow in the editor and in code). Palettes opened with text (a `#tag` search) put the cursor after it.
- Status bar items and tab labels stay on one line with an ellipsis in narrow windows instead of wrapping and being
  clipped; tab badge numbers never split across lines.
- Component previews stack the light and dark themes vertically, so Android Studio's limited preview width shows both.

### Added

- Properties view (ROADMAP 1.14): a note's frontmatter shows as a foldable form under its title, each property typed
  (text, list, number, checkbox, date picked on a compact calendar) and edited in place on a soft card, with Add
  property (also in the toolbar's More), rename and remove; Show source edits the YAML as written, and YAML the form
  cannot read is shown that way with an explanation. Every edit rewrites only its property's lines.
- About Notekea (ROADMAP 1.14): the logo, the version, a link to GitHub and every keyboard shortcut as keycaps; and a
  Settings dialog that says what is coming. A placeholder logo shows in the window, About and the welcome screen.
- Status bar (ROADMAP 1.14): the vault and the open file's folders on the left; the vault's scan with a progress bar,
  and the note's line:column, line endings, encoding and words on the right.
- Note info (ROADMAP 1.14): a side panel section with the note's words, reading time, links, tags, tasks done and when
  its file was created and modified.
- Bookmarks (ROADMAP 1.13): the star beside a note's title, "Bookmark" in a tree row's menu or Mod+Shift+B
  bookmark a note, folder or file; the Bookmarks section above the tree opens them, folds, reorders them by dragging
  and removes those gone from the vault. They follow renames and deletions made in Notekea and are kept per vault in
  the app's settings, never in the vault.
- Templates (ROADMAP 1.12): Mod+T or the toolbar's Insert template opens a picker of the notes in the templates
  folder (Obsidian's `templates.json`, or `Templates`), and the chosen one is written at the cursor, or as the whole
  of a note without text yet, with `{{title}}`, `{{date}}` and `{{time}}` filled in and its properties merged into
  the note's. "New note from template" in a folder's menu makes a note filled once it is named. Without a templates
  folder, Create makes one with an example template.
- Tabs and split panes (ROADMAP 1.11): every note, file or folder opened gets its own tab (an open one goes to its
  tab); Mod+click or the middle button opens it behind the current tab. Tabs close with ✕, the middle button or Mod+W,
  cycle with Ctrl+Tab / Ctrl+Shift+Tab and jump with Mod+1…9. Split right (Mod+Shift+D or the tab menu) shows two
  panes side by side; tabs can be dragged to reorder them or between the panes. A folder opens as a grid of cards, a note's card showing the
  first picture it embeds. Each note keeps its scroll and cursor while the app runs, and the tabs and split come
  back when the vault is opened again.
- A tool rail on the left edge, as in Android Studio, stays when the sidebar is hidden: Files, Search notes, New note,
  New folder and Today. The sidebar's header gets Expand all, Collapse all and Minimize beside Sort. A hidden sidebar
  no longer leaves a button over the tabs.
- New note and New folder open a hidden sidebar, so the new entry is seen where it went with its name ready to type.
- The window opens large enough for the sidebar, the note and the outline, and keeps that size from the welcome
  screen to the open vault.
- Daily notes (ROADMAP 1.10): "Today" in the sidebar and Mod+D open today's note, creating it if needed, in the folder,
  name format and template of Obsidian's Daily notes settings (`.obsidian/daily-notes.json`), or in `Journal/` as
  `YYYY-MM-DD` without them. Today is the date in the computer's time zone. A daily note's header has arrows
  (Mod+Alt+← / Mod+Alt+→) to the daily notes before and after it.
- Outline (ROADMAP 1.9): a side panel on the right of the editor lists the note's headings as an indented tree. A
  click (or Enter) goes to the heading, in Edit mode with the cursor on it, and the heading the view is in is
  highlighted while scrolling, in Edit and Preview. A note without headings says how to add one. Mod+Shift+O moves
  the keyboard to the outline (arrows move, Enter goes, Esc returns to the note); Mod+Shift+\ or the toolbar's
  Outline button shows or hides the panel, whose width and visibility are remembered. When the window is too narrow
  for both, the panel floats over the note while it is used.
- Images and attachments (ROADMAP 1.8): images embedded with `![[image.png]]` or `![alt](path.png)` show in Preview
  and under their line in Edit, at their own size or the width the note asks for (`|300`), never wider than the note.
  Other files show as a chip that opens them with the system's app, and a missing file offers Locate…, which rewrites
  the link to the chosen file. Pasting an image (Mod+V), dropping files or choosing Image or file in the toolbar saves
  them into the attachments folder (Obsidian's `attachmentFolderPath`, otherwise `attachments/`) and embeds them; a new
  image gets a width to see and change (`|400`, or its own when narrower).
  Images also show inside table cells (`![[image.png\|80]]`) and sentences in Preview, and a file inserted on a
  table row goes into its cell.
  On Linux Wayland desktops a pasted image is read with `wl-paste` (wl-clipboard), since Java only sees text there;
  without wl-clipboard the editor says how to install it instead of waiting seconds and pasting nothing.
- Embedded notes: `![[Note]]` shows the note's text in place and `![[Note#Heading]]` one section of it, in Preview
  and under its line in Edit, as Obsidian does; the title opens the note.
- The sidebar lists the vault's other files (images, PDFs…) with their extension and an icon; selecting one shows the
  picture beside the tree, with Open with its app and Show in Files. Folder numbers count every file, not only notes.
- Design system: `NotekeaAttachmentImage`, `NotekeaFileChip` and `NotekeaMissingFile`.
- Formatting toolbar (ROADMAP 1.17): under the note's title, Edit | Preview tabs (Mod+E; Preview is Read mode) and
  buttons with plain-language tooltips for Heading (Large, Medium, Small), Bold (Mod+B), Italic (Mod+I), Link to a
  note (Mod+K, chosen in the quick switcher, the selection becoming its label), Web link (Mod+Shift+K), Tag (a picker
  that searches the vault's tags, in the frontmatter or the text, and creates new ones), Bulleted list, Numbered
  list, Checklist, Callout (every type, optionally started folded, explained in the menu), Code block (plain text or
  one of ten languages) and More (Quote, Divider, and Table with its size picked on a grid). A button
  formats the selection (which stays selected) or the word at the cursor, and pressing it again removes the
  formatting; elsewhere it inserts an example to type over. Lists continue with Enter, nest with Tab and Shift+Tab,
  and lose their marker with Backspace. The toolbar stays in view while scrolling, Find in note sits at its end, and
  Preview keeps only the tabs and Find.
- The vault index also reads the `#tags` written in each note's text (the note cache is rebuilt once).
- Design system: `NotekeaCompactTabs`, `NotekeaGridSizePicker`, menu items that keep their menu open
  (`keepsMenuOpen`), explain themselves (`supportingText`) or open a submenu (`submenu`), and buttons, menus and tabs
  that leave the keyboard in the text (`takesFocus`).
- Tasks and callouts (ROADMAP 1.7): tasks show a clickable checkbox over their `[ ]` in Edit mode, and Mod+Enter
  toggles the task on the cursor line; the change is written to the file like any edit. In Read mode, Obsidian callouts
  (every type and alias, unknown types as notes) are cards with an icon and a color by urgency, fold with `-` / `+`
  and a click on the title, and nest at any depth; tasks checked with a capital `[X]` show as checked.
- Design system: `NotekeaCheckbox` and `NotekeaCallout`.
- Crash reports: when Notekea fails, it saves a report in the `crashes` folder of the app data directory (the
  last ten are kept; versions and the error, never note content) and shows "Notekea needs to close" in its own
  dialog window, in the app's theme, with Copy details and Report on GitHub, which opens a new Crash report issue form to paste it into, instead of Compose's raw
  error message. The open note is saved before the app closes. `NOTEKEA_CRASH_TEST=1` triggers a crash for testing.
- Quick switcher and search (ROADMAP 1.6): a "Search notes" button at the top of the sidebar (showing its shortcut) or
  Mod+P opens a palette over the window that finds notes by name, alias, frontmatter title or path (`gard/tom`) as you
  type, ignoring letter case and accents, with the matched letters in bold and the most recently changed notes before
  you type. Mod+Shift+F (or Tab in the palette) searches the text of the notes, showing the matching line as plain text; a `#tag`
  finds notes tagged in their frontmatter or text, nested tags included, and clicking a `#tag` in Read mode searches
  it. Arrows, Enter and Esc work without leaving the field, and the chosen note opens and is selected in the tree,
  with the keyboard in its text (closing the palette gives the keyboard back to the open note). Note texts stay in
  memory between searches, so only changed notes are read again.
- Design system: `NotekeaPalette`, `NotekeaPaletteItem` and `NotekeaSearchButton`.
- Smoke data for 1.6: aliases for Arepas and a nested `#recipe/drinks` tag in the sample vault.
- Editor (ROADMAP 1.5): selecting a note opens it beside the tree with its folder, an editable title that renames it
  and updates the links to it, and its tags and aliases. The body is a text field with Markdown highlighting
  (headings, emphasis, code, links, wiki links, tags) whose frontmatter is kept byte for byte, Windows line breaks
  included. Edits save a second after the last keystroke, at once with Mod+S, and before switching notes, leaving the
  text or closing the window. An outside change reloads the note, or asks Keep mine / Load theirs when there are
  unsaved edits; a note deleted while open offers Restore or Close. Mod+F (or the magnifier) finds in the note; Mod+E
  switches to Read mode, rendered with code blocks colored by language and clickable links (a missing wiki link's
  note is created), and the chosen mode is remembered. After a rename, a notice names the notes whose links changed
  and leaves by itself after 10 seconds.
- Design system: `NotekeaTitleField`, `NotekeaFindBar`, `NotekeaMarkdown` and `Modifier.focusBorder`, the one focus
  style of every clickable component; the window waits for screens to save before it closes.
- Libraries: `multiplatform-markdown-renderer-code` with `dev.snipme:highlights`, for code colors in Read mode.
- Smoke data for 1.5: an Editor folder in the Playground Vault and `edit-note`, `delete-note` and `check-note` in
  `smoke.sh` / `smoke.ps1`.
- Vault tree and note list (ROADMAP 1.4): a resizable (200–480 dp) and hideable (`Mod+\`) sidebar with the vault's
  folders and Markdown notes, note counts, natural sorting by name or date, keyboard navigation, a context menu and
  shortcuts (Mod+N new note, F2 / Enter on macOS rename, Delete / Cmd+Backspace on macOS delete). Notes and folders
  are created, renamed in place and deleted to the system trash (`gio trash` on Linux), falling back to the vault's
  `.trash` folder; renaming updates the wiki and Markdown links of the notes that point to the entry and says how many changed. The
  tree follows outside changes through a file watcher, reads frontmatter titles, tags and aliases with Ghost, and
  opens 5,000 notes in under a second from a SQLite cache (`notekea.db` in the app data directory). Expanded
  folders are remembered per vault; sort, sidebar width and visibility for all vaults.
- Design system: `NotekeaIconButton`, `NotekeaTreeItem`, `NotekeaInlineTextField`, `NotekeaSkeletonRow`,
  `NotekeaContextMenuArea`, `NotekeaConfirmDialog` (platform button order) and `NotekeaSplitPane`; error banners
  stack their buttons when narrow; icons from Lucide through `NotekeaIcons` (a Konsist rule keeps the library there).
- Smoke data for 1.4: a Playground Vault to change freely, simulated outside changes, a generated 5,000-note vault
  and a cache reset in `smoke.sh` / `smoke.ps1`.

- Smoke test data in `smoke-data/`: sample vaults (`Personal Notes`, `Work Obsidian`, `Empty Vault`) and
  `smoke.sh` / `smoke.ps1` for scenarios Git cannot hold (moved and unreadable folders, first launch); a rule in
  `GUIDELINES.md` §8 requires every feature to ship the data its smoke test needs.
- Open a vault (ROADMAP 1.3): a welcome screen to open a folder with the native picker (Ctrl+O / ⌘O anywhere) or
  create a new vault with a suggested name and location; the last vault reopens on launch; recent vaults show
  their folder and when they were opened, and a moved folder can be located or removed. Settings live in
  `settings.properties` in the app data directory. It is the reference MVI screen (`ARCHITECTURE.md` §10).
- Code rule: interfaces are fully abstract, with no default bodies and no extension functions or properties on them
  (enforced by Konsist).
- Product principle in `GUIDELINES.md`: friendly first, powerful underneath (plain language, sensible defaults,
  shortcuts as visible hints, no dead ends).
- Design system: `NotekeaCard`, `NotekeaWordmark`, a low-emphasis `TEXT` button style, shortcut hints on buttons,
  and disabled rows with trailing content in `NotekeaListItem`.

- Android target in `composeApp` (AGP 9.4.1 KMP library plugin, no Android app yet) so Android Studio renders the
  common `@Preview`s; all common code now also compiles for Android, an early check for the mobile phase.

- Theme and design system (ROADMAP 1.2): "cobalt and tangerine" palette with light and dark schemes, bundled Inter and JetBrains Mono,
  type scale, 6 dp / 10 dp shapes, spacing and motion tokens; components `NotekeaButton`, `NotekeaTextField`,
  `NotekeaListItem`, `NotekeaTab`, `StatusBarItem`, `EmptyState` and `ErrorBanner`; a WCAG AA contrast test for the
  palette; and a developer gallery (`./gradlew :composeApp:run -Pgallery`).
- Design system rule: every reusable UI element comes from `core.presentation.components` (`NotekeaTabRow` added);
  a Konsist test fails the build if a screen imports a Material 3 component directly.
- IDE previews: every design system component and `App` have `@Preview`s in the light and dark themes
  (`NotekeaPreviewThemes`); a Konsist test requires a preview for every UI composable, and screens preview each
  UI state.

- Platform conventions (ROADMAP 1.1): `PlatformConventions` resolved at startup with the primary shortcut modifier,
  quit shortcut, dialog button order and per-user application data directory for Windows, macOS and Linux;
  Koin is started on launch. It is the reference implementation for new features (`ARCHITECTURE.md` §10).
- Architecture rule: only `JvmSystemEnvironment` may read the operating system name.
- Status tracking in `ROADMAP.md` (⬜ / 🚧 / ✅ per feature and a count per milestone).
- `MVP_SMOKE_TEST.md`: the manual test run for Windows, macOS and Linux before v0.1.0; every feature adds its cases.
- Code rules: single-parameter class constructors stay on one line; constants live in the class's
  `companion object`, which is the last element of the class (enforced by Konsist).
- The desktop JVM runs with `--enable-native-access=ALL-UNNAMED`, removing the Skiko native-access warning.

- Kotlin Multiplatform project skeleton with a Compose Desktop window (`composeApp`, JVM target).
- Domain interfaces for the core features: `LlmEngine`, `VectorIndex`, `GitSync` and `FileWatcher`.
- Core building blocks: `Outcome` for typed errors, `AppDispatchers` (`JvmAppDispatchers` on desktop) and
  `BaseViewModel` for MVI screens, with unit tests.
- Konsist architecture tests enforcing the layer boundaries and conventions of `ARCHITECTURE.md`, including one
  top-level type per file (DTOs and interfaces each in their own file) and utilities in separate files.
- Version catalog with the MVP libraries (Ghost, Koog, Lucene, java-llama.cpp, JGit, SQLDelight, Koin, among others).
- ktlint configuration (`.editorconfig`) and the `:ktlint-rules` module with the custom rules
  `expression-on-assignment-line`, `max-function-length` (40-line function bodies) and `parameter-order`.
- GitHub Actions CI that runs lint, every test and the coverage check on Windows, macOS and Linux on each pull
  request and merge to `main`.
- Kover coverage with an 80% minimum line coverage enforced per module (Composable UI excluded), so a
  well-tested module cannot hide an untested one.
- Versioned pre-commit hook (`ktlintFormat`, `check`, `koverVerify`), installed automatically by the first build.
- Dependabot for the version catalog and GitHub Actions.
- `.gitattributes` normalizing line endings to LF on every OS.
- Kotlin warnings are treated as errors.
- Apache License 2.0 (`LICENSE`, `NOTICE`).
- Community files: `README.md`, `CONTRIBUTING.md`, `SECURITY.md`, pull request template and issue templates.
- Privacy rules in `GUIDELINES.md`: zero telemetry, no note content in logs, credentials only in the OS keychain.
- Mandatory manual smoke test on at least one OS for every `feature/` and `fix/` pull request.
- Technical spike report `docs/history.md`, "Ghost and llama spike": app launch, Ghost JSON/YAML and java-llama.cpp
  embeddings and chat verified on Linux, with the gotchas that shape the roadmap.
- Documentation: `LIBRARIES.md`, `GUIDELINES.md`, `ARCHITECTURE.md` (naming, `Outcome` with sealed errors,
  `BaseViewModel`, injected dispatchers and clock, string resources, testing strategy),
  `PLATFORM_GUIDELINES.md`, `ROADMAP.md` (MVP with
  Obsidian-level essentials: backlinks, attachments, tasks, callouts, outline, daily notes, tabs and splits,
  templates, bookmarks, properties, embeds and graph view), `CLAUDE.md` and this changelog.
- Agent skills in `.claude/skills`: Compose Multiplatform skills (Meet-Miyani/compose-skill) and macOS design
  guidelines (ehmo/platform-design-skills), with their licenses and `THIRD_PARTY_NOTICES.md`.
