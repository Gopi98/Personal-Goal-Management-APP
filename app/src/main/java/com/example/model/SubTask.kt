package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class SubTask(
    val id: String = "",
    val title: String = "",
    val completed: Boolean = false,
    val subtasks: List<SubTask> = emptyList()
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "title" to title,
            "completed" to completed,
            "subtasks" to subtasks.map { it.toMap() }
        )
    }
}
