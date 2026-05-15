package ru.hse.smartnotes.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteLinkDao {

    @Query("SELECT * FROM note_links WHERE fromNoteId = :fromId ORDER BY createdAt DESC")
    fun observeOutgoing(fromId: Long): Flow<List<NoteLinkEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(link: NoteLinkEntity): Long

    @Query("DELETE FROM note_links WHERE fromNoteId = :fromId AND toNoteId = :toId")
    suspend fun delete(fromId: Long, toId: Long)

    @Query("SELECT * FROM note_links ORDER BY createdAt DESC")
    fun observeAllLinks(): Flow<List<NoteLinkEntity>>

    @Query("SELECT * FROM note_links ORDER BY createdAt DESC")
    suspend fun getAllLinksOnce(): List<NoteLinkEntity>
}