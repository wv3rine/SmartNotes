package ru.hse.smartnotes.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "note_anchors",
    indices = [
        Index(value = ["noteId"]),
        Index(value = ["targetNoteId"])
    ]
)
data class NoteAnchorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val targetNoteId: Long,
    val startIndex: Int,
    val endIndex: Int,
    val anchorText: String,
    val createdAt: Long
)