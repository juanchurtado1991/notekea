package app.notekea.autotest.cases.m4

import androidx.compose.ui.input.key.Key
import app.notekea.autotest.ChatModels
import app.notekea.autotest.cases.m1.PLAYGROUND
import app.notekea.autotest.cases.m1.openPlayground
import app.notekea.autotest.cases.m3.MODEL_CASE_TIMEOUT
import app.notekea.autotest.cases.m3.awaitReply
import app.notekea.autotest.cases.m3.expectAnyText
import app.notekea.autotest.expectNoSidePanel
import app.notekea.autotest.notekea
import com.testbuddy.CaseFailure
import com.testbuddy.CaseScope
import com.testbuddy.ManualReason
import com.testbuddy.SuiteBuilder
import org.eclipse.jgit.api.Git
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.time.Duration.Companion.minutes

private const val REMOTE = "remote.git"
private const val OTHER = "Other computer"
private const val ADDRESS_HINT = "https://github.com/you/notes.git"
private const val NOTE = "Welcome.md"
private const val UP_TO_DATE = "Up to date"
private const val REMOTE_WAIT_MILLIS = 40_000L
private const val POLL_MILLIS = 500L
private val SYNC_TIMEOUT = 2.minutes
private const val HELP_FIELD = "Ask about a setting…"
internal const val AI_MODEL_INTRO = "Chat answers from your notes with a model that runs on this computer"
private const val FIRST_STEP = "1. Make a free account at github.com."
private const val TOO_LARGE = "Large vault for GitHub"
private const val GITHUB_ADDRESS = "https://github.com/ana/notes.git"

// A vault past GitHub's 1 GB, written as a sparse file: it takes no room on the disk.
private const val LARGE_BYTES = 1_100_000_000L

/**
 * The Git sync cases: the Playground Vault synced with a repository on disk (a bare one made by the case, `file://`),
 * and the other computer played with a clone of it, so no account or network is needed; GitHub with a token is manual.
 */
fun SuiteBuilder.syncCases() {
    connectAndCommit()
    conflict()
    gitHub()
    helpAndSize()
    helpAnswers()
    helpShows()
    helpWithoutModel()
}

private fun SuiteBuilder.connectAndCommit() {
    automated(
        "4.2-01",
        "Settings → Sync connects the vault to a repository, and an edit reaches it by itself",
        SYNC_TIMEOUT
    ) {
        val remote = bareRemote()
        connect(remote)

        expectInRemote(remote, NOTE) { it != null }

        Files.writeString(file("$PLAYGROUND/Synced.md"), "# Synced\n\nWritten on this computer.\n")

        expectInRemote(remote, "Synced.md") {
            it?.contains("this computer") == true
        }

        expectText(UP_TO_DATE)
    }
}

private fun SuiteBuilder.conflict() {
    automated(
        "4.2-02",
        "A note changed on both computers shows a banner, both versions, and Keep mine settles it",
        SYNC_TIMEOUT
    ) {
        val remote = bareRemote()
        connect(remote)

        expectInRemote(remote, NOTE) { it != null }

        changeOnOtherComputer(
            remote,
            "# Welcome\n\nChanged on the other computer.\n"
        )

        Files.writeString(file("$PLAYGROUND/$NOTE"), "# Welcome\n\nChanged on this computer.\n")
        click("Sync now")

        expectText("Changed here and on another computer: Welcome")
        clickIcon("Close")
        expectNoText("Stop syncing")
        click("Review")
        expectText("Welcome changed in two places")

        expectText("Changed on this computer.", true)

        expectText("Changed on the other computer.", true)

        click("Keep mine")

        expectFile("$PLAYGROUND/$NOTE", containing = "Changed on this computer.")

        expectNoFile("$PLAYGROUND/Welcome (conflict).md")
        expectNoText("Review")

        expectInRemote(remote, NOTE) {
            it?.contains("this computer") == true
        }
    }
}

private fun SuiteBuilder.gitHub() {
    manual("4.2-03", ManualReason.SYSTEM) {
        prepare(PLAYGROUND)

        title(
            "La bóveda se sincroniza con un repositorio privado de GitHub mediante un token, " +
                "en dos computadoras"
        )

        steps(
            "1. En github.com crea un repositorio privado sin archivos, y un token de acceso " +
                "personal fine-grained que pueda leer y escribir su contenido.\n2. En Notekea " +
                "abre la Playground Vault, haz clic en Ajustes (el engranaje abajo en la barra " +
                "estrecha de la izquierda) y luego en Sincronización; pega la dirección HTTPS " +
                "del repositorio y el token, y haz clic en Conectar.\n3. Cambia una nota, espera " +
                "15 segundos y mira el repositorio en github.com.\n4. En una segunda computadora " +
                "(o una copia de Notekea QA con otra carpeta de bóveda), conecta una bóveda " +
                "vacía al mismo repositorio con el token.\n5. Escribe un token incorrecto en " +
                "Ajustes → Sincronización y haz clic en Conectar."
        )

        expected(
            "El paso 2 dice Al día en la barra de estado y el repositorio tiene las notas de " +
                "la bóveda. El cambio del paso 3 está en el repositorio. El paso 4 trae todas " +
                "las notas a la segunda bóveda. El paso 5 dice que el repositorio rechazó el " +
                "token, y la barra de estado dice Falló el acceso de la sincronización; el token " +
                "correcto lo arregla."
        )
    }
}

// The developer's requests of 2026-11-11: most people do not know GitHub, so Ask about Settings beside the dialog
// shows the steps; a vault over 1 GB is warned of before GitHub only, never kept on this computer or synced elsewhere.
private fun SuiteBuilder.helpAndSize() {
    automated(
        "4.2-04",
        "Ask about Settings shows GitHub's steps beside Sync; a vault over 1 GB is warned of for GitHub only"
    ) {
        RandomAccessFile(file("$PLAYGROUND/Trip.mp4").toFile(), "rw").use {
            it.setLength(LARGE_BYTES)
        }

        openPlayground()

        clickIcon("Settings")
        expectText("Ask about Settings")

        click("Sync")

        expectText(FIRST_STEP, true)

        // Kept on this computer, with no address typed: nothing is said (local remotes are in the unit tests).
        expectNoText(TOO_LARGE)
        click(ADDRESS_HINT)
        type(GITHUB_ADDRESS)
        expectText(TOO_LARGE)

        expectText("This vault is 1.1 GB.", true)
    }
}

private fun SuiteBuilder.helpAnswers() {
    automated(
        "4.2-05",
        "Ask about Settings answers a question on GitHub, beside Sync, in the question's language",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        notekea().useChatModel()
        openSync()
        clickIcon(HELP_FIELD)
        type("¿qué es un token?")
        press(Key.Enter)
        awaitReply()
        // Not GitHub, which the steps beside Sync name before anything is asked.
        expectAnyText("contraseña", "llave", "clave")
    }
}

// The developer's request of 2026-11-11: the chat opens the setting a question names and makes it blink, as an
// intent opens a screen. Since 2026-12-18 a question is only written with a model that can answer, as in the chat.
private fun SuiteBuilder.helpShows() {
    automated(
        "4.2-06",
        "A question in Ask about Settings opens the section of the setting it names, which Show shows again",
        MODEL_CASE_TIMEOUT,
        precondition = ChatModels.any
    ) {
        notekea().useChatModel()
        openPlayground()
        clickIcon("Settings")
        expectText("Language")
        clickIcon(HELP_FIELD)
        type("¿dónde pongo el token?")
        press(Key.Enter)
        expectText("Access token")
        expectText("Show Access token")
        expectNoText("Language")
        click("Appearance")
        click("Show Access token")
        expectText("Access token")
    }
}

// The developer, 2026-12-18: with no model that can answer, the field took a question anyway.
private fun SuiteBuilder.helpWithoutModel() {
    automated(
        "4.2-09",
        "Without a chat model Ask about Settings has no field: it says so, and Choose a model shows AI model"
    ) {
        openPlayground()

        // The chat beside the notes offers Choose a model too.
        clickIcon("Minimize side panel")
        expectNoSidePanel()
        clickIcon("Settings")
        expectText("No AI model yet")
        expectNoText(HELP_FIELD)
        click("Choose a model")
        expectText(AI_MODEL_INTRO, true)
    }
}

/** Opens the Playground Vault and Settings → Sync. */
private fun CaseScope.openSync() {
    openPlayground()
    clickIcon("Settings")
    click("Sync")
}

/** A bare repository [name] in the case's data folder, the remote both computers share. */
internal fun CaseScope.bareRemote(name: String = REMOTE): File {
    val remote = file(name).toFile()

    Git
        .init()
        .setBare(true)
        .setDirectory(remote)
        .setInitialBranch("main")
        .call()
        .close()

    return remote
}

/** Opens the Playground Vault and connects it to [remote] in Settings → Sync. */
internal fun CaseScope.connect(remote: File) {
    openSync()
    click(ADDRESS_HINT)
    type(remote.toURI().toString())
    click("Connect")
    expectText("Stop syncing")
}

/** The other computer: a clone of [remote] whose Welcome note is changed to [text] and pushed. */
private fun CaseScope.changeOnOtherComputer(remote: File, text: String) =
    pushFromClone(remote, OTHER, NOTE, text, "other computer")

/** Clones [remote] into [folder] of the case's data, writes [text] to the note at [path] there and pushes it. */
internal fun CaseScope.pushFromClone(
    remote: File,
    folder: String,
    path: String,
    text: String,
    message: String
) {
    val clone = file(folder).toFile()

    Git
        .cloneRepository()
        .setURI(remote.toURI().toString())
        .setDirectory(clone)
        .call()
        .use { git ->
            File(clone, path).writeText(text)

            git.add().addFilepattern(".").call()

            git
                .commit()
                .setMessage(message)
                .setAuthor("Ana", "ana@example.com")
                .call()

            // The branch by name: a clone of a repository with no commits yet tracks none.
            git
                .push()
                .setRemote("origin")
                .add("HEAD:refs/heads/main")
                .call()
        }
}

/** Waits until the file at [path] on [remote]'s branch passes [check] (its text, null while it is not there). */
internal fun CaseScope.expectInRemote(remote: File, path: String, check: (String?) -> Boolean) {
    step("Expect “$path” in the repository")
    var last: String? = null
    val deadline = System.currentTimeMillis() + REMOTE_WAIT_MILLIS

    while (System.currentTimeMillis() < deadline) {
        last = textInRemote(remote, path)
        if (check(last)) return
        settle(POLL_MILLIS)
    }

    throw CaseFailure("expected the repository's \"$path\" to change, it holds: $last")
}

private fun textInRemote(remote: File, path: String): String? = Git.open(remote).use { git ->
    val repository = git.repository
    val head = repository.resolve("refs/heads/main") ?: repository.resolve("HEAD") ?: return null

    org
        .eclipse
        .jgit
        .revwalk
        .RevWalk(repository)
        .use { walk ->
            val tree = walk.parseCommit(head).tree

            org
                .eclipse
                .jgit
                .treewalk
                .TreeWalk
                .forPath(repository, path, tree)
                ?.use { String(repository.open(it.getObjectId(0)).bytes) }
        }
}
