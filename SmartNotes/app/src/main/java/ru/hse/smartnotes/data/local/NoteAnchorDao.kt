package ru.hse.smartnotes.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteAnchorDao {

    @Query("SELECT * FROM note_anchors WHERE noteId = :noteId ORDER BY createdAt DESC")
    fun observeForNote(noteId: Long): Flow<List<NoteAnchorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(anchor: NoteAnchorEntity): Long

    @Query("DELETE FROM note_anchors WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM note_anchors ORDER BY createdAt DESC")
    fun observeAllAnchors(): Flow<List<NoteAnchorEntity>>

    @Query("SELECT * FROM note_anchors ORDER BY createdAt DESC")
    suspend fun getAllAnchorsOnce(): List<NoteAnchorEntity>

    @Query("DELETE FROM note_anchors WHERE id = :anchorId")
    suspend fun deleteAnchorById(anchorId: Long)

    @Query("SELECT * FROM note_anchors WHERE noteId = :noteId ORDER BY createdAt DESC")
    suspend fun getAnchorsOnce(noteId: Long): List<NoteAnchorEntity>
}