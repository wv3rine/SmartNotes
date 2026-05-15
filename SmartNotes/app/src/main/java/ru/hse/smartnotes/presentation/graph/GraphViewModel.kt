package ru.hse.smartnotes.presentation.graph

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import ru.hse.smartnotes.core.AppContainer
import ru.hse.smartnotes.domain.graph.GraphModel

data class GraphUiState(
    val graph: GraphModel? = null,
    val selectedNodeId: Long? = null,
    val query: String = ""
)

class GraphViewModel(private val container: AppContainer) : ViewModel() {

    private val selectedNodeId = MutableStateFlow<Long?>(null)
    private val query = MutableStateFlow("")

    private val graphFlow: Flow<GraphModel> =
        combine(
            container.notesRepository.observeAll(),
            container.notesRepository.observeAllLinks(),
            container.notesRepository.observeAllAnchors()
        ) { notes, links, anchors ->
            container.buildGraphUseCase.buildFullGraph(notes, links, anchors)
        }

    val state: StateFlow<GraphUiState> =
        combine(graphFlow, selectedNodeId, query) { graph, sel, q ->
            GraphUiState(graph = graph, selectedNodeId = sel, query = q)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GraphUiState())

    fun selectNode(id: Long?) { selectedNodeId.value = id }
    fun setQuery(q: String) { query.value = q }
}