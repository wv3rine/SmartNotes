package ru.hse.smartnotes.domain.graph

import ru.hse.smartnotes.domain.model.Note
import ru.hse.smartnotes.domain.model.NoteAnchor
import ru.hse.smartnotes.domain.model.NoteLink

class BuildGraphUseCase {

    fun buildFullGraph(
        notes: List<Note>,
        links: List<NoteLink>,
        anchors: List<NoteAnchor>
    ): GraphModel {
        // Nodes: all notes
        val nodeIds = notes.map { it.id }.toSet()

        // Edges: from links
        val linkEdges = links
            .filter { it.fromNoteId in nodeIds && it.toNoteId in nodeIds && it.fromNoteId != it.toNoteId }
            .map { GraphEdge(it.fromNoteId, it.toNoteId, EdgeType.LINK) }

        // Edges: from anchors (noteId -> targetNoteId)
        val anchorEdges = anchors
            .filter { it.noteId in nodeIds && it.targetNoteId in nodeIds && it.noteId != it.targetNoteId }
            .map { GraphEdge(it.noteId, it.targetNoteId, EdgeType.HYPERLINK) }

        // Combine + deduplicate edges
        val edges = (linkEdges + anchorEdges)
            .distinctBy { "${it.type}:${it.fromId}:${it.toId}" }

        // Degree: undirected degree for simplicity (counts both in/out)
        val degreeMap = HashMap<Long, Int>()
        for (e in edges) {
            degreeMap[e.fromId] = (degreeMap[e.fromId] ?: 0) + 1
            degreeMap[e.toId] = (degreeMap[e.toId] ?: 0) + 1
        }

        val nodes = notes
            .map { n ->
                GraphNode(
                    id = n.id,
                    title = n.title,
                    degree = degreeMap[n.id] ?: 0
                )
            }
            .sortedWith(compareByDescending<GraphNode> { it.degree }.thenBy { it.title.lowercase() })

        return GraphModel(nodes = nodes, edges = edges)
    }

    fun neighborsOf(
        graph: GraphModel,
        nodeId: Long
    ): List<GraphNode> {
        val neighborIds = graph.edges
            .filter { it.fromId == nodeId || it.toId == nodeId }
            .flatMap { e ->
                if (e.fromId == nodeId) listOf(e.toId) else listOf(e.fromId)
            }
            .distinct()

        val byId = graph.nodes.associateBy { it.id }
        return neighborIds.mapNotNull { byId[it] }
            .sortedWith(compareByDescending<GraphNode> { it.degree }.thenBy { it.title.lowercase() })
    }
}