package ru.hse.smartnotes.presentation.note_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.hse.smartnotes.core.AppContainer
import ru.hse.smartnotes.domain.model.Note
import ru.hse.smartnotes.domain.model.NoteAnchor
import ru.hse.smartnotes.domain.model.NoteLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.hse.smartnotes.domain.recommendation.CandidateNote
import ru.hse.smartnotes.domain.recommendation.RecommendationAction
import ru.hse.smartnotes.domain.recommendation.RecommendationContext
import ru.hse.smartnotes.domain.recommendation.LinkRecommendation

data class NoteEditUiState(
    val title: String = "",
    val content: String = "",
    val isLoading: Boolean = false
)

data class PendingAnchor(
    val targetNoteId: Long,
    val startIndex: Int,
    val endIndex: Int,
    val anchorText: String
)

class NoteEditViewModel(
    private val container: AppContainer,
    private val noteId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(NoteEditUiState(isLoading = noteId != 0L))
    val state: StateFlow<NoteEditUiState> = _state

    private val _linkedNotes = MutableStateFlow<List<Note>>(emptyList())
    val linkedNotes: StateFlow<List<Note>> = _linkedNotes

    // Global links
    val outgoingLinks: StateFlow<List<NoteLink>> =
        if (noteId == 0L) MutableStateFlow(emptyList())
        else container.notesRepository.observeOutgoingLinks(noteId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Anchors from DB (only if note already exists)
    private val dbAnchors: StateFlow<List<NoteAnchor>> =
        if (noteId == 0L) MutableStateFlow(emptyList())
        else container.notesRepository.observeAnchors(noteId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Anchors created before saving a new note
    private val _pendingAnchors = MutableStateFlow<List<PendingAnchor>>(emptyList())

    // Combined anchors shown in UI
    val anchors: StateFlow<List<NoteAnchor>> = combine(dbAnchors, _pendingAnchors) { db, pending ->
        val pendingAsAnchors = pending.mapIndexed { idx, p ->
            NoteAnchor(
                id = -1L * (idx + 1), // negative id for UI only
                noteId = noteId,
                targetNoteId = p.targetNoteId,
                startIndex = p.startIndex,
                endIndex = p.endIndex,
                anchorText = p.anchorText,
                createdAt = System.currentTimeMillis()
            )
        }
        db + pendingAsAnchors
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recommendations: StateFlow<List<LinkRecommendation>> =
        combine(
            state.map { it.content }.distinctUntilChanged(),
            container.notesRepository.observeAll(),
            outgoingLinks,
            anchors
        ) { content, notes, links, anchorsList ->

            if (noteId == 0L) return@combine emptyList<LinkRecommendation>()

            val candidates = notes
                .filter { it.id != noteId }
                .map { CandidateNote(it.id, it.title) }

            val ctx = RecommendationContext(
                currentNoteId = noteId,
                content = content,
                candidates = candidates
            )

            val raw = container.recommendationEngine.recommend(ctx)

            // Dedup/Filter: remove already existing links / anchors
            val existingLinkTargets = links.map { it.toNoteId }.toSet()
            val existingAnchorTargets = anchorsList.map { it.targetNoteId }.toSet()
            val existingAnchorsKey = anchorsList.map { a ->
                "${a.targetNoteId}:${a.startIndex}:${a.endIndex}:${a.anchorText}"
            }.toSet()

            raw.filter { r ->
                when (val a = r.action) {
                    is RecommendationAction.AddLink ->
                        noteId != 0L && r.targetNoteId !in existingLinkTargets && r.targetNoteId !in existingAnchorTargets
                    is RecommendationAction.AddHyperlink ->
                        r.targetNoteId !in existingLinkTargets &&
                                "${r.targetNoteId}:${a.start}:${a.end}:${a.matchedText}" !in existingAnchorsKey
                }
            }
                .sortedByDescending { it.score }
                .distinctBy { it.targetNoteId }
                .take(6)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (noteId != 0L) {
            viewModelScope.launch {
                val note = container.notesRepository.getById(noteId)
                if (note != null) {
                    _state.value = NoteEditUiState(note.title, note.content, isLoading = false)
                } else {
                    _state.value = _state.value.copy(isLoading = false)
                }
                refreshLinkedNotes()
            }

            viewModelScope.launch {
                outgoingLinks.collect { refreshLinkedNotes() }
            }
        } else {
            _state.value = NoteEditUiState(isLoading = false)
        }
    }

    fun onTitleChange(v: String) { _state.value = _state.value.copy(title = v) }
    fun onContentChange(v: String) { _state.value = _state.value.copy(content = v) }

    fun save(onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existing = if (noteId == 0L) null else container.notesRepository.getById(noteId)
            val createdAt = existing?.createdAt ?: now

            val note = Note(
                id = noteId,
                title = state.value.title.trim(),
                content = state.value.content,
                createdAt = createdAt,
                updatedAt = now
            )

            val savedId = container.notesRepository.save(note)
            val realId = if (noteId == 0L) savedId else noteId

            // Flush pending anchors (for new note)
            if (noteId == 0L) {
                val pending = _pendingAnchors.value
                pending.forEach { p ->
                    container.notesRepository.addAnchor(
                        noteId = realId,
                        targetNoteId = p.targetNoteId,
                        startIndex = p.startIndex,
                        endIndex = p.endIndex,
                        anchorText = p.anchorText
                    )
                }
                _pendingAnchors.value = emptyList()
            }

            onSaved(realId)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (noteId == 0L) return
        viewModelScope.launch {
            container.notesRepository.deleteById(noteId)
            onDeleted()
        }
    }

    fun addLink(toId: Long, bidirectional: Boolean) {
        if (noteId == 0L || toId == noteId) return
        viewModelScope.launch {
            container.notesRepository.addLink(noteId, toId, bidirectional = bidirectional, type = "manual")
        }
    }

    fun removeLink(toId: Long, bidirectional: Boolean) {
        if (noteId == 0L) return
        viewModelScope.launch {
            container.notesRepository.removeLink(noteId, toId, bidirectional = bidirectional)
        }
    }

    fun addHyperlink(targetId: Long, start: Int, end: Int, text: String) {
        if (start >= end) return
        if (noteId == 0L) {
            // not saved yet -> keep in memory
            _pendingAnchors.value = _pendingAnchors.value + PendingAnchor(targetId, start, end, text)
        } else {
            viewModelScope.launch {
                container.notesRepository.addAnchor(noteId, targetId, start, end, text)
            }
        }
    }

    private suspend fun refreshLinkedNotes() {
        if (noteId == 0L) {
            _linkedNotes.value = emptyList()
            return
        }
        val links = outgoingLinks.value
        _linkedNotes.value = links.mapNotNull { container.notesRepository.getById(it.toNoteId) }
    }

    fun applyRecommendation(rec: LinkRecommendation) {
        when (val a = rec.action) {
            is RecommendationAction.AddLink -> {
                // recommendations -> default one-way
                addLink(rec.targetNoteId, bidirectional = false)
            }
            is RecommendationAction.AddHyperlink -> {
                addHyperlink(
                    targetId = rec.targetNoteId,
                    start = a.start,
                    end = a.end,
                    text = a.matchedText
                )
            }
        }
    }

    fun deleteHyperlink(anchorId: Long) {
        // pending (id < 0) — удаляем из памяти
        if (anchorId < 0) {
            // удаляем по индексу: -1 -> 0, -2 -> 1 ...
            val idx = (-anchorId - 1).toInt()
            val current = _pendingAnchors.value
            if (idx in current.indices) {
                _pendingAnchors.value = current.toMutableList().also { it.removeAt(idx) }
            }
            return
        }

        // сохранённый anchor — удаляем из БД
        viewModelScope.launch {
            container.notesRepository.deleteAnchorById(anchorId)
        }
    }
}