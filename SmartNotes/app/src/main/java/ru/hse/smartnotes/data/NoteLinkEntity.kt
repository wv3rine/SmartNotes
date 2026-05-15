package ru.hse.smartnotes.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "note_links",
    indices = [
        Index(value = ["fromNoteId"]),
        Index(value = ["toNoteId"]),
        Index(value = ["fromNoteId", "toNoteId"], unique = true)
    ]
)
data class NoteLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromNoteId: Long,
    val toNoteId: Long,
    val linkType: String, // "manual" | "recommended"
    val createdAt: Long
)