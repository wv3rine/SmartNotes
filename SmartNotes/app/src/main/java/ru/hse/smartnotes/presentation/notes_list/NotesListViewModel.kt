package ru.hse.smartnotes.presentation.notes_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.hse.smartnotes.core.AppContainer
import ru.hse.smartnotes.domain.model.Note

class NotesListViewModel(container: AppContainer) : ViewModel() {
    val notes: StateFlow<List<Note>> =
        container.notesRepository.observeAll()
            .map { it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}