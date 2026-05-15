package ru.hse.smartnotes.domain.graph

data class GraphEdge(
    val fromId: Long,
    val toId: Long,
    val type: EdgeType
)