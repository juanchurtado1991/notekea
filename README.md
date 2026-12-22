# Notekea

**Your notes, connected by local AI.** Open your Markdown folder and ask it anything: Notekea links related notes
and answers with exact citations — all on your machine.

> **Status:** early development. Nothing is released yet; follow the [changelog](CHANGELOG.md).

## Why Notekea

- **Private by design.** The AI runs on your computer. No account, no cloud, no telemetry.
- **Zero setup.** No Ollama, Docker or API keys: download the app, pick a model with one click, done.
- **Works with the notes you already have.** Notekea opens a plain folder of Markdown files, including an
  Obsidian vault, without importing or changing anything.
- **Answers you can verify.** Every answer cites the note and paragraph it came from.
- **Related notes, automatically.** While you read or write, Notekea surfaces notes about the same idea, even if
  you never linked them.
- **Sync with Git.** Optional automatic commit, pull and push of your vault.

Planned for the MVP: Windows, macOS and Linux desktop. Mobile comes later. See the [roadmap](docs/ROADMAP.md).

## Install

Each [release](https://github.com/juanchurtado1991/notekea/releases) has an installer per system: `Notekea-<version>.msi`
for Windows, `Notekea-<version>.dmg` for macOS and `notekea_<version>.deb` for Debian, Ubuntu and Pop!_OS.
`SHA256SUMS.txt` holds their checksums, so `sha256sum -c SHA256SUMS.txt` (or `shasum -a 256 -c` on macOS) can check
a download.

### First launch

Notekea is not code-signed yet: a signature costs a yearly fee the project does not pay before it has users (see the
roadmap, 5.3). So the first time, your system asks you to confirm that you want to open it. After that it opens like
any app.

- **Windows.** SmartScreen says "Windows protected your PC". Click **More info**, then **Run anyway**.
- **macOS.** macOS says it cannot check Notekea for malicious software. Click **Done**, open **System Settings ›
  Privacy & Security**, scroll down and click **Open Anyway** next to Notekea, then **Open**.
- **Linux.** Nothing to confirm: double-click the `.deb` to install it with your software center (or run
  `sudo apt install ./notekea_<version>.deb`) and open Notekea from the applications menu.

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

Kotlin Multiplatform, Compose Multiplatform (desktop), llama.cpp for local inference, Lucene for hybrid search,
JGit for sync, Koin and MVI. The full list, with the reason for each library, is in [`LIBRARIES.md`](docs/LIBRARIES.md).

## Contributing

Contributions are welcome. Start with [`CONTRIBUTING.md`](docs/CONTRIBUTING.md), [`GUIDELINES.md`](docs/GUIDELINES.md) and
[`PLATFORM_GUIDELINES.md`](docs/PLATFORM_GUIDELINES.md). Security issues: see [`SECURITY.md`](docs/SECURITY.md).

## License

[Apache License 2.0](LICENSE)
