package app.notekea.editor.presentation.properties

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.preferences.domain.PropertyPreferencesStore
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.editor.presentation.viewmodel.EditorDates
import app.notekea.editor.presentation.viewmodel.EditorHost
import app.notekea.editor.presentation.viewmodel.EditorSaving
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

/**
 * The note's properties above its text: each edit is written into the frontmatter at once; YAML typed in the source is
 * written once typing pauses, and any earlier save writes it first ([writePending]). What cannot be written waits.
 */
internal class EditorProperties(
    private val host: EditorHost,
    private val saving: EditorSaving,
    private val dates: EditorDates,
    private val propertyPreferences: PropertyPreferencesStore
) {
    private val propertyEditing = PropertyEditing()
    private val frontmatterReader = FrontmatterReader()
    private var sourceJob: Job? = null

    // The frontmatter as the person has it and the file does not yet.
    private var pendingHeader: String? = null

    /** Follows the statuses and custom properties as Settings → Properties has them. */
    suspend fun watchPreferences() {
        propertyPreferences.observe().collect { chosen ->
            host.reduce { it.copy(propertyPreferences = chosen) }
        }
    }

    fun onIntent(intent: PropertyIntent, visit: Int = host.state.value.visit) {
        when (intent) {
            is PropertyIntent.OnFormEdit -> {
                onIntent(intent.edit, intent.visit)
            }

            is PropertyIntent.OnStatusAdd -> {
                addStatus(intent, visit)
            }

            PropertyIntent.OnCustomSettings -> {
                host.emit(EditorEffect.OpenPropertySettings)
            }

            PropertyIntent.OnSourceToggle -> {
                host.reduce { it.copy(isSourceShown = !it.isSourceShown) }
            }

            is PropertyIntent.OnSourceEdit -> {
                editSourceLater(intent)
            }

            else -> {
                editAfterSource(intent, visit)
            }
        }
    }

    /** Whether an edit waits to be written; an outside change then asks instead of reloading. */
    fun hasPending(): Boolean = pendingHeader != null

    /** Writes the edits not written yet, before any other save. */
    suspend fun writePending() {
        sourceJob?.cancel()
        sourceJob = null
        val header = pendingHeader ?: return
        val path = host.state.value.notePath ?: return
        val document = saving.opened ?: return
        if (host.state.value.isSaveBlocked) return

        if (header != document.header) {
            saving.write(path, document.copy(header, host.buffer.text.toString()))
        }

        val isWritten = !host.state.value.isSaveBlocked && host.state.value.saveError == null
        // A write that failed or met an outside change leaves the edit pending, to be written or kept later, as does
        // YAML typed during the write.
        if (isWritten && pendingHeader == header) pendingHeader = null
    }

    /** Forgets the unwritten edits: the user chose the file's own text, or another note opens. */
    fun cancelPending() {
        sourceJob?.cancel()
        sourceJob = null
        pendingHeader = null
    }

    /** [document]'s header with the edits a blocked save could not write. */
    fun headerWithPending(document: NoteDocument): String = pendingHeader ?: document.header

    /** Takes back [header], kept unsaved when the note at [path] was left, as YAML typed and not written yet. */
    fun restoreSource(path: RelativePath, header: String) {
        val yaml = PropertyEditing.sourceOf(header)
        if (yaml != host.state.value.propertiesSource) editSourceLater(PropertyIntent.OnSourceEdit(path, yaml))
    }

    /** Shows [header] as the note's properties and writes it, or leaves it pending while it cannot be written. */
    suspend fun change(header: String) {
        pendingHeader = header

        host.reduce {
            it.copy(
                properties = frontmatterReader.read(header),
                propertiesSource = PropertyEditing.sourceOf(header)
            )
        }

        writePending()
    }

    /** A status typed in a status menu joins the user's statuses, at the end, and becomes the note's. */
    private fun addStatus(intent: PropertyIntent.OnStatusAdd, visit: Int) {
        val status = intent.status.trim()
        if (status.isEmpty()) return

        // In turn with the note's saves, which the window waits for as it closes.
        saving.runSave {
            propertyPreferences.update { chosen ->
                if (status in chosen.statuses) {
                    chosen
                } else {
                    chosen.copy(statuses = chosen.statuses + status)
                }
            }
        }

        editAfterSource(intent.copy(status = status), visit)
    }

    /** An edit of the form is made on the YAML typed before it, in the note it was made in. */
    private fun editAfterSource(intent: PropertyIntent, visit: Int) {
        saving.runSave {
            if (visit != host.state.value.visit) return@runSave
            val header = headerAfter(intent)
            if (header == null) writePending() else change(header)
        }
    }

    /**
     * Typed YAML is written once typing pauses, the next keystroke waiting again. It shows meanwhile, even while it
     * cannot be written; what is typed as another note opens is not that note's.
     */
    private fun editSourceLater(intent: PropertyIntent.OnSourceEdit) {
        if (intent.path != host.state.value.notePath) return
        val header = headerAfter(intent) ?: return
        sourceJob?.cancel()
        pendingHeader = header
        host.reduce { it.copy(propertiesSource = intent.yaml) }

        sourceJob = host.launch {
            delay(EditorViewModel.AUTOSAVE_DELAY)
            sourceJob = null
            saving.alone { writePending() }
        }
    }

    /**
     * The note's header after [intent], made on the edits still pending, with the note's own line breaks; null when the
     * edit is invalid.
     */
    private fun headerAfter(intent: PropertyIntent): String? {
        val document = saving.opened ?: return null
        val header = headerWithPending(document)

        return propertyEditing.headerAfter(
            intent,
            header,
            frontmatterReader.read(header),
            dates.today(),
            host.state.value.propertyPreferences.startStatus,
            if (document.usesCrLf) StringPatterns.WINDOWS_NEW_LINE else StringPatterns.NEW_LINE
        )
    }
}
