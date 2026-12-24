package app.notekea.chat.eval

import app.notekea.chat.domain.frame.FrameInputs
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.RelativePath
import java.io.File
import java.security.MessageDigest

/**
 * The frame's decisions on the exams, kept to be replayed without a model: one file per vault, its notes, then a record
 * per task with the frame's inputs, the model's replies by the hash of what was asked, and what the frame decided.
 */
internal object FrameSnapshots {
    /** One task's frame: built from [inputs], the model's [replies], and the [decision] it came to. */
    data class Record(
        val inputs: FrameInputs,
        val replies: Map<String, String>,
        val decision: String
    )

    /** A vault's records, with the [notes] the frame was given. */
    data class Vault(
        val name: String,
        val notes: List<RelativePath>,
        val records: List<Record>
    )

    val folder = File("src/jvmTest/resources/frame-snapshots")

    /** What a frame decided, as one line: how many things, what settled it, and the notes with their entries. */
    fun decisionOf(frame: TaskFrame?): String {
        if (frame == null) return NO_FRAME

        val targets = frame.targets.joinToString(" ; ") { target ->
            val entries = target.entries.joinToString(" | ")
            if (entries.isEmpty()) target.note.value else "${target.note.value} { $entries }"
        }

        return "${frame.count} by ${frame.reason}: $targets"
    }

    /** The key a reply is kept under: the hash of the messages and of what the reply must follow. */
    fun keyOf(messages: List<ChatMessage>, options: GenerationOptions): String {
        val asked = messages.joinToString(separator = "\u0000") { "${it.role}:${it.text}" } +
            "\u0000${options.jsonSchema}"

        return MessageDigest
            .getInstance("SHA-256")
            .digest(asked.toByteArray())
            .joinToString(separator = "") { "%02x".format(it) }
            .take(KEY_LENGTH)
    }

    fun write(vault: Vault) {
        folder.mkdirs()
        val lines = mutableListOf("vault\t${escaped(vault.name)}")
        vault.notes.forEach { lines += "note\t${escaped(it.value)}" }
        vault.records.forEach { lines += linesOf(it) }

        File(folder, "${vault.name}.frames").writeText(
            lines.joinToString("\n", postfix = "\n")
        )
    }

    fun readAll(): List<Vault> = folder
        .listFiles { file -> file.extension == EXTENSION }
        .orEmpty()
        .sortedBy { it.name }
        .map { read(it) }

    private fun linesOf(record: Record): List<String> {
        val inputs = record.inputs
        val lines = mutableListOf("task\t${escaped(inputs.task)}", "change\t${inputs.isChange}")
        inputs.today?.let { lines += "today\t$it" }
        inputs.memory.forEach { lines += "memory\t${it.section.name}\t${escaped(it.text)}" }
        inputs.found.forEach { lines += "found\t${escaped(it.value)}" }
        inputs.first.forEach { lines += "first\t${escaped(it.value)}" }
        inputs.near.forEach { lines += "near\t${escaped(it.value)}" }
        inputs.days.forEach { lines += "day\t$it" }
        lines += "said\t${escaped(inputs.daysSaid)}"

        record
            .replies
            .toSortedMap()
            .forEach { (key, reply) -> lines += "reply\t$key\t${escaped(reply)}" }

        lines += "decision\t${escaped(record.decision)}"
        lines += "end"
        return lines
    }

    private fun read(file: File): Vault {
        var name = file.nameWithoutExtension
        val notes = mutableListOf<RelativePath>()
        val records = mutableListOf<Record>()
        var draft = Draft()

        file
            .readLines()
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val parts = line.split('\t').map { unescaped(it) }

                when (parts.first()) {
                    "vault" -> {
                        name = parts[1]
                    }

                    "note" -> {
                        notes += RelativePath(parts[1])
                    }

                    "end" -> {
                        records += draft.record()
                        draft = Draft()
                    }

                    else -> {
                        draft.add(parts)
                    }
                }
            }

        return Vault(name, notes, records)
    }

    // A record read line by line.
    private class Draft {
        private val values = mutableMapOf<String, String>()
        private val memory = mutableListOf<MemoryLine>()
        private val found = mutableListOf<RelativePath>()
        private val first = mutableListOf<RelativePath>()
        private val near = mutableListOf<RelativePath>()
        private val days = mutableListOf<String>()
        private val replies = mutableMapOf<String, String>()

        fun add(parts: List<String>) {
            when (parts.first()) {
                "memory" -> memory += MemoryLine(MemorySection.valueOf(parts[1]), parts[2], null)
                "found" -> found += RelativePath(parts[1])
                "first" -> first += RelativePath(parts[1])
                "near" -> near += RelativePath(parts[1])
                "day" -> days += parts[1]
                "reply" -> replies[parts[1]] = parts[2]
                else -> values[parts.first()] = parts[1]
            }
        }

        fun record(): Record {
            val inputs = FrameInputs(
                values.getValue("task"),
                found,
                first,
                memory,
                values["change"] == "true",
                values["today"],
                near,
                days,
                values["said"].orEmpty()
            )

            return Record(
                inputs,
                replies,
                values.getValue("decision")
            )
        }
    }

    private fun escaped(text: String): String = text
        .replace("\\", "\\\\")
        .replace("\t", "\\t")
        .replace("\n", "\\n")
        .replace("\r", "\\r")

    private fun unescaped(text: String): String {
        val out = StringBuilder()
        var index = 0

        while (index < text.length) {
            val char = text[index]

            if (char == '\\' && index + 1 < text.length) {
                out.append(
                    when (text[index + 1]) {
                        't' -> '\t'
                        'n' -> '\n'
                        'r' -> '\r'
                        else -> text[index + 1]
                    }
                )

                index += 2
            } else {
                out.append(char)
                index++
            }
        }

        return out.toString()
    }

    const val NO_FRAME = "no frame"
    private const val EXTENSION = "frames"
    private const val KEY_LENGTH = 24
}
