import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.hse.smartnotes.data.local.NoteAnchorDao
import ru.hse.smartnotes.data.local.NoteAnchorEntity
import ru.hse.smartnotes.data.local.NoteDao
import ru.hse.smartnotes.data.local.NoteEntity
import ru.hse.smartnotes.data.local.NoteLinkDao
import ru.hse.smartnotes.data.local.NoteLinkEntity
import ru.hse.smartnotes.domain.model.Note
import ru.hse.smartnotes.domain.model.NoteAnchor
import ru.hse.smartnotes.domain.model.NoteLink

class NotesRepositoryImpl(
    private val noteDao: NoteDao,
    private val linkDao: NoteLinkDao,
    private val anchorDao: NoteAnchorDao
) : NotesRepository {

    override fun observeAll(): Flow<List<Note>> =
        noteDao.observeAll().map { it.map { e -> e.toDomain() } }

    override suspend fun getById(id: Long): Note? =
        noteDao.getById(id)?.toDomain()

    override suspend fun save(note: Note): Long =
        noteDao.upsert(note.toEntity())

    override suspend fun deleteById(id: Long) =
        noteDao.deleteById(id)

    override fun observeOutgoingLinks(fromNoteId: Long): Flow<List<NoteLink>> =
        linkDao.observeOutgoing(fromNoteId).map { list ->
            list.map { NoteLink(it.fromNoteId, it.toNoteId, it.linkType, it.createdAt) }
        }

    override fun observeLinkedNotes(fromNoteId: Long): Flow<List<Note>> {
        TODO("Not yet implemented")
    }

    override suspend fun addLink(fromId: Long, toId: Long, bidirectional: Boolean, type: String) {
        val now = System.currentTimeMillis()
        linkDao.insert(
            NoteLinkEntity(
                fromNoteId = fromId,
                toNoteId = toId,
                linkType = type,
                createdAt = now
            )
        )
        if (bidirectional) {
            linkDao.insert(NoteLinkEntity(fromNoteId = toId, toNoteId = fromId, linkType = type, createdAt = now))
        }
    }

    override suspend fun removeLink(fromId: Long, toId: Long, bidirectional: Boolean) {
        linkDao.delete(fromId, toId)
        if (bidirectional) linkDao.delete(toId, fromId)
    }

    override fun observeAnchors(noteId: Long): Flow<List<NoteAnchor>> =
        anchorDao.observeForNote(noteId).map { list ->
            list.map {
                NoteAnchor(
                    id = it.id,
                    noteId = it.noteId,
                    targetNoteId = it.targetNoteId,
                    startIndex = it.startIndex,
                    endIndex = it.endIndex,
                    anchorText = it.anchorText,
                    createdAt = it.createdAt
                )
            }
        }

    override suspend fun addAnchor(
        noteId: Long,
        targetNoteId: Long,
        startIndex: Int,
        endIndex: Int,
        anchorText: String
    ): Long {
        val now = System.currentTimeMillis()
        return anchorDao.insert(
            NoteAnchorEntity(
                noteId = noteId,
                targetNoteId = targetNoteId,
                startIndex = startIndex,
                endIndex = endIndex,
                anchorText = anchorText,
                createdAt = now
            )
        )
    }

    override suspend fun deleteAnchor(anchorId: Long) {
        anchorDao.deleteById(anchorId)
    }

    private fun NoteEntity.toDomain() = Note(id, title, content, createdAt, updatedAt)
    private fun Note.toEntity() = NoteEntity(id, title, content, createdAt, updatedAt)

    override fun observeAllLinks(): Flow<List<NoteLink>> =
        linkDao.observeAllLinks().map { list ->
            list.map { NoteLink(it.fromNoteId, it.toNoteId, it.linkType, it.createdAt) }
        }

    override fun observeAllAnchors(): Flow<List<NoteAnchor>> =
        anchorDao.observeAllAnchors().map { list ->
            list.map {
                NoteAnchor(
                    id = it.id,
                    noteId = it.noteId,
                    targetNoteId = it.targetNoteId,
                    startIndex = it.startIndex,
                    endIndex = it.endIndex,
                    anchorText = it.anchorText,
                    createdAt = it.createdAt
                )
            }
        }

    override suspend fun getAllLinksOnce(): List<NoteLink> =
        linkDao.getAllLinksOnce().map { NoteLink(it.fromNoteId, it.toNoteId, it.linkType, it.createdAt) }

    override suspend fun getAllAnchorsOnce(): List<NoteAnchor> =
        anchorDao.getAllAnchorsOnce().map {
            NoteAnchor(
                id = it.id,
                noteId = it.noteId,
                targetNoteId = it.targetNoteId,
                startIndex = it.startIndex,
                endIndex = it.endIndex,
                anchorText = it.anchorText,
                createdAt = it.createdAt
            )
        }

    override suspend fun deleteAnchorById(anchorId: Long) {
        anchorDao.deleteAnchorById(anchorId)
    }

    override suspend fun getAnchorsOnce(noteId: Long): List<NoteAnchor> =
        anchorDao.getAnchorsOnce(noteId).map {
            NoteAnchor(
                id = it.id,
                noteId = it.noteId,
                targetNoteId = it.targetNoteId,
                startIndex = it.startIndex,
                endIndex = it.endIndex,
                anchorText = it.anchorText,
                createdAt = it.createdAt
            )
        }
}