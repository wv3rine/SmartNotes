package ru.hse.smartnotes.presentation.graph

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import ru.hse.smartnotes.core.AppContainer
import ru.hse.smartnotes.domain.graph.EdgeType
import ru.hse.smartnotes.presentation.graph.layout.RadialFocusLayoutStrategy
import ru.hse.smartnotes.presentation.graph.layout.SpiralLayoutStrategy

enum class GraphMode { FULL, FOCUS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenNote: (Long) -> Unit
) {
    val vm = remember { GraphViewModel(container) }
    val ui by vm.state.collectAsState()
    val graph = ui.graph

    var mode by remember { mutableStateOf(GraphMode.FULL) }
    var showLabels by remember { mutableStateOf(false) }
    var resetSignal by remember { mutableStateOf(0) }
    var centerSignal by remember { mutableStateOf(0) }
    var zoomInSignal by remember { mutableStateOf(0) }
    var zoomOutSignal by remember { mutableStateOf(0) }

    var search by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }

    var showNodeDialog by remember { mutableStateOf(false) }
    var dialogNodeId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Карта заметок", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } }
            )
        }
    ) { padding ->
        if (graph == null) {
            Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Text("Строим граф связей…")
            }
        } else {
            val nodeIds = graph.nodes.map { it.id }
            val edgesPairs = graph.edges.map { it.fromId to it.toId }
            val selectedId = ui.selectedNodeId
            val layout = remember(mode) {
                when (mode) {
                    GraphMode.FULL -> SpiralLayoutStrategy()
                    GraphMode.FOCUS -> RadialFocusLayoutStrategy()
                }
            }

            val notes by remember { container.notesRepository.observeAll() }.collectAsState(initial = emptyList())
            val noteById = remember(notes) { notes.associateBy { it.id } }
            val labels = remember(notes) { notes.associate { it.id to it.title.ifBlank { "Без названия" } } }
            val matches = remember(search, notes) {
                val q = search.trim().lowercase()
                if (q.isBlank()) emptyList()
                else notes.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }.take(10)
            }

            var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(selected = mode == GraphMode.FULL, onClick = { mode = GraphMode.FULL }, label = { Text("Весь граф") })
                        FilterChip(selected = mode == GraphMode.FOCUS, onClick = { mode = GraphMode.FOCUS }, label = { Text("Фокус") })
                        FilterChip(selected = showLabels, onClick = { showLabels = !showLabels }, label = { Text("Подписи") })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AssistChip(onClick = { zoomOutSignal++ }, label = { Text("−") })
                        AssistChip(onClick = { zoomInSignal++ }, label = { Text("+") })
                        AssistChip(onClick = { resetSignal++ }, label = { Text("Сброс") })
                        AssistChip(enabled = selectedId != null, onClick = { centerSignal++ }, label = { Text("К выбранной") })
                    }

                    Text(
                        text = "${graph.nodes.size} заметок · ${graph.edges.size} связей",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = {
                                search = it
                                searchExpanded = it.isNotBlank()
                                if (!hasFocus) focusRequester.requestFocus()
                            },
                            placeholder = { Text("Найти заметку") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged { hasFocus = it.isFocused }
                        )

                        DropdownMenu(
                            expanded = searchExpanded && matches.isNotEmpty(),
                            onDismissRequest = {
                                searchExpanded = false
                                focusRequester.requestFocus()
                            },
                            properties = PopupProperties(focusable = false),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            matches.forEach { n ->
                                DropdownMenuItem(
                                    text = { Text(n.title.ifBlank { "Без названия" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        searchExpanded = false
                                        search = n.title
                                        vm.selectNode(n.id)
                                        centerSignal++
                                        focusRequester.requestFocus()
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                ElevatedCard(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxSize(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(modifier = Modifier.fillMaxSize().onSizeChanged { canvasSize = it }) {
                        val w = canvasSize.width.toFloat()
                        val h = canvasSize.height.toFloat()
                        val positions = remember(graph, mode, selectedId, w, h) {
                            layout.layout(
                                nodeIds = nodeIds,
                                edges = edgesPairs,
                                width = w,
                                height = h,
                                focusId = if (mode == GraphMode.FOCUS) selectedId else null
                            )
                        }
                        val edgesForCanvas = remember(graph) {
                            graph.edges.map { e -> Triple(e.fromId, e.toId, if (e.type == EdgeType.HYPERLINK) "HYPERLINK" else "LINK") }
                        }

                        GraphCanvas(
                            nodePositions = positions,
                            edges = edgesForCanvas,
                            selectedId = selectedId,
                            showLabels = showLabels,
                            labels = labels,
                            resetSignal = resetSignal,
                            centerOnNodeId = selectedId,
                            centerSignal = centerSignal,
                            zoomInSignal = zoomInSignal,
                            zoomOutSignal = zoomOutSignal,
                            onNodeTap = { id ->
                                searchExpanded = false
                                if (ui.selectedNodeId == id) {
                                    dialogNodeId = id
                                    showNodeDialog = true
                                } else {
                                    vm.selectNode(id)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (showNodeDialog && dialogNodeId != null) {
                val id = dialogNodeId!!
                val note = noteById[id]
                val title = note?.title?.ifBlank { "Без названия" } ?: "Без названия"
                val preview = note?.content?.take(220)?.ifBlank { "" } ?: ""

                AlertDialog(
                    onDismissRequest = { showNodeDialog = false },
                    title = { Text(title) },
                    text = { Text(if (preview.isBlank()) "Заметка без текста." else preview) },
                    confirmButton = {
                        TextButton(onClick = {
                            showNodeDialog = false
                            onOpenNote(id)
                        }) { Text("Открыть") }
                    },
                    dismissButton = { TextButton(onClick = { showNodeDialog = false }) { Text("Закрыть") } }
                )
            }
        }
    }
}
