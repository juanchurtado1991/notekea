# Privacy

Your notes are files in a folder of your computer, and the AI that reads them runs on your computer too. Notekea has no
account, no telemetry and no servers of its own. Nobody, its author included, gets your notes or knows that you use it.

Notekea does use the internet for some things. This page lists all of them: what is sent, to whom and when. Whoever
answers a request on the internet always sees your IP address, as with any website.

## What leaves your computer

| What for | When | What is sent | To whom |
|---|---|---|---|
| **Sync** | Only if you connect a repository in Settings → Sync, or import a vault from a repository when you open Notekea, which connects it too. Then, by itself, 10 seconds after a change, when the vault opens, and as often as you choose; or only when you click Sync now, if you turn automatic sync off | The files of your vault: your notes with their history, attachments, and what the chat remembers about you (`notekea/Memory.md`). Each sync is signed with the name and e-mail that Git has set up on your computer, or with "Notekea" if it has none | The Git repository you chose, such as one of yours on GitHub, with the access token you gave |
| **The AI model** | When you click Download. The first one also brings the model that sorts search results | Only the request for the file | Hugging Face |
| **The speech model** that writes your meetings | When you click Download in Meetings | Only the request for the file | Hugging Face |
| **FFmpeg**, the tool that makes videos smaller | The first time you add a video over 100 MB, if you accept when Notekea asks | Only the request for the file | Maven Central |
| **A browser to read web pages** | When you say so, if your computer has no Chrome, Edge or Chromium | Only the request for the file | Google |
| **Web search** | When you ask the chat to search the web, accept its offer to, or give it a page's address, which lets it search too | The words searched, which the chat shows you. They come from what you asked and from what the chat remembers about you (`notekea/Memory.md`); your country goes with them when it helps. If the search needs words that are only in your notes or earlier in the chat, you see it first, and it is not sent until you accept it | DuckDuckGo |
| **Reading web pages** | When you ask the chat to search the web, or give it a page's address | The request for the page, as when you visit it. The page may contact other sites to finish loading | The site of the page, and the ones it uses |
| **Clipping a web page** | When you clip a page. If you accept, the pages under it too | The same as reading it, and the site's list of its pages | The same |
| **Updating clipped pages** | When you ask. Also by themselves every day, week or month, while a vault is open, if you turn that on in Settings → General (it is off at first) | The same as reading them | The same |
| **YouTube videos** | Once, when you paste a video's link in a note, to get its title and picture | The video's address | YouTube (Google) |
| **Check for updates** | When you click it, in Settings → About. Never by itself | The request for the number of the newest version, with the app's name. GitHub sees your IP address, and nothing else is sent | GitHub |
| **Opening a link** | When you click a link or a YouTube video | It opens in your own browser, which has its own rules | The site you open |

**Web pages are read without asking you page by page.** When you ask the chat to search the web, it searches, and reads
the pages it finds. To choose them yourself first, turn on Settings → Chat memory → Ask before reading web pages.

Pages are read with the Chrome, Edge or Chromium installed on your computer, or with the one Notekea downloaded. Notekea
starts it with no window and with an empty profile of its own, deleted afterwards: it does not use your profile, so it
has none of your history, cookies, passwords or signed-in sites. Notekea never opens addresses of your home or office
network this way.

**Showing a note never uses the internet.** An image that a note links from a website is not fetched, and a video on
your computer has a picture only once FFmpeg is here.

## What never leaves on its own

- **Crash reports.** If Notekea fails, it saves a report on your computer. You may copy it, or open GitHub's form in
  your browser and paste it there. It is sent only if you send it.
- **Copy diagnostics** (Settings → About) puts the version, your system and the last log lines on the clipboard, with no
  note's text. Where you paste them is up to you.
- **Report a problem** (Settings → About) puts the version and your system on the clipboard, and opens GitHub's form in
  your browser. It is sent only if you send it.
- **Your meetings** are recorded only while you have clicked Record, and the status bar says so. Their sound and their
  text are never sent: the model that writes them runs on your computer.
- **Your chats** stay in Notekea's folder. They are not in the vault, so sync does not send them.

## Where everything is kept

**Your vault**, the folder you chose, holds your notes, their attachments, what the chat remembers (`notekea/Memory.md`)
and what you deleted (`.trash`, when the system's trash could not take it). Sync leaves `.trash` out.

**Notekea's own folder** holds everything else: settings, the search index, your chats, unsaved text it rescued,
pictures of videos, logs, crash reports, the sound of the meetings you recorded (`recordings`) until you delete it, and
the downloaded models, FFmpeg and browser.

| System | Notekea's folder |
|---|---|
| Windows | `%APPDATA%\Notekea` |
| macOS | `~/Library/Application Support/Notekea` |
| Linux | `~/.local/share/notekea` (or `$XDG_DATA_HOME/notekea`) |

**Your access token for sync** is kept in your system's own password store (Credential Manager on Windows, Keychain on
macOS, the keyring on Linux) if it accepts it, under the name "Notekea sync". If it does not, the token is not kept
anywhere: Notekea says so, and asks for it again after a restart. Stop syncing, in Settings → Sync, deletes it.

Uninstalling Notekea leaves your vault and Notekea's folder where they are. The [README](README.md#uninstall) says how
to delete the rest.

## If this page is wrong

What Notekea does with the internet can be checked in its source code. If you find something that this page does not
say, it is a bug: please [report it](docs/SECURITY.md).
