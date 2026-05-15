package ru.hse.smartnotes.domain.graph

data class GraphNode(
    val id: Long,
    val title: String,
    val degree: Int = 0
)