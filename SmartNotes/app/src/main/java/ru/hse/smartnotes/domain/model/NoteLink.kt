package ru.hse.smartnotes.domain.model

data class NoteLink(
    val fromNoteId: Long,
    val toNoteId: Long,
    val linkType: String,
    val createdAt: Long
)