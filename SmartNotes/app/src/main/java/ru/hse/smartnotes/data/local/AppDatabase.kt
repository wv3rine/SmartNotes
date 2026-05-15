package ru.hse.smartnotes.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [NoteEntity::class, NoteLinkEntity::class, NoteAnchorEntity::class],
    version = 3
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun noteLinkDao(): NoteLinkDao
    abstract fun noteAnchorDao(): NoteAnchorDao
}