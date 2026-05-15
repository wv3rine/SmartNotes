import kotlinx.coroutines.flow.Flow
import ru.hse.smartnotes.domain.model.Note
import ru.hse.smartnotes.domain.model.NoteLink
import ru.hse.smartnotes.domain.model.NoteAnchor

interface NotesRepository {
    fun observeAll(): Flow<List<Note>>
    suspend fun getById(id: Long): Note?
    suspend fun save(note: Note): Long
    suspend fun deleteById(id: Long)
    fun observeOutgoingLinks(fromNoteId: Long): Flow<List<NoteLink>>
    fun observeLinkedNotes(fromNoteId: Long): Flow<List<Note>>
    suspend fun addLink(fromId: Long, toId: Long, bidirectional: Boolean = false, type: String = "manual")
    suspend fun removeLink(fromId: Long, toId: Long, bidirectional: Boolean = false)
    fun observeAnchors(noteId: Long): Flow<List<NoteAnchor>>
    suspend fun addAnchor(
        noteId: Long,
        targetNoteId: Long,
        startIndex: Int,
        endIndex: Int,
        anchorText: String
    ): Long
    suspend fun deleteAnchor(anchorId: Long)
    fun observeAllLinks(): Flow<List<ru.hse.smartnotes.domain.model.NoteLink>>
    fun observeAllAnchors(): Flow<List<ru.hse.smartnotes.domain.model.NoteAnchor>>

    suspend fun getAllLinksOnce(): List<ru.hse.smartnotes.domain.model.NoteLink>
    suspend fun getAllAnchorsOnce(): List<ru.hse.smartnotes.domain.model.NoteAnchor>

    suspend fun deleteAnchorById(anchorId: Long)
    suspend fun getAnchorsOnce(noteId: Long): List<ru.hse.smartnotes.domain.model.NoteAnchor>
}