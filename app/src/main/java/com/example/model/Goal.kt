package com.example.model

data class Goal(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Personal", // Personal, Career, Health, Finance, Education
    val type: String = "Personal", // Web uses "type" (yearly, monthly, weekly, etc.)
    val progress: Float = 0f, // 0f to 1f in mobile, mapper transforms to/from 0..100 for web compatibility
    val targetValue: Int = 100,
    val currentValue: Int = 0,
    val deadline: String = "",
    val isCompleted: Boolean = false,
    val completed: Boolean = false,
    val notes: String = "",
    val ownerId: String = "",
    val createdAt: String = "",
    val subtasks: List<SubTask> = emptyList()
)
