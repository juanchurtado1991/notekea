package app.notekea.feature.editor.presentation.properties

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.properties.PropertyPreferencesStore
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.PropertyIntent
import app.notekea.feature.editor.presentation.viewmodel.EditorDates
import app.notekea.feature.editor.presentation.viewmodel.EditorHost
import app.notekea.feature.editor.presentation.viewmodel.EditorSaving
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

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

    fun hasPending(): Boolean = pendingHeader != null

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
        // A failed or conflicting write leaves the edit pending, as does YAML typed during the write.
        if (isWritten && pendingHeader == header) pendingHeader = null
    }

    fun cancelPending() {
        sourceJob?.cancel()
        sourceJob = null
        pendingHeader = null
    }

    fun headerWithPending(document: NoteDocument): String = pendingHeader ?: document.header

    fun restoreSource(path: RelativePath, header: String) {
        val yaml = PropertyEditing.sourceOf(header)
        if (yaml != host.state.value.propertiesSource) editSourceLater(PropertyIntent.OnSourceEdit(path, yaml))
    }

    suspend fun change(header: String) {
        pendingHeader = header

        host.reduce {
            it.copy(properties = frontmatterReader.read(header), propertiesSource = PropertyEditing.sourceOf(header))
        }

        writePending()
    }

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

    private fun editAfterSource(intent: PropertyIntent, visit: Int) {
        saving.runSave {
            if (visit != host.state.value.visit) return@runSave
            val header = headerAfter(intent)
            if (header == null) writePending() else change(header)
        }
    }

    /** Shown meanwhile even when it cannot be written; typing as another note opens is not that note's. */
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
