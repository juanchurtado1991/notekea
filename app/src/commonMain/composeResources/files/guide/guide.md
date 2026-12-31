<!--
The guide the chat answers "how do I…" and "what can you do" from (AnswerHelpUseCase, GUIDELINES.md §15). One topic per
"# " heading, found by its title alone, in any language, so the title says what it is about; "try:" is a request the
chat can do for them (a trailing "…" means they finish it). {name} is a shortcut of PlatformConventions (newNote for
newNoteShortcut), written for the person's system. Every feature that adds or changes something people do updates it.
The first topic, the tour, answers a question about using Notekea that is of no other topic; it offers no try.
-->

# How to use Notekea: a first tour
Notekea keeps your notes as Markdown files in a folder, the vault, on this computer. The sidebar lists its notes and
folders: {newNote} creates a note, {quickSwitcher} opens one by its name, {searchNotes} searches what they say, and
{today} opens today's note, a page for the day. Write [[ and a note's name to link two notes; the foot of a note
shows what links to it. Tasks are lines that start with - [ ], gathered in the Tasks tab of the rail on
the left. Ask this chat anything about your notes and it answers from them, citing each note; ask it in plain words
to do something (write a summary, add a task, tag or move notes, draw a chart, make study cards) and it shows a card
first, with Do it and Cancel. Open the chat with {chat}, and ask "how do I…" about any feature.

# What the chat can do
Ask your notes anything and the chat answers from what they say, listing the notes it comes from; click one to open
the passage. It also does things for you when you ask in plain words: create a note (also from a template or from
other notes, like a summary), write a note again (formatted with headings, lists and tables, tidied, made clearer,
every fact kept), add text or a task to a note, tag notes, set a property, link notes, bookmark, rename,
move or trash notes, create folders, turn a pasted text into a folder of linked notes, list notes by their properties,
the notes with no tag, the broken links or your tasks, make study cards of a note, draw a chart (a flowchart, a SWOT)
and put it in a note, open a note or today's note, show a panel, and change the color theme. It searches the web when
you ask it to, and writes what the pages say into a note with their links (see Search the web). Anything that changes your notes
is shown first on a card with Do it and Cancel, and Undo takes it back. It can also explain how to use Notekea. Open
the chat with {chat}.

# What the chat cannot do
It works only with the notes of this vault, on this computer, and it never goes online by itself. It changes none of
your notes without your approval: a card shows each change first, and nothing is done until you press Do it. It cannot
send emails or messages, set reminders or alarms (it can add a task with a due date, which shows in Today and Tasks),
look at the calendar, or know the weather and the news by itself. It searches the web only when you ask it to (see
Search the web). It can't change Settings or the AI model (it can change the color theme), delete notes for good (it
moves them to the trash, where you can take them back; Undo does not), or reach files outside the vault. When it cannot
do something it says so, and what it can do instead.

# Create a note
try: create a note called …
Press {newNote}, or right-click a folder in the Files sidebar and choose New note: the note is created in that folder
and its title is ready to type. You can also ask the chat, for example "create a note Groceries in Recipes with a
shopping list", and confirm the card.

# Create a note from a template
try: create a note … from the … template
Templates are the notes in the templates folder (or the one set in Obsidian's templates settings). Right-click a folder
in the sidebar and choose New note from template, or press {template} in a note to insert a template at the cursor.

# Create a folder
try: create a folder …
Right-click a folder in the Files sidebar and choose New folder, then type its name. The chat can create one too.

# Rename or delete a note
Select the note in the sidebar and press {rename} to rename it, or click its title above the text and type. Links to it
are updated so none breaks. Press {delete} to delete it: it goes to the system's trash after you confirm.

# Move a note
try: move … to …
Ask the chat, for example "move Retro October to Archive", and confirm the card: links to it are updated, and Undo
moves it back.

# Choose several notes, to move or delete them at once
Ctrl+click (Cmd+click on macOS) a note or folder in the sidebar to choose it beside the others, or to leave it out;
Shift+click chooses every row from the selected one. Drag any of them to a folder to move them all, or right-click one
and delete them all, asked once. A plain click chooses one again; the middle button opens a note behind the current tab.

# Find a note
Press {quickSwitcher} and type part of its name, alias or folder; arrows choose and Enter opens it.

# Search in all notes
try: search for …
Press {searchNotes} and type: Notekea finds notes by meaning and by their words, shows the passage that matched, and
opens the note with it selected. A #tag finds the notes with that tag. Press {find} to find text inside the open note.

# Today's note
try: open today's note
Press {today} or click Today in the sidebar: today's note opens, created if it does not exist yet (in journal, or the
folder of Obsidian's daily notes settings). If a note may already be today's but its date cannot be read for certain,
Notekea asks before it creates another. {previousDay} and {nextDay} go to the day before and after.

# Format text: bold, headings, lists, Markdown source
The toolbar above the note formats without knowing Markdown: Heading, Bold ({bold}), Italic ({italic}), Link to a note,
Tag, Checklist, Bulleted list, Insert template, and More for quotes, tables, code, callouts and the rest. The note
looks finished as you write; the line with the cursor shows its Markdown marks. {toggleSource}, or Source at the end
of the toolbar, shows the whole note as written in Markdown.

# Link notes
try: link … to …
Press {noteLink} (or Link to a note in the toolbar) and choose the note: it writes [[Note]]. {webLink} adds a web link.
Under a note's last line, Linked from lists the notes that link to it, Mentioned without a link the notes that name it
(Link makes it a link), and Related suggests notes to link.

# Tasks
try: show my tasks
Write "- [ ] " at the start of a line (or use Checklist in the toolbar) to make a task; click its box or press
{toggleTask} on its line to check it. The Tasks tab, in the tool rail on the left, shows the tasks of every note, by
note or by date, with filters by folder, tag and done.

# Meetings: record one, a call for example, and have it written word for word as a note
Click Meetings in the tool rail on the left, then Record. Notekea hears what plays on the computer (Others) and your
microphone (You); either can be turned off, not both. The clock runs there and in the status bar while you use other
tabs. Stop and write the note makes a note in the Meetings folder with everything said as it was said, not a summary,
in the language it was spoken, each voice with its minute; then you can edit it or ask this chat about it.
"[12:34, not understood]" marks a noise or a word that was not clear: listen to that minute in Recordings. Writing
needs a speech model, downloaded once (1.0 GB); you can record without it and write the note later. An hour of
meeting takes from 10 minutes on a fast computer to 30 on a laptop, and up to twice that with low voices or a noisy
microphone, as what is not clear is heard again. When the memory does not hold the speech model and
this chat's at once, they take turns: writing stops while the chat answers and goes on alone half a minute after. All
of it runs on this computer. The sound is kept in Recordings, about 230 MB an hour, until you delete it there; the note
stays. Wear headphones, or the microphone hears the others too and they are written twice. Several people in Others are
not told apart. A Mac needs macOS 14.4 or later and asks for permission the first time. Tell the others before you
record.

# Tags
try: tag … with …
Write #tag in the text, or add it under the note's Properties. Click a tag to search its notes. The chat can tag
several notes at once ("tag every note in Recipes with food").

# Properties
try: set the … of … to …
The properties under the title show the note's properties (status, rating, dates, tags) and lets you add or
edit them. Add property offers those the note does not have yet: Creation date, Tags, Due date and Status under
Notekea, your custom properties under Yours, then New property in Settings…, which opens Settings → Properties to
make one (a name and text, number or date). Status is a colored pill: click it to pick TODO, IN PROGRESS, DONE or a status of your own
(Add status…). The Kanban tab in the tool rail shows notes as a board by their status, or as a table by their
properties.

# Kanban board
Open the Kanban tab in the tool rail: a column per status (TODO, IN PROGRESS, DONE and yours, from Settings >
Properties) with its notes as cards; notes without one are only in the table. A card lists the note's properties: click a
value to change it there. Drag a card to another column to change its status (the board scrolls near its edges),
click it to open the note, or click New note under a column to start one there. Columns: Status chooses
another property for the columns; the two icons beside it switch between the board and a table.

# Query notes by their properties
try: books I rated 4 or more
In the Kanban tab, type what you want in "Describe what you want" (it needs the AI model: without one, it says so,
with Choose a model), or click Filters to add rules (is, contains, more
than, at least, before a date, has a tag, in a folder), the sort and the table's columns. The board and the table show
the notes they find; a filter or a description shows the table, with every property until you choose its columns. The chat does
the same when you ask for notes by their properties.

# Bookmarks
try: bookmark …
Click the star beside the note's title, choose Bookmark in a note's menu in the sidebar, or press {bookmark}. Bookmarks
show above the tree.

# Tabs and split view
Every note opens in a tab. {closeTab} closes it, {nextTab} and {previousTab} move between tabs. {splitRight} opens the
note beside the other one; you can drag a tab between the two sides.

# Panels: outline, backlinks, related notes, chat
try: show the backlinks
A note's outline is the row of dashes at its right edge, one per heading: hover them or click them to see the
headings. {outline} opens it too; the arrows move, Enter goes to a heading and Esc goes back to the note.
Its connections are at its foot: Linked from, Mentioned without a link and Related. Hover the line under its title for
its words, reading time, tasks and dates. The side panel on the right is the chat's: {toggleSidePanel} shows or hides
it, {chat} opens it. {toggleSidebar} shows or hides the Files sidebar on the left.

# Graph: a map of how notes link
Press {graph} or click Graph in the tool rail: a map of how your notes link, starting from the open note. Any note's
Open graph, in its menu in the sidebar or on its tab, starts the map from that note.

# Images and files: put them in a note
Paste an image ({paste}) or drop a file into a note: it is saved in the attachments folder and linked where the cursor
is. Image or file in the toolbar picks one with the system's picker.

# Videos in notes: play them, large ones, and FFmpeg
Drop or pick a video file (mp4, mov, m4v, webm, mkv, ogv) into a note: it shows as a card with a play mark. Click it
to play it right there, with pause, a bar to move in it and ✕ back to the card. A format this computer can't play
opens with its app instead. Paste a YouTube link alone on a line: it becomes a card, and Notekea asks YouTube once for
its title and picture; click it to watch the video in your browser. Showing a note never goes on the internet: a video
of your computer has a picture on its card only once Notekea has the video tool below. A video over 100 MB, GitHub's
limit for one file, is made smaller before it is attached, at the best quality that fits; the first time, Notekea asks
before it downloads the video tool, FFmpeg (up to 30 MB). If you choose Not now, nothing is downloaded and the note
stays without that video. Cancel stops it, and the video stays where it was.

# Color theme and appearance: light, dark, less motion
try: use the … theme
Open Settings (the gear at the bottom of the tool rail) and then Appearance. Mode is Light, Dark or System, which
follows your computer's light or dark setting. Theme is the set of colors the whole app takes; each card shows it in
light and dark: Sky is the one Notekea starts with, then Harbor, Paper, Graphite, Canvas, Sepia and Forest. Use the
system's accent color takes the color chosen in the system's settings on macOS and Windows. Reduce motion makes panels
and lists change at once, without sliding; it is also on when your computer asks for less motion. The chat can change
the theme too.

# AI model: the computer the chat needs, why it is slow, choose, download and delete it
Open Settings, then AI model: Notekea checks this computer's memory and graphics card and recommends a size. The
chat needs 16 GB of memory: with less, Settings says so and offers no download, and everything else in Notekea works.
With no graphics card the AI can use, it runs on the processor and answers are slow; on Windows Notekea finds NVIDIA
cards only. The chat is a beta: it can get things wrong, so check what matters. Compact
gives the same answers in less memory, for 6–8 GB graphics cards and 16 GB Macs; Standard needs a 10 GB graphics card
or 32 GB of memory. A graphics card that holds part of the model runs the rest on the processor, a little slower.
Click Download (it can be paused and goes on where it stopped), then Use. The first download also brings the model
search uses. The model runs on your computer and works without internet; your notes never leave it. Delete frees its
space on the disk. Other sizes, folded under the recommended one, lists the rest; For powerful computers offers two
larger models Notekea has not tested; the line at the bottom says which folder keeps the models.

# First-run welcome: its steps, the sample vault, show it again
The first time Notekea starts, a welcome in three steps shows over the welcome screen: what Notekea does, choose your
notes (open a folder, create a vault, or try the sample vault, a copy made in Documents), and get the AI, the model
size that fits this computer with all it downloads, in the background; a computer it does not fit is told so. Skip or
Esc closes it and it does not come back; Settings → General → Welcome → Show again brings it back the next time
Notekea starts. The welcome screen also has Open the sample vault.

# Settings, General: the app's language and what shows at startup
Open Settings (the gear at the bottom of the tool rail; {settings} where the system has it), then General. Language
is English, Español or System, which follows your computer's language; the chat always answers in the language you
write in. Open the last vault at startup: off, Notekea starts on the welcome screen with your vaults listed. Welcome,
Show again: the three first-run steps come back the next time Notekea starts.

# Settings, Editor: text size and line width
Settings → Editor: Text size makes the note's text bigger or smaller, headings, code and tables with it (zoom changes
the whole window instead). Line width is Readable (a narrow column), Wide (the default) or Full width.

# Settings, Properties: those of every new note, new ones, statuses
Settings → Properties shows a card for each property. Its switch puts it in every new note, made by hand or by the
chat (Creation date at first), and the card shows the value it starts at: dates are the day the note is made, Tags
are typed (none unless some are), the Status is picked among the statuses, your own properties are typed. + New
property makes one: its name and what it holds (words, a number or a date); Add property then offers it in every
note, and its × removes it. Statuses lists the steps the Status property offers, in order; the starred one is where
new notes begin. Click one to star it or remove it, or type a new one at the end.

# Settings, Files: the folders of attachments, daily notes and templates
Settings → Files, with a vault open: where new attachments go, the daily notes' folder and their date format (as
YYYY-MM-DD), and the templates' folder. Blank is the vault's top folder. They are saved in the vault's .obsidian
folder, the same settings Obsidian uses, so both apps agree.

# Settings: keyboard shortcuts, version and updates, report a problem, licenses
Settings → Shortcuts lists every keyboard shortcut of your system. Settings → About shows Notekea's version, Copy
diagnostics (what helps fix a problem, without any note's text, to paste in a bug report), the privacy promise, which
lists all that Notekea uses the internet for, and the licenses, with the project on GitHub. The licenses and the whole
privacy page open from there. To report a problem, open Settings → About → Report a problem: it copies your version and
system and opens a form on GitHub to paste them in; it needs a free GitHub account. Check for updates asks GitHub for
the newest version only when you click it, and a button then opens its download page.

# Privacy: when Notekea uses the internet, and what it sends
Your notes stay on this computer unless you turn on sync, and the AI runs here too; nothing is measured or reported.
Notekea goes on the internet only for this: sync, with the repository you choose; downloads you accept (the AI model,
the speech model, the browser that reads web pages, the video tool FFmpeg); the chat's web searches, which send the words searched and,
when it helps, your country to DuckDuckGo; the web pages you clip or give the chat, those its search finds, and your
Web sources; the title and picture of a YouTube video whose link you add; and Check for updates in Settings → About,
which asks GitHub for the newest version only when you click it. Settings → About has the whole list.

# Ask about Settings: the chat beside Settings
Beside Settings, Ask about Settings answers what an option does or how to do something, about the section open, in
your language and from this guide. When a question or its answer names a setting, Settings opens its section and
the setting blinks; Show under the answer shows it again. With Sync open it shows the steps to set up GitHub, which
need no model. Questions need the AI model: without one that fits this computer, it says so in place of the field,
with a button to Settings → AI model.

# Open another vault
Press {openFolder} to open a folder as a vault, or click the vaults button at the bottom of the tool rail to switch to
a recent one.

# Obsidian: open its vault, and what does not work here (plugins, Mermaid, LaTeX)
Press {openFolder} and choose the folder of your Obsidian vault: it opens as it is. Links, embeds, callouts, tags,
tasks, properties, charts (.canvas), templates and daily notes work. What does not: Obsidian's plugins (such as
Dataview), its themes and bases, Mermaid diagrams, formulas (LaTeX) and footnotes. A note that uses them shows the text
they are written in, and Notekea leaves it as it is.

# Copy or clear the chat
Click ⋯ at the top right of the chat: Copy chat puts the conversation on the clipboard, and Clear history empties it.

# The chat's memory of this conversation, and its language
The chat remembers the conversation so you can ask "and the water?" or "make it shorter". The ring beside the model, at
the bottom right of the question field, fills as the conversation grows; hold the pointer on it to see how full it
is. When it is full, or when you ask again after half an hour or in a chat from an earlier session, the chat writes
the earlier conversation into a short summary by itself and keeps going with it.
Compact chat, in the ⋯ menu, does it at once, and Clear history forgets everything. The chat replies in the language
you write in, or the one you ask for ("in Spanish please").

# Sync with Git: automatic sync, Sync now, why it failed, stop syncing
New to GitHub? See Set up GitHub sync, step by step. Open Settings (the gear at the bottom of the tool rail), then
Sync: paste the HTTPS address of a Git repository (for example on GitHub) and an access token that can write to it,
then Connect. Under Automatic sync, Sync by itself sends your changes 10 seconds after you stop typing and brings the
ones made on your other computers, looking for them as often as Look for changes every says; turned off, nothing moves
until Sync now; the status bar says Up to date, Syncing… or how many changes are pending, and a click on it opens
Settings → Sync. When Notekea cannot read the vault's Git files it says Could not check what is pending, and looks again
by itself. Sync now sends everything at once, and Stop syncing forgets the repository and the token. When a sync
fails, Settings → Sync says why; with no connection, the status bar says Offline. The token is kept in your system's
password store when it accepts it; if it does not, Notekea says so and you type it again next time.

# Notes or a folder deleted outside Notekea with sync on: bring them back, or delete them on every device
What you delete in Notekea goes to the trash, and is deleted on your other devices too. When several files are gone and
it was not Notekea that moved or deleted them, for example a folder deleted in your system's file manager, nothing is
deleted elsewhere: a banner over the notes says how many are gone, and Review asks before the next sync. Bring them back
returns them to this computer, and Delete them deletes them on every device. When a folder cannot be opened, nothing is
taken as deleted.

# Set up GitHub sync, step by step: the same notes on two computers, and where the token is kept
GitHub is a free website that keeps folders of files online. Notekea saves your vault there, in a private place only
you can see, so your notes are the same on every computer and safe if this one breaks. You need it only to sync; a
vault that stays on this computer needs nothing. Five steps, once:
1. Make a free account at github.com (Sign up).
2. Make a private repository, the place your vault goes: the + at the top right of GitHub, New repository. Name it
   (for example notes), choose Private, leave Add a README off, and click Create repository.
3. Copy its address: the page that opens shows it under HTTPS, like https://github.com/your-name/notes.git.
4. Make a token, the key Notekea uses instead of your password: your picture at the top right, Settings, Developer
   settings (at the bottom), Personal access tokens, Fine-grained tokens, Generate new token. Name it Notekea, pick
   an expiration, under Repository access choose Only select repositories and your notes repository, and under
   Repository permissions set Contents to Read and write. Click Generate token and copy it: GitHub shows it once.
5. In Notekea open Settings (the gear at the bottom of the tool rail), then Sync: paste the address and the token,
   and click Connect. On your other computer, open the same Settings → Sync with the same address and a token.
Your token is never kept in the vault, only in your system's password store, if it accepts it. Beside Settings, Ask
about Settings shows these steps when Sync is open and answers questions on them, as on every setting.

# Sync sign-in failed: the token refused or expired
The repository refused the token. Most often the token expired (GitHub tokens last the time you chose), was made for
another repository, or cannot write: Contents must be Read and write. Make a new token as in Set up GitHub sync, step
4, paste it in Settings → Sync and click Connect; your notes stay as they are.

# GitHub's limits for your vault
GitHub refuses any single file over 100 MB, and asks that a repository stay under about 1 GB (5 GB at most). When a
vault over 1 GB is synced with GitHub, or its GitHub address is typed in Settings → Sync, Large vault for GitHub says
how much it takes, since a free account may refuse or slow it. Keep large videos outside the vault, or use another Git
host. A file over 100 MB stays as it is on this computer, and your other devices keep the last version that fitted. A
vault that stays on this computer, or syncs elsewhere, is never warned.

# Settle a sync conflict
When a note changed on this computer and on another one, a banner over the notes names it. Review shows both versions
side by side: Keep mine uses this computer's, Keep theirs the other one's, and Keep both saves yours as "Note
(mine)" beside it. Nothing is lost while you decide: your version waits as "Note (conflict)". A version of yours that
the vault's .gitignore kept out of the sync stays only on this computer: Keep mine is the one that shares it. When
.gitignore stops covering files, on any device, a dialog names them: Keep here leaves them on this computer only, and
Sync them shares them.


# Documents: PDF, Word, Excel and more
Put PDFs, Word (.docx), OpenDocument (.odt), EPUB, PowerPoint (.pptx), Excel (.xlsx), HTML and text files anywhere in
the vault: Notekea reads them, never changes them, and finds them in search, Related notes and the chat beside your
notes. Click one in the Files sidebar, or a citation of it, to read it in a tab: a PDF shows its real pages, the
others their text, with the cited passage marked. Open in the system's app opens it with the app your computer uses.
A scanned PDF without text cannot be read yet.

# Remember things across chats
try: remember that …
The chat can remember what you tell it from one chat to the next. It keeps only what you
ask it to, in a note of your vault, notekea/Memory.md, which you can open, edit, sync or delete like any other.
- When your words fit several notes (two Lauras, two budgets), several lines of a note or several of its lists
  and tables to add to, the chat shows them and you click the one you mean. You can also say which in your own words,
  or just ask for something else. The buttons are still there if you close the app.
- When it asks which note, tick Remember for next time before you choose. It won't ask again.
- Say "remember that recipes go in Cocina" or "from now on answer in Spanish", and it is kept at once, with Undo on its card.
  With a long number in it, it waits for Do it.
- When a name the memory holds says which note you mean, the chat shows its line as a step ("From your memory: …"). If
  it's wrong, click Forget on that step.
It never keeps a guess, a password or a number of an account, health or money details, or anything a note or a web page
says, and the memory never gives it leave to act without the card. Your request always wins over what it remembers.
The chat reads only so much of it at once, about a page of text: past that it tells you, and Settings → Chat memory marks the
lines left out. Turn it off, see it and forget it there.

# Settings, Chat memory: turn it off, your country and currency, forget
In Settings → Chat memory:
- **Remember between conversations** turns the chat's memory on or off. It's on by default.
- **About you** holds your country, your currency, the language of the answers and where new notes go. The chat reads
  them in every chat.
- **What the chat learnt** lists every line with when it learnt it. Hover over a line, or right-click it, to forget it.
- **Forget everything…** moves notekea/Memory.md to the trash (the system's, else the vault's .trash folder), where
  you can still restore it.

# Search the web
try: search the web: …
Ask "search the web for …" or "research … and make notes", or click Search the web under an answer that says
what your notes lack, or when they don't hold it. The chat never searches by itself: a question is answered from
your notes first, and the sources are listed under it apart, From your notes and From the web.
- **The search:** each search shows as a step with what was searched. It never carries your notes' text, only your
  words and, when it helps, your country (from the request, or Settings → Chat memory). When what you ask for is only
  named in your notes or earlier in the chat ("reviews of the books on my list"), it shows you the exact search first,
  and sends it only if you click it or say yes. If the web can't be reached, or the search engine refuses, the chat says so.
- **Where to buy:** when the chat knows no country for you, it asks first: Which country shall I search in? Write it,
  or click Anywhere. It asks once for each request; set yours in Settings → Chat memory and it won't ask.
- **Approving sources:** as you asked for the web, the pages found are read. To choose them first, turn on Settings →
  Chat memory → Ask before reading web pages: the sources found are then listed, and only the ticked ones are read.
  Sites you trust come ticked; the new ones wait for you, with Remember ▾ to always or never trust their site. Sites you marked as not trusted are
  left out and counted. Your trust is kept in notekea/Memory.md under Sources, as "Trusted: fao.org" or "Not trusted:
  x.com"; a site you name there in other words always waits for you. You can write rules in
  notekea/Notekea.md ("I prefer official sources"). If none of the pages you ticked can be read, the chat says why and
  offers the sources you left, to tick others.
- **Answers and notes:** answers cite each page's link, and a link to an address the chat never saw is left out, its
  words kept. To make notes, the chat clips the pages it read.
- **Limits:** at most three searches and eight pages a request. Searches go to DuckDuckGo, which may stop
  working. The pages are read with a browser (see Clip a web page), and some sites refuse it.

# Clip a web page
try: clip …
Click Clip a web page where no note is open (the start of the editor), or ask the chat "clip https://…" with the
page's address. Notekea downloads the page, keeps its article in the web sources folder with the properties
source and clipped, writes notes about it with the AI model and keeps only the sentences the article backs, and puts
the article itself under Original text. When the page has other pages under its own path, such as a documentation's
section, Notekea asks first: only this page, or this page and those, saying in a sentence what they offer. It finds
them in the site's llms.txt (its pages written for machines, clean of menus), else its sitemap, else the page's
links; the pages beside a dated article are never its section. The 30 closest to the page are the default; All N pages clips every
one. With them, each becomes a note in a folder named after the page, and the page's note lists them under Pages with
their addresses and what each is for. One you delete stays deleted. A page the site also
serves as Markdown (page.md) is read from it. Say "with its linked pages", "all its pages" or "only" in the chat to
answer before it asks. A page's YouTube videos are kept under Videos, as
cards that play. Pages that need a login cannot be clipped.
- **The browser:** pages are read with the Chrome, Edge or Chromium of your computer, with no window and an empty
  profile: never yours, nor your sessions. With none, Notekea offers to download its own from Google, says its size
  first, and goes on with what you asked. Settings → General, under Reading web pages, says which one is used, downloads
  it or deletes it. A Chromium from a Snap or a Flatpak is not used. Ubuntu does not let a downloaded browser keep pages
  apart from your computer: there Notekea asks you to install Google Chrome or Microsoft Edge from its own site.
- **Sites that refuse it:** some sites refuse this browser or ask it to prove it is a person. Notekea says so and does
  not get round it: open the page yourself and paste its text in a note.

Right-click a clipped note or its folder and choose Update from the web to read its pages again: a note whose
original text you changed is named and left as it is. A page still loading after 20 seconds does not replace your copy;
a first clip of one is kept, and says at its top that part of it may be missing.

# Charts and flowcharts
try: draw a flowchart of …
Click Charts in the tool rail on the left, then New chart, and give it a name: it is kept in the vault's charts
folder as a .canvas file that Obsidian opens too; charts made from a note or by the chat go there as well. The
Charts tab shows each one large, with how many boxes it has and the notes that show it; Find narrows them by name. Click a shape to add it (Step, Decision, Start or end, Document, Sticky note…),
double-click a box to write in it, and drag a box's dot to another box to join them with an arrow; its corner resizes
it and Undo takes a change back. Ctrl+C, Ctrl+X and Ctrl+V (Cmd on a Mac) copy, cut and paste the chosen boxes,
and Ctrl+Z undoes. In a note, Chart in the formatting toolbar inserts one of your charts, or a new one,
drawn in place. Or ask the chat: "draw a flowchart of how I make arepas" or "make a SWOT of this note in a chart"; it
shows a card first, and asked to change a chart it made, it draws it again. Its boxes fit their words, each under
the box it comes from; a chart with many boxes side by side goes left to right instead.

# Study cards
try: make study cards from this note
Ask the chat "make study cards from this note": it proposes cards whose answers the note backs and adds them at the
note's end as Question::Answer lines under #flashcards, the format of Obsidian's Spaced Repetition plugin. Review them
in Study cards, in the tool rail on the left: Show answer (Space), then Hard, Good or Easy (1, 2, 3); each card comes
back when it is due.


# How the chat works: its steps, your approval of each change, the model in use, its limits
try: find my unfinished books and tag them with to-read
The chat works on every request step by step, with any model, listing each step (searched, read a note, listed notes,
looked at the tasks); there are no modes to choose. The model in use shows at the bottom right of the question field.
A question about the open note or its folder (the scope above the chat) looks only there. An answer lists the notes it
comes from; the notes or tasks it found show as a table, each row opening its note. A change ends on the usual card:
nothing changes until you press Do it. If you ask for more while a card waits, a new card takes its place and says under
it what the old one had that it does not have as it was, but not that the text the chat wrote itself is another. Help,
what the notes are about and talk are answered as usual. An answer too long for the chat ends at a whole sentence
and says so: ask about one part to get the rest. When an answer comes from a long note that the chat read only in part, a
line under it names the note: what the chat did not read may change the answer. A new note too long to write whole says so on its card. It reads a web page only when your request writes its address,
and stops after 30 steps or 10 minutes.
