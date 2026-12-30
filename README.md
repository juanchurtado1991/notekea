# Notekea

**Your notes, connected by an AI that lives on your computer.** Notekea is a free app to write notes and ask them
questions. The AI runs on your own machine: your notes are not sent to anyone to be read.

> **Status:** getting ready for version 1.0. What changes is in the [changelog](CHANGELOG.md).

<!-- Pictures: they are attached to the release, never committed. Take these marks away once they are there.
<picture>
  <source media="(prefers-color-scheme: dark)"
    srcset="https://github.com/juanchurtado1991/notekea/releases/download/v1.0.0/notekea-note-dark.png">
  <img alt="A note open in Notekea, with the folders on the left"
    src="https://github.com/juanchurtado1991/notekea/releases/download/v1.0.0/notekea-note-light.png">
</picture>
<picture>
  <source media="(prefers-color-scheme: dark)"
    srcset="https://github.com/juanchurtado1991/notekea/releases/download/v1.0.0/notekea-chat-dark.png">
  <img alt="The chat answering from the notes, with the notes it read listed under the answer"
    src="https://github.com/juanchurtado1991/notekea/releases/download/v1.0.0/notekea-chat-light.png">
</picture>
-->

## What it does

- **Write notes** with headings, lists, tasks, tables, pictures and videos. Each note is a plain text file (Markdown) in
  a folder you choose, so any other app can open it.
- **Ask your notes (beta).** "What did I agree with Laura?": the chat answers and lists the notes it read, so you can
  check it. It can also change your notes, but only after showing you the change and you clicking Do it.
- **Find related notes.** Beside the note you are reading, Notekea shows others about the same idea.
- **Search by meaning**, not only by the exact words.
- **Record a meeting** or a call, and have what was said, word for word, as a note. It is written on your computer.
- **Keep web pages** as notes, draw charts, study with cards, and see your tasks together.
- **Sync, if you want it,** between your computers through a private repository of your own, for example on GitHub.
- **Works without internet**, except for what needs it by its nature. [Privacy](PRIVACY.md) lists each thing that uses
  it.

**The chat is a beta.** It runs on a model small enough for a home computer, and it makes mistakes: it may leave
something out or misread a note. Check what matters in the notes it lists.

## What you need

| | To write and search notes | To use the chat too |
|---|---|---|
| **System** | Windows or Linux (Ubuntu or Pop!_OS 22.04, Debian 12, or later) with a 64-bit Intel or AMD processor, or a Mac with Apple silicon (M1 or later) | The same |
| **Memory** | 8 GB | 16 GB |
| **Free disk** | About 1 GB | About 8 GB |

- **Macs with an Intel processor are not supported.** The library that runs the AI does not work on them.
- **The chat's model is a separate download**, which Notekea offers you: 6.0 GB (Compact, for 16 GB of memory) or 6.7 GB
  (Standard, for 32 GB, or 16 GB with a graphics card of 10 GB), and 0.4 GB more for the model that sorts what a search
  finds. Notekea looks at your computer and says which one suits it.
- **Writing a recorded meeting** takes a separate download too, of 1.0 GB, and no graphics card. On a Mac, recording needs
  macOS 14.4 or later.
- **Without a graphics card the chat is slow.** On Linux, the chat uses the card from Ubuntu and Pop!_OS 24.04 and
  Debian 13 on; on older ones it runs on the processor.

## Install

Download the file for your system from the [releases](https://github.com/juanchurtado1991/notekea/releases):

| System | File |
|---|---|
| Windows | `Notekea-<version>.msi` |
| Mac with Apple silicon | `Notekea-<version>.dmg` |
| Ubuntu or Pop!_OS 22.04, Debian 12, or later | `notekea_<version>_amd64.deb` |

### First launch

**Your system will say that it does not know who made Notekea.** That is expected. Windows and macOS trust apps whose
author pays a yearly fee for a certificate, and Notekea, which is free, does not have one. The warning does not mean
that something bad was found. Download Notekea only from the page above; you confirm once, and then it opens like any
app.

- **Windows.** A blue window says "Windows protected your PC". Click **More info**, then **Run anyway**. If Windows then
  asks whether to allow an app from an unknown publisher, click **Yes**.
- **macOS.** Open the `.dmg` and drag Notekea to Applications. The first time you open it, macOS says it cannot check it
  for malicious software. Click **Done**, open **System Settings › Privacy & Security**, scroll down, click **Open
  Anyway** next to Notekea and confirm.
- **Linux.** Double-click the `.deb` to install it with your software center, which may say it comes from outside its
  store; or run `sudo apt install ./notekea_<version>_amd64.deb`. Then open Notekea from the applications menu.

To check that a download arrived whole, compare it with `SHA256SUMS.txt`, beside the installers: `sha256sum -c
SHA256SUMS.txt` on Linux, `shasum -a 256 -c SHA256SUMS.txt` on macOS.

### Screen readers on Windows

Notekea talks to screen readers through Windows' Java Access Bridge. NVDA, once installed, turns it on by itself. If
yours reads nothing in Notekea, look for "Java Access Bridge" in its help: some need it turned on once.

## Uninstall

- **Windows:** Settings › Apps › Installed apps › Notekea › Uninstall.
- **macOS:** drag Notekea from Applications to the Trash.
- **Linux:** `sudo apt remove notekea`, or your software center.

**Your notes are never deleted by this.** Notekea's own folder stays too, and with the AI model it can hold more than 6
GB. It has your settings, your chats, the search index and what was downloaded.

**Before you delete that folder, look in its `unsaved` folder.** It keeps text that Notekea could not write into a note.
If there is something in it, open Notekea, and then the notes named in each `note.txt`: the text comes back. It is also
in each `unsaved.md`, which any text editor opens. If you delete the folder, that text is lost.

| System | Folder to delete |
|---|---|
| Windows | `%APPDATA%\Notekea` (paste it in File Explorer's address bar) |
| macOS | `~/Library/Application Support/Notekea` (in Finder: Go › Go to Folder…) |
| Linux | `~/.local/share/notekea` |

To free only the model's space, use Delete in Settings → AI model. If you used sync, click Stop syncing before you
uninstall, so that its access token is deleted from your system's password store.

## If you come from Obsidian

Open your vault's folder: nothing is imported or converted, and both apps can use it. Notekea reads and writes
Obsidian's links, embeds (whole notes, headings and blocks), callouts, tasks, tags, properties and `.canvas` files, and
follows its folders for attachments, daily notes and templates.

What Notekea does **not** do:

- **Plugins**, and what they add to a note: Dataview queries, Templater commands, Excalidraw drawings. Their text is
  left as it is.
- **Themes and CSS snippets** of Obsidian. Notekea has its own themes.
- **Math** (`$…$`), **Mermaid diagrams** and **footnotes** are shown as they are written, not drawn.
- **Bases** (`.base` files).
- **Bookmarks** are Notekea's own: those you made in Obsidian are not shown.
- In templates, only `{{date}}`, `{{time}}` and `{{title}}` are filled in.
- **Obsidian Sync and Publish.** Notekea syncs with Git.
- There is no phone app.

## Build from source

Requirements: JDK 21 and Git.

```bash
git clone https://github.com/juanchurtado1991/notekea.git
cd notekea
./gradlew :app:run
```

Run lint, tests and coverage:

```bash
./gradlew check koverVerify
```

## Tech stack

Kotlin Multiplatform, Compose Multiplatform (desktop), llama.cpp for local inference, Lucene for hybrid search, JGit for
sync, Koin and MVI. The list, with the reason for each library, is in [`LIBRARIES.md`](docs/LIBRARIES.md).

## Contributing

Contributions are welcome. Start with [`CONTRIBUTING.md`](docs/CONTRIBUTING.md), [`GUIDELINES.md`](docs/GUIDELINES.md)
and [`PLATFORM_GUIDELINES.md`](docs/PLATFORM_GUIDELINES.md). Security issues: see [`SECURITY.md`](docs/SECURITY.md).

## License

Notekea is under the [Apache License 2.0](LICENSE). The licenses of the libraries, fonts, icons and models it uses come
with the app, in Settings → About → Open licenses; [`NOTICE`](NOTICE) says what it bundles besides libraries.
