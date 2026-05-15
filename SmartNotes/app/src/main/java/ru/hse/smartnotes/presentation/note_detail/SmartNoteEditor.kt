package ru.hse.smartnotes.presentation.note_detail

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import ru.hse.smartnotes.domain.model.NoteAnchor

@Composable
fun SmartNoteEditor(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    anchors: List<NoteAnchor>,
    modifier: Modifier = Modifier,
    fontSizeSp: Int = 16,
    onCreateHyperlinkRequested: (start: Int, end: Int, selectedText: String) -> Unit,
    onAnchorTap: (anchorId: Long, targetNoteId: Long) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    var toolbarVisible by remember { mutableStateOf(false) }
    var toolbarRect by remember { mutableStateOf(Rect.Zero) }

    val hasSelection =
        !value.selection.collapsed &&
                value.selection.start >= 0 && value.selection.end >= 0 &&
                value.selection.start <= value.text.length &&
                value.selection.end <= value.text.length &&
                value.selection.start != value.selection.end

    val hasSelectionState by rememberUpdatedState(hasSelection)

    fun selectedRange(): Pair<Int, Int> {
        val s = minOf(value.selection.start, value.selection.end)
        val e = maxOf(value.selection.start, value.selection.end)
        return s to e
    }

    fun collapseSelection() {
        if (!hasSelection) return
        val (_, e) = selectedRange()
        onValueChange(value.copy(selection = TextRange(e, e)))
    }

    fun selectedText(): String {
        if (!hasSelection) return ""
        val (s, e) = selectedRange()
        return value.text.substring(s, e)
    }

    fun copy() {
        if (!hasSelection) return
        clipboard.setText(AnnotatedString(selectedText()))
        toolbarVisible = false
        collapseSelection()
    }

    fun paste() {
        val clip = clipboard.getText()?.text ?: return
        val (s, e) = selectedRange()
        val newText = buildString {
            append(value.text.substring(0, s))
            append(clip)
            append(value.text.substring(e))
        }
        val newCursor = (s + clip.length).coerceIn(0, newText.length)
        onValueChange(value.copy(text = newText, selection = TextRange(newCursor, newCursor)))
        toolbarVisible = false
    }

    fun selectAll() {
        onValueChange(value.copy(selection = TextRange(0, value.text.length)))
        toolbarVisible = true
    }

    fun createHyperlink() {
        if (!hasSelection) return
        val (s, e) = selectedRange()
        val txt = value.text.substring(s, e)
        toolbarVisible = false
        collapseSelection()
        onCreateHyperlinkRequested(s, e, txt)
    }

    val customToolbar = remember {
        object : TextToolbar {
            override val status: TextToolbarStatus
                get() = if (toolbarVisible) TextToolbarStatus.Shown else TextToolbarStatus.Hidden

            override fun hide() {
                toolbarVisible = false
            }

            override fun showMenu(
                rect: Rect,
                onCopyRequested: (() -> Unit)?,
                onPasteRequested: (() -> Unit)?,
                onCutRequested: (() -> Unit)?,
                onSelectAllRequested: (() -> Unit)?
            ) {
                if (!hasSelectionState) {
                    toolbarVisible = false
                    return
                }
                toolbarRect = rect
                toolbarVisible = true
            }
        }
    }

    val visualTransformation = remember(value.text, anchors) {
        VisualTransformation { text ->
            val annotated = buildAnnotatedText(text.text, anchors)
            TransformedText(annotated, OffsetMapping.Identity)
        }
    }

    CompositionLocalProvider(LocalTextToolbar provides customToolbar) {
        Box(modifier = modifier) {

            BasicTextField(
                value = value,
                onValueChange = {
                    if (toolbarVisible && it.selection.collapsed) toolbarVisible = false
                    onValueChange(it)
                },
                modifier = Modifier.matchParentSize(),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = fontSizeSp.sp),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                onTextLayout = { layoutResult = it },
                visualTransformation = visualTransformation,
                decorationBox = { inner ->
                    if (value.text.isEmpty()) {
                        Text(
                            text = "Начните писать...",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = fontSizeSp.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    inner()
                }
            )

            // Overlay tap detector ONLY for hyperlink taps.
            // If tap is not on a hyperlink, we do nothing (TextField still works normally for input/focus/selection).
            if (anchors.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(value.text, anchors) {
                            detectTapGestures { pos ->
                                val lr = layoutResult ?: return@detectTapGestures
                                val offset = lr.getOffsetForPosition(pos)
                                val hit = findAnchorHit(value.text, anchors, offset)
                                if (hit != null) {
                                    toolbarVisible = false
                                    collapseSelection()
                                    onAnchorTap(hit.id, hit.targetNoteId)
                                }
                            }
                        }
                )
            }

            DropdownMenu(
                expanded = toolbarVisible && hasSelection,
                onDismissRequest = {
                    toolbarVisible = false
                    collapseSelection()
                }
            ) {
                DropdownMenuItem(text = { Text("Копировать") }, enabled = hasSelection, onClick = { copy() })
                DropdownMenuItem(
                    text = { Text("Вставить") },
                    enabled = clipboard.getText()?.text?.isNotBlank() == true,
                    onClick = { paste() }
                )
                DropdownMenuItem(text = { Text("Выделить всё") }, enabled = value.text.isNotEmpty(), onClick = { selectAll() })
                DropdownMenuItem(text = { Text("Создать ссылку") }, enabled = hasSelection, onClick = { createHyperlink() })
            }
        }
    }
}

private fun findAnchorHit(text: String, anchors: List<NoteAnchor>, offset: Int): NoteAnchor? {
    for (a in anchors) {
        val s = a.startIndex
        val e = a.endIndex
        if (s < 0 || e > text.length || s >= e) continue
        if (offset < s || offset >= e) continue
        val actual = text.substring(s, e)
        if (actual != a.anchorText) continue
        return a
    }
    return null
}

private fun buildAnnotatedText(text: String, anchors: List<NoteAnchor>): AnnotatedString {
    val builder = AnnotatedString.Builder(text)
    val sorted = anchors.sortedBy { it.startIndex }
    var lastEnd = -1

    for (a in sorted) {
        val s = a.startIndex
        val e = a.endIndex
        if (s < 0 || e > text.length || s >= e) continue
        if (s < lastEnd) continue
        val actual = text.substring(s, e)
        if (actual != a.anchorText) continue

        builder.addStyle(
            SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium),
            s, e
        )
        lastEnd = e
    }
    return builder.toAnnotatedString()
}