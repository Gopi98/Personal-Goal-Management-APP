package com.example.model

data class Task(
    val id: String = "",
    val title: String = "",
    val isCompleted: Boolean = false,
    val completed: Boolean = false,
    val priority: String = "Medium", // High, Medium, Low
    val energyLevel: String = "Medium", // High, Medium, Low
    val category: String = "Work", // Work, Personal, Fitness, Mind, Finance
    val dueDate: String = "",
    val date: String = "",
    val notes: String = "",
    val ownerId: String = "",
    val subtasks: List<SubTask> = emptyList()
)
