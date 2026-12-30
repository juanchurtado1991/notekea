package app.notekea.feature.sync.data

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.ConflictCopies
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Repository

/**
 * Two computers used at random, some syncs killed where Git moves a ref or writes its index. Every text is written
 * once, so a text that nobody replaced or deleted and that is in no vault was lost by a sync. The desktop has a diary its
 * rules keep out, and the laptop changes the rules.
 */
class SyncAtRandomTest : TwoComputers("notekea-random") {
    private val vaults = listOf(laptop, desktop)
    private val connected = mutableSetOf<File>()
    private val living = mutableSetOf<String>()
    private var written = 0
    private var secret: String? = null

    @Test
    fun `whatever two people do and wherever a sync is killed, no text is lost and no private one is shared`() {
        val lost = SEEDS.mapNotNull { seed ->
            vaults.forEach { it.deleteRecursively() }
            remote.deleteRecursively()
            startOver()
            val random = Random(seed)
            repeat(STEPS) { step(vaults.random(random), random) }
            repeat(ROUNDS) { vaults.forEach { sync(it, random) } }
            val texts = vaults.map { it.texts() - DIARY }
            val missing = living.filterNot { text -> texts.all { text in it.values } }
            val isPrivate = desktop.read(DIARY) == secret && everShared().none { it.startsWith(SECRET) }
            val isRight =
                missing.isEmpty() && texts[0] == texts[1] && isPrivate
            if (isRight) null else "seed $seed: $missing, private $isPrivate, of ${texts.joinToString()}"
        }

        assertEquals(emptyList(), lost)
    }

    @Test
    fun `my version of a conflict reaches the remote also when both have one length and one instant`() = runBlocking {
        laptop.write("Bread.md", "- [x] buy bread")
        laptop.write("Bread (conflict).md", "- [ ] buy Bread")
        val instant = System.currentTimeMillis() - 10_000
        listOf("Bread.md", "Bread (conflict).md").forEach { File(laptop, it).setLastModified(instant) }
        git.connect(laptop.path, url, null)

        git.resolve(laptop.path, RelativePath("Bread.md"), ConflictChoice.MINE)
        SyncCycle.run(git, laptop.path, null)
        git.connect(desktop.path, url, null)

        assertEquals("- [ ] buy Bread" to "- [ ] buy Bread", laptop.read("Bread.md") to desktop.read("Bread.md"))
    }

    @Test
    fun `a note renamed only in case is synced under its new name alone`() = runBlocking {
        laptop.write("Note.md", "text")
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }

        Files.move(File(laptop, "Note.md").toPath(), File(laptop, "note.md").toPath(), StandardCopyOption.ATOMIC_MOVE)
        val errors = listOf(laptop, desktop).map { SyncCycle.run(git, it.path, null) }

        assertEquals(listOf(null, null) to setOf("note.md"), errors to desktop.texts().keys)
    }

    private fun startOver() {
        makeRemote()
        vaults.forEach { it.write(IGNORE, RULES.first()) }
        secret = null
        connected.clear()
        living.clear()
    }

    private fun step(vault: File, random: Random) {
        val note = (vault.texts().keys - DIARY - IGNORE).randomOrNull(random)

        when (random.nextInt(12)) {
            in 0..3 -> save(vault, PATHS.random(random))
            4 -> note?.let { delete(vault, it) }
            5 -> note?.let { rename(vault, it, PATHS.random(random)) }
            6 -> killed(vault, random)
            7 -> if (vault in connected) runBlocking { git.commitAll(vault.path, "left half way") }
            8 -> settle(vault, random)
            9 -> laptop.write(IGNORE, RULES.random(random))
            10 -> writeDiary()
            else -> sync(vault, random)
        }
    }

    private fun save(vault: File, path: String) {
        vault.read(path)?.let { living -= it }
        val text = "Text ${++written}"
        living += text
        vault.write(path, text)
    }

    private fun writeDiary() {
        val isKeptOut = PRIVATE in desktop.read(IGNORE).orEmpty() || desktop.read(DIARY) != null
        if (!isKeptOut) return
        secret = "$SECRET ${++written}".also { desktop.write(DIARY, it) }
    }

    private fun everShared(): Set<String> = Git.open(remote).use { bare ->
        val repository = bare.repository
        val main = repository.resolve("refs/heads/main") ?: return emptySet()

        bare
            .log()
            .add(main)
            .call()
            .flatMap { GitTree.filesOf(repository, it).values }
            .mapTo(mutableSetOf()) { repository.open(it.blob).bytes.decodeToString() }
    }

    private fun delete(vault: File, path: String) {
        vault.read(path)?.let { living -= it }
        File(vault, path).delete()
    }

    private fun rename(vault: File, from: String, to: String) {
        val target = File(vault, to)
        if (target.exists()) return
        target.parentFile.mkdirs()
        Files.move(File(vault, from).toPath(), target.toPath())
    }

    private fun settle(vault: File, random: Random) {
        val note = runBlocking { git.conflicts(vault.path) }.randomOrNull(random) ?: return
        if (vault !in connected) return
        val choice = ConflictChoice.entries.random(random)

        when (choice) {
            ConflictChoice.MINE -> living -= vault.read(note.value).orEmpty()
            ConflictChoice.THEIRS -> living -= vault.read(ConflictCopies.copyOf(note).value).orEmpty()
            ConflictChoice.BOTH -> Unit
        }

        runBlocking { git.resolve(vault.path, note, choice) }
    }

    private fun sync(vault: File, random: Random): Unit = runBlocking {
        val error = if (vault in connected) {
            SyncCycle.run(git, vault.path, null)
        } else {
            git.connect(vault.path, url, null) { connected += vault }.errorOrNull()
        }

        if (error is SyncError.NotesGone) {
            git.settleGone(vault.path, error.notes, GoneChoice.BRING_BACK)
            sync(vault, random)
        }
    }

    // What a kill leaves on the disk is the vault and the remote as they are at that instant.
    private fun killed(vault: File, random: Random) {
        val instant = random.nextInt(1, INSTANTS)
        val left = File(root, "Killed")
        var isConnected = vault in connected
        var count = 0

        fun pass(repository: Repository) {
            if (repository.directory.parentFile != vault || ++count != instant) return
            isConnected = vault in connected
            vault.copyTo(File(left, "vault"))
            remote.copyTo(File(left, "remote"))
        }

        val events = Repository.getGlobalListenerList()
        val refs = events.addRefsChangedListener { pass(it.repository) }
        val index = events.addIndexChangedListener { pass(it.repository) }
        sync(vault, random)
        refs.remove()
        index.remove()
        if (!left.exists()) return

        listOf("vault" to vault, "remote" to remote).forEach { (name, place) ->
            place.deleteRecursively()
            File(left, name).renameTo(place)
        }

        left.deleteRecursively()
        if (!isConnected) connected -= vault
        runBlocking { git.takeBack(vault.path, url.takeIf { isConnected }) }
    }

    private fun File.copyTo(place: File) = walkTopDown().forEach {
        val copy = File(place, it.relativeTo(this).path)
        copy.parentFile.mkdirs()
        Files.copy(it.toPath(), copy.toPath(), StandardCopyOption.COPY_ATTRIBUTES)
    }

    private fun File.texts(): Map<String, String> = walkTopDown()
        .onEnter { it == this || !it.name.startsWith(".") }
        .filter { it.isFile }
        .associate { it.relativeTo(this).invariantSeparatorsPath to it.readText() }

    private companion object {
        val SEEDS = 1..20
        const val STEPS = 30
        const val ROUNDS = 4
        const val INSTANTS = 8
        const val IGNORE = ".gitignore"
        const val PRIVATE = "Private/"
        const val DIARY = "Private/Diary.md"
        const val SECRET = "Secret"
        val RULES = listOf("$PRIVATE\n", "\n", "*.log\n$PRIVATE\n", "*\n!*/\n!*.md\n!.gitignore\n")
        val PATHS = listOf("Plan.md", "Diary.md", "Trips/Lima.md", "Trips/Rome.md", "Plan (conflict).md")
    }
}
