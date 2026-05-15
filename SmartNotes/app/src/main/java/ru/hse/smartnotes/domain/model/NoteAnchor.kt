package ru.hse.smartnotes.domain.model

data class NoteAnchor(
    val id: Long,
    val noteId: Long,
    val targetNoteId: Long,
    val startIndex: Int,
    val endIndex: Int,
    val anchorText: String,
    val createdAt: Long
)