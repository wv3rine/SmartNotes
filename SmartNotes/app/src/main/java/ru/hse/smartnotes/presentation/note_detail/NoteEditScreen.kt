package ru.hse.smartnotes.presentation.note_detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.hse.smartnotes.core.AppContainer
import ru.hse.smartnotes.core.UserPrefs
import ru.hse.smartnotes.domain.model.Note
import ru.hse.smartnotes.domain.recommendation.RecommendationAction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditScreen(
    container: AppContainer,
    noteId: Long,
    onBack: () -> Unit,
    onOpenNote: ((Long) -> Unit)? = null
) {
    val fontSizeSp by container.userPrefs.fontSizeSp.collectAsState(initial = UserPrefs.DEFAULT_FONT_SIZE)
    val vm = remember(noteId) { NoteEditViewModel(container, noteId) }

    val state by vm.state.collectAsState()
    val linkedNotes by vm.linkedNotes.collectAsState()
    val anchors by vm.anchors.collectAsState()
    val recommendations by vm.recommendations.collectAsState()
    val allNotes by container.notesRepository.observeAll().collectAsState(initial = emptyList())

    var contentField by remember { mutableStateOf(TextFieldValue("")) }
    var initialized by remember(noteId) { mutableStateOf(false) }

    LaunchedEffect(noteId, state.isLoading) {
        if (!state.isLoading && !initialized) {
            contentField = TextFieldValue(state.content)
            initialized = true
        }
    }

    val scope = rememberCoroutineScope()

    var showLinkDialog by remember { mutableStateOf(false) }
    var bidirectional by remember { mutableStateOf(false) }
    var allNotesForLink by remember { mutableStateOf<List<Note>>(emptyList()) }

    var showHyperlinkDialog by remember { mutableStateOf(false) }
    var allNotesForHyperlink by remember { mutableStateOf<List<Note>>(emptyList()) }
    var pendingStart by remember { mutableStateOf(0) }
    var pendingEnd by remember { mutableStateOf(0) }
    var pendingSelectedText by remember { mutableStateOf("") }

    var showAnchorDialog by remember { mutableStateOf(false) }
    var tappedAnchorId by remember { mutableStateOf<Long?>(null) }
    var tappedAnchorTargetId by remember { mutableStateOf<Long?>(null) }
    var tappedAnchorText by remember { mutableStateOf<String?>(null) }

    fun loadAllNotesForLink() {
        scope.launch {
            allNotesForLink = container.notesRepository.observeAll().first().filter { it.id != noteId }
            showLinkDialog = true
        }
    }

    fun titleForNote(id: Long): String = if (allNotes.isEmpty()) "Заметка" else allNotes.firstOrNull { it.id == id }?.title?.ifBlank { "Без названия" } ?: "Заметка удалена"

    fun openHyperlinkDialog(start: Int, end: Int, text: String) {
        scope.launch {
            allNotesForHyperlink = container.notesRepository.observeAll().first().filter { it.id != noteId }
            pendingStart = start
            pendingEnd = end
            pendingSelectedText = text
            showHyperlinkDialog = true
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (noteId == 0L) "Новая заметка" else "Редактирование", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                if (state.isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = vm::onTitleChange,
                        label = { Text("Заголовок") },
                        placeholder = { Text("Например: Архитектура SmartNotes") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(onClick = { scope.launch { container.userPrefs.setFontSizeSp(fontSizeSp - 1) } }, label = { Text("A−") })
                            AssistChip(onClick = { scope.launch { container.userPrefs.setFontSizeSp(fontSizeSp + 1) } }, label = { Text("A+") })
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Surface(
                        tonalElevation = 2.dp,
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
                            SmartNoteEditor(
                                value = contentField,
                                onValueChange = {
                                    contentField = it
                                    vm.onContentChange(it.text)
                                },
                                anchors = anchors,
                                fontSizeSp = fontSizeSp,
                                onCreateHyperlinkRequested = { start, end, selectedText ->
                                    openHyperlinkDialog(start, end, selectedText)
                                },
                                onAnchorTap = { anchorId, targetId ->
                                    tappedAnchorId = anchorId
                                    tappedAnchorTargetId = targetId
                                    tappedAnchorText = anchors.firstOrNull { it.id == anchorId }?.anchorText
                                    showAnchorDialog = true
                                },
                                modifier = Modifier.fillMaxWidth().height(280.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { vm.save { onBack() } }) { Text("Сохранить") }
                        if (noteId != 0L) {
                            OutlinedButton(onClick = { vm.delete { onBack() } }) { Text("Удалить") }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Рекомендации", subtitle = "") {
                    if (recommendations.isEmpty()) {
                        EmptyInlineText("Пока нет")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recommendations.forEach { rec ->
                                val actionLabel = when (rec.action) {
                                    is RecommendationAction.AddLink -> "Связать"
                                    is RecommendationAction.AddHyperlink -> "Создать ссылку"
                                }
                                RecommendationItemCard(
                                    title = rec.targetTitle.ifBlank { "Без названия" },
                                    reason = rec.reason,
                                    actionLabel = actionLabel,
                                    onApply = { vm.applyRecommendation(rec) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Гиперссылки", subtitle = "") {
                    if (anchors.isEmpty()) {
                        EmptyInlineText("Пока нет")
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            anchors.forEach { a ->
                                val isRangeValid = a.startIndex >= 0 && a.endIndex <= state.content.length && a.startIndex < a.endIndex
                                val actualText = if (isRangeValid) state.content.substring(a.startIndex, a.endIndex) else ""
                                val isBroken = !isRangeValid || actualText != a.anchorText

                                LinkItemCard(
                                    title = if (isBroken) "Ссылка недоступна" else a.anchorText,
                                    subtitle = titleForNote(a.targetNoteId) + if (isBroken) " · фрагмент изменён" else "",
                                    enabled = !isBroken,
                                    onOpen = { onOpenNote?.invoke(a.targetNoteId) },
                                    onDelete = { vm.deleteHyperlink(a.id) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Связи", subtitle = "") {
                    if (noteId == 0L) {
                        EmptyInlineText("Сначала сохраните заметку")
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(onClick = { loadAllNotesForLink() }) { Text("Добавить") }
                            FilterChip(
                                selected = bidirectional,
                                onClick = { bidirectional = !bidirectional },
                                label = { Text("В обе стороны") }
                            )
                        }
                    }

                    if (noteId != 0L && linkedNotes.isEmpty()) {
                        EmptyInlineText("Пока нет")
                    } else if (linkedNotes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            linkedNotes.forEach { linked ->
                                ElevatedCard(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenNote?.invoke(linked.id) },
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    ListItem(
                                        headlineContent = { Text(linked.title.ifBlank { "Без названия" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        supportingContent = { Text(linked.content.ifBlank { "Пустая заметка" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        trailingContent = { TextButton(onClick = { vm.removeLink(linked.id, bidirectional) }) { Text("Удалить") } }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAnchorDialog) {
        AlertDialog(
            onDismissRequest = { showAnchorDialog = false },
            title = { Text(tappedAnchorTargetId?.let(::titleForNote) ?: "Гиперссылка") },
            text = { Text(tappedAnchorText?.takeIf { it.isNotBlank() }?.let { "«$it»" } ?: "Ссылка") },
            confirmButton = {
                TextButton(onClick = {
                    showAnchorDialog = false
                    tappedAnchorTargetId?.let { onOpenNote?.invoke(it) }
                }) { Text("Открыть") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        tappedAnchorId?.let { vm.deleteHyperlink(it) }
                        showAnchorDialog = false
                    }) { Text("Удалить") }
                    TextButton(onClick = { showAnchorDialog = false }) { Text("Отмена") }
                }
            }
        )
    }

    if (showLinkDialog) {
        NoteSelectionDialog(
            title = "Связать с заметкой",
            notes = allNotesForLink,
            onDismiss = { showLinkDialog = false },
            onSelect = { n ->
                vm.addLink(n.id, bidirectional)
                showLinkDialog = false
            }
        )
    }

    if (showHyperlinkDialog) {
        NoteSelectionDialog(
            title = "Куда ведёт ссылка",
            notes = allNotesForHyperlink,
            onDismiss = { showHyperlinkDialog = false },
            onSelect = { n ->
                vm.addHyperlink(n.id, pendingStart, pendingEnd, pendingSelectedText)
                contentField = contentField.copy(selection = TextRange(pendingEnd, pendingEnd))
                showHyperlinkDialog = false
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String = "", content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

@Composable
private fun RecommendationItemCard(title: String, reason: String, actionLabel: String, onApply: () -> Unit) {
    ElevatedCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = onApply, modifier = Modifier.align(Alignment.End)) { Text(actionLabel) }
        }
    }
}

@Composable
private fun EmptyInlineText(text: String) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Text(text, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LinkItemCard(title: String, subtitle: String, enabled: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(enabled = enabled, onClick = onOpen) { Text("Открыть") }
                TextButton(onClick = onDelete) { Text("Удалить") }
            }
        }
    }
}

@Composable
private fun NoteSelectionDialog(title: String, notes: List<Note>, onDismiss: () -> Unit, onSelect: (Note) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (notes.isEmpty()) {
                Text("Нет доступных заметок.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(notes, key = { it.id }) { n ->
                        ElevatedCard(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onSelect(n) }
                        ) {
                            ListItem(
                                headlineContent = { Text(n.title.ifBlank { "Без названия" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(n.content, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}
