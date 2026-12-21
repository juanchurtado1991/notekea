package app.notekea.editor.presentation.properties

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.RelativePath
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
 * The note's properties above its text: the source view, and each edit written into the frontmatter at once; YAML typed
 * in the source is written once typing pauses, like the text, and any save before that writes it first
 * ([writePendingSource]).
 */
internal class EditorProperties(
    private val host: EditorHost,
    private val saving: EditorSaving,
    private val dates: EditorDates,
    private val propertyPreferences: PropertyPreferencesStore
) {
    private val propertyEditing = PropertyEditing()
    private var sourceJob: Job? = null
    private var pendingSource: PropertyIntent.OnSourceEdit? = null

    /** Keeps the statuses the status property offers and the custom properties as Settings → Properties has them. */
    suspend fun watchPreferences() {
        propertyPreferences.observe().collect { chosen ->
            host.reduce {
                it.copy(
                    statuses = chosen.statuses,
                    startStatus = chosen.startStatus,
                    customProperties = chosen.custom
                )
            }
        }
    }

    fun onIntent(intent: PropertyIntent) {
        when (intent) {
            is PropertyIntent.OnStatusAdd -> {
                addStatus(intent = intent)
            }

            PropertyIntent.OnCustomSettings -> {
                host.emit(effect = EditorEffect.OpenPropertySettings)
            }

            PropertyIntent.OnSourceToggle -> {
                host.reduce { it.copy(isSourceShown = !it.isSourceShown) }
            }

            is PropertyIntent.OnSourceEdit -> {
                editSourceLater(intent = intent)
            }

            else -> {
                cancelSourceEdit()
                saving.runSave { edit(intent = intent) }
            }
        }
    }

    /** Whether YAML typed in the source waits to be written: an outside change then asks instead of reloading. */
    fun hasPendingSource(): Boolean = pendingSource != null

    /** Writes the YAML typed in the source and not written yet, before any other save. */
    suspend fun writePendingSource() {
        sourceJob?.cancel()
        sourceJob = null
        val intent = pendingSource ?: return
        if (host.state.value.isSaveBlocked) return
        edit(intent = intent)
        val isWritten = !host.state.value.isSaveBlocked && host.state.value.saveError == null
        // A write that failed or met an outside change leaves the YAML pending, to be written or kept later.
        if (isWritten) pendingSource = null
    }

    /** Forgets the YAML not written yet: the user chose the file's own text. */
    fun cancelSourceEdit() {
        sourceJob?.cancel()
        sourceJob = null
        pendingSource = null
    }

    /** [document]'s header with the YAML a blocked save could not write, to keep it when the note is left. */
    fun headerWithPendingSource(document: NoteDocument): String {
        val intent = pendingSource ?: return document.header
        pendingSource = null
        val state = host.state.value

        return propertyEditing.headerAfter(
            intent,
            document.header,
            state.properties,
            dates.today(),
            state.startStatus,
            StringPatterns.NEW_LINE
        ) ?: document.header
    }

    /** A status typed in a status's menu joins the person's statuses, at the end, and becomes the note's. */
    private fun addStatus(intent: PropertyIntent.OnStatusAdd) {
        val status = intent.status.trim()
        if (status.isEmpty()) return

        cancelSourceEdit()

        host.launch {
            propertyPreferences.update { chosen ->
                if (status in chosen.statuses) {
                    chosen
                } else {
                    chosen.copy(statuses = chosen.statuses + status)
                }
            }
        }

        saving.runSave { edit(intent = intent.copy(status = status)) }
    }

    /** Typed YAML is written once typing pauses, like the note's text; the next keystroke waits again. */
    private fun editSourceLater(intent: PropertyIntent.OnSourceEdit) {
        sourceJob?.cancel()
        pendingSource = intent

        sourceJob = host.launch {
            delay(duration = EditorViewModel.AUTOSAVE_DELAY)
            sourceJob = null
            saving.alone { writePendingSource() }
        }
    }

    /**
     * Writes the frontmatter after a property edit at once, with the body as it is, so it is saved like any save (never
     * over an outside change); nothing when the edit changes nothing or is not one to make.
     */
    private suspend fun edit(intent: PropertyIntent) {
        val state = host.state.value
        val path = state.notePath ?: return
        val document = saving.opened ?: return

        if (!state.isEditable || state.isSaveBlocked) return

        if (sourcePathOf(intent = intent).let { it != null && it != path }) return

        val lineBreak =
            if (document.usesCrLf) StringPatterns.WINDOWS_NEW_LINE else StringPatterns.NEW_LINE

        val header = propertyEditing.headerAfter(
            intent,
            document.header,
            state.properties,
            dates.today(),
            state.startStatus,
            lineBreak
        )

        if (header == null || header == document.header) return

        saving.write(
            path = path,
            document = document.copy(
                header = header,
                body = host.buffer.text.toString()
            )
        )
    }

    /** The note a source view edit was typed in; null for the form's edits, which always concern the open note. */
    private fun sourcePathOf(intent: PropertyIntent): RelativePath? = when (intent) {
        is PropertyIntent.OnSourceEdit -> intent.path
        is PropertyIntent.OnSourceCommit -> intent.path
        else -> null
    }
}
