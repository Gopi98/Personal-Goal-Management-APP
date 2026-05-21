package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.model.Task
import com.example.model.Goal
import com.example.model.SubTask
import com.example.model.VaultTransaction
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseService(context: Context) {

    init {
        try {
            // Try initialize Firebase if it isn't configured already via Services plugin
            if (FirebaseApp.getApps(context).isEmpty()) {
                val apiKey = BuildConfig.FIREBASE_API_KEY
                val appId = BuildConfig.FIREBASE_APP_ID
                val projectId = BuildConfig.FIREBASE_PROJECT_ID
                
                if (apiKey != "YOUR_FIREBASE_API_KEY" && apiKey.isNotBlank() && projectId.isNotBlank()) {
                    val options = FirebaseOptions.Builder()
                        .setApiKey(apiKey)
                        .setApplicationId(appId)
                        .setProjectId(projectId)
                        .build()
                    FirebaseApp.initializeApp(context, options)
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    private val db: FirebaseFirestore?
        get() = try {
            val app = FirebaseApp.getInstance()
            val databaseId = BuildConfig.FIREBASE_DATABASE_ID
            if (databaseId.isNotBlank() && databaseId != "YOUR_FIREBASE_DATABASE_ID") {
                FirebaseFirestore.getInstance(app, databaseId)
            } else {
                FirebaseFirestore.getInstance()
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }

    fun getCurrentUid(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    private fun parseSubTasksList(list: List<*>?): List<SubTask> {
        if (list == null) return emptyList()
        return list.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            val id = map["id"] as? String ?: ""
            val title = map["title"] as? String ?: ""
            val completed = map["completed"] as? Boolean ?: false
            val nestedList = map["subtasks"] as? List<*>
            SubTask(
                id = id,
                title = title,
                completed = completed,
                subtasks = parseSubTasksList(nestedList)
            )
        }
    }

    suspend fun getTasks(uid: String): List<Task> {
        val firestore = db ?: return emptyList()
        val colRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("tasks")
        } else {
            firestore.collection("tasks")
        }
        return try {
            val snapshot = colRef.get().await()
            snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                
                val title = data["title"] as? String ?: ""
                val completed = data["completed"] as? Boolean ?: data["isCompleted"] as? Boolean ?: false
                val isCompleted = completed
                val priority = data["priority"] as? String ?: "Medium"
                val energyLevel = data["energyLevel"] as? String ?: "Medium"
                val category = data["category"] as? String ?: "Work"
                val dueDate = data["dueDate"] as? String ?: data["date"] as? String ?: ""
                val date = data["date"] as? String ?: dueDate
                val notes = data["notes"] as? String ?: ""
                val ownerId = data["ownerId"] as? String ?: uid
                
                val subtasksRaw = data["subtasks"] as? List<*>
                val subtasks = parseSubTasksList(subtasksRaw)
                
                Task(
                    id = doc.id,
                    title = title,
                    completed = completed,
                    isCompleted = isCompleted,
                    priority = priority,
                    energyLevel = energyLevel,
                    category = category,
                    dueDate = dueDate,
                    date = date,
                    notes = notes,
                    ownerId = ownerId,
                    subtasks = subtasks
                )
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun addTask(uid: String, task: Task): String {
        val firestore = db ?: return ""
        val colRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("tasks")
        } else {
            firestore.collection("tasks")
        }
        return try {
            val taskMap = mapOf(
                "title" to task.title,
                "completed" to task.isCompleted,
                "isCompleted" to task.isCompleted,
                "priority" to task.priority,
                "energyLevel" to task.energyLevel,
                "category" to task.category,
                "dueDate" to task.dueDate,
                "date" to (if (task.date.isNotBlank()) task.date else task.dueDate),
                "notes" to task.notes,
                "ownerId" to (if (task.ownerId.isNotBlank()) task.ownerId else uid),
                "subtasks" to task.subtasks.map { it.toMap() }
            )
            val ref = colRef.add(taskMap).await()
            ref.id
        } catch (e: Throwable) {
            ""
        }
    }

    suspend fun updateTask(uid: String, task: Task) {
        val firestore = db ?: return
        if (task.id.isBlank()) return
        val docRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("tasks").document(task.id)
        } else {
            firestore.collection("tasks").document(task.id)
        }
        try {
            val taskMap = mapOf(
                "title" to task.title,
                "completed" to task.isCompleted,
                "isCompleted" to task.isCompleted,
                "priority" to task.priority,
                "energyLevel" to task.energyLevel,
                "category" to task.category,
                "dueDate" to task.dueDate,
                "date" to (if (task.date.isNotBlank()) task.date else task.dueDate),
                "notes" to task.notes,
                "ownerId" to (if (task.ownerId.isNotBlank()) task.ownerId else uid),
                "subtasks" to task.subtasks.map { it.toMap() }
            )
            docRef.set(taskMap).await()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    suspend fun deleteTask(uid: String, id: String) {
        val firestore = db ?: return
        if (id.isBlank()) return
        val docRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("tasks").document(id)
        } else {
            firestore.collection("tasks").document(id)
        }
        try {
            docRef.delete().await()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    suspend fun getGoals(uid: String): List<Goal> {
        val firestore = db ?: return emptyList()
        val colRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("goals")
        } else {
            firestore.collection("goals")
        }
        return try {
            val snapshot = colRef.get().await()
            snapshot.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                
                val title = data["title"] as? String ?: ""
                val description = data["description"] as? String ?: ""
                val category = data["category"] as? String ?: data["type"] as? String ?: "Personal"
                val type = data["type"] as? String ?: category
                
                // progress in web is 0..100, in Android it is 0f..1f (Float)
                val rawProgress = data["progress"]
                val progress = when (rawProgress) {
                    is Number -> {
                        val num = rawProgress.toFloat()
                        if (num > 1.1f) num / 100f else num
                    }
                    else -> 0f
                }
                
                val targetValue = (data["targetValue"] as? Number)?.toInt() ?: 100
                val currentValue = (data["currentValue"] as? Number)?.toInt() ?: 0
                val deadline = data["deadline"] as? String ?: ""
                val completed = data["completed"] as? Boolean ?: data["isCompleted"] as? Boolean ?: false
                val isCompleted = completed
                val notes = data["notes"] as? String ?: ""
                val ownerId = data["ownerId"] as? String ?: uid
                val createdAt = data["createdAt"] as? String ?: ""
                
                val subtasksRaw = data["subtasks"] as? List<*>
                val subtasks = parseSubTasksList(subtasksRaw)
                
                Goal(
                    id = doc.id,
                    title = title,
                    description = description,
                    category = category,
                    type = type,
                    progress = progress,
                    targetValue = targetValue,
                    currentValue = currentValue,
                    deadline = deadline,
                    isCompleted = isCompleted,
                    completed = completed,
                    notes = notes,
                    ownerId = ownerId,
                    createdAt = createdAt,
                    subtasks = subtasks
                )
            }
        } catch (e: Throwable) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun addGoal(uid: String, goal: Goal): String {
        val firestore = db ?: return ""
        val colRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("goals")
        } else {
            firestore.collection("goals")
        }
        return try {
            val goalMap = mapOf(
                "title" to goal.title,
                "description" to goal.description,
                "category" to goal.category,
                "type" to (if (goal.type.isNotBlank()) goal.type else goal.category),
                "progress" to (goal.progress * 100f).toInt(), // Web expects 0 to 100
                "targetValue" to goal.targetValue,
                "currentValue" to goal.currentValue,
                "deadline" to goal.deadline,
                "completed" to goal.isCompleted,
                "isCompleted" to goal.isCompleted,
                "notes" to goal.notes,
                "ownerId" to (if (goal.ownerId.isNotBlank()) goal.ownerId else uid),
                "createdAt" to (if (goal.createdAt.isNotBlank()) goal.createdAt else java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.format(java.util.Date())),
                "subtasks" to goal.subtasks.map { it.toMap() }
            )
            val ref = colRef.add(goalMap).await()
            ref.id
        } catch (e: Throwable) {
            ""
        }
    }

    suspend fun updateGoal(uid: String, goal: Goal) {
        val firestore = db ?: return
        if (goal.id.isBlank()) return
        val docRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("goals").document(goal.id)
        } else {
            firestore.collection("goals").document(goal.id)
        }
        try {
            val goalMap = mapOf(
                "title" to goal.title,
                "description" to goal.description,
                "category" to goal.category,
                "type" to (if (goal.type.isNotBlank()) goal.type else goal.category),
                "progress" to (goal.progress * 100f).toInt(), // Web expects 0 to 100
                "targetValue" to goal.targetValue,
                "currentValue" to goal.currentValue,
                "deadline" to goal.deadline,
                "completed" to goal.isCompleted,
                "isCompleted" to goal.isCompleted,
                "notes" to goal.notes,
                "ownerId" to (if (goal.ownerId.isNotBlank()) goal.ownerId else uid),
                "createdAt" to (if (goal.createdAt.isNotBlank()) goal.createdAt else java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }.format(java.util.Date())),
                "subtasks" to goal.subtasks.map { it.toMap() }
            )
            docRef.set(goalMap).await()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    suspend fun deleteGoal(uid: String, id: String) {
        val firestore = db ?: return
        if (id.isBlank()) return
        val docRef = if (uid.isNotBlank()) {
            firestore.collection("users").document(uid).collection("goals").document(id)
        } else {
            firestore.collection("goals").document(id)
        }
        try {
            docRef.delete().await()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    suspend fun getVaultData(uid: String): Pair<Int, List<VaultTransaction>> {
        val firestore = db ?: return Pair(45, emptyList())
        if (uid.isBlank()) return Pair(45, emptyList())
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            val balance = doc.getLong("timeBankBalance")?.toInt() ?: 45
            val historyRaw = doc.get("timeBankHistory") as? List<Map<String, Any>> ?: emptyList()
            val historyList = historyRaw.mapNotNull { map ->
                try {
                    VaultTransaction(
                        id = map["id"] as? String ?: "",
                        amount = (map["amount"] as? Long)?.toInt() ?: 0,
                        reason = map["reason"] as? String ?: "",
                        date = map["date"] as? String ?: ""
                    )
                } catch (t: Throwable) {
                    null
                }
            }
            Pair(balance, historyList)
        } catch (e: Throwable) {
            Pair(45, emptyList())
        }
    }

    suspend fun updateVaultData(uid: String, balance: Int, history: List<VaultTransaction>) {
        val firestore = db ?: return
        if (uid.isBlank()) return
        try {
            val docRef = firestore.collection("users").document(uid)
            val data = mapOf(
                "timeBankBalance" to balance,
                "timeBankHistory" to history.map { 
                    mapOf(
                        "id" to it.id,
                        "amount" to it.amount,
                        "reason" to it.reason,
                        "date" to it.date
                    )
                }
            )
            docRef.set(data, com.google.firebase.firestore.SetOptions.merge()).await()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun isConfigured(): Boolean {
        return db != null
    }
}
