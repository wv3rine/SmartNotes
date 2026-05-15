package ru.hse.smartnotes.domain.graph

data class GraphModel(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>
)