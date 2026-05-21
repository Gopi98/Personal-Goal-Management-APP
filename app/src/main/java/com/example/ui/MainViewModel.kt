package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.getRoutineCoachNudge
import com.example.api.prioritizeTasksWithGemini
import com.example.data.FirebaseService
import com.example.model.Goal
import com.example.model.Task
import com.example.model.VaultTransaction
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val firebaseService = FirebaseService(application)
    private val prefs = application.getSharedPreferences("productivity_hub", Context.MODE_PRIVATE)

    // Auth & Sync States
    private val _currentUserUid = MutableStateFlow(FirebaseAuth.getInstance().currentUser?.uid ?: prefs.getString("custom_uid", "") ?: "")
    val currentUserUid: StateFlow<String> = _currentUserUid.asStateFlow()

    private val _currentUserEmail = MutableStateFlow(FirebaseAuth.getInstance().currentUser?.email ?: prefs.getString("custom_email", "") ?: "")
    val currentUserEmail: StateFlow<String> = _currentUserEmail.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _authError = MutableStateFlow("")
    val authError: StateFlow<String> = _authError.asStateFlow()

    // Task & Goal states
    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _goals = MutableStateFlow<List<Goal>>(emptyList())
    val goals: StateFlow<List<Goal>> = _goals.asStateFlow()

    // Vault (Time Bank) States
    private val _vaultBalance = MutableStateFlow(45)
    val vaultBalance: StateFlow<Int> = _vaultBalance.asStateFlow()

    private val _vaultTransactions = MutableStateFlow<List<VaultTransaction>>(emptyList())
    val vaultTransactions: StateFlow<List<VaultTransaction>> = _vaultTransactions.asStateFlow()

    // AI / Advice States
    private val _aiRecommendation = MutableStateFlow("")
    val aiRecommendation: StateFlow<String> = _aiRecommendation.asStateFlow()

    private val _coachAdvice = MutableStateFlow("Select your mood below and tap 'Coaching' to invite motivating Zen advice based on your dashboard!")
    val coachAdvice: StateFlow<String> = _coachAdvice.asStateFlow()

    private val _currentMood = MutableStateFlow("Focused 🎯")
    val currentMood: StateFlow<String> = _currentMood.asStateFlow()

    private val _isFirebaseConfigured = MutableStateFlow(firebaseService.isConfigured())
    val isFirebaseConfigured: StateFlow<Boolean> = _isFirebaseConfigured.asStateFlow()

    // Pomodoro Customization
    private val _pomodoroTimeLeft = MutableStateFlow(25 * 60)
    val pomodoroTimeLeft: StateFlow<Int> = _pomodoroTimeLeft.asStateFlow()
    
    private val _isPomodoroRunning = MutableStateFlow(false)
    val isPomodoroRunning: StateFlow<Boolean> = _isPomodoroRunning.asStateFlow()

    private val _pomodoroMode = MutableStateFlow("Work") // Work, Short Break, Long Break
    val pomodoroMode: StateFlow<String> = _pomodoroMode.asStateFlow()

    private val _completedSessions = MutableStateFlow(0)
    val completedSessions: StateFlow<Int> = _completedSessions.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        loadTasks()
        loadGoals()
        loadVault()
    }

    fun loadTasks() {
        if (!_isFirebaseConfigured.value) return
        viewModelScope.launch {
            _tasks.value = firebaseService.getTasks(_currentUserUid.value)
        }
    }

    fun loadGoals() {
        if (!_isFirebaseConfigured.value) return
        viewModelScope.launch {
            _goals.value = firebaseService.getGoals(_currentUserUid.value)
        }
    }

    fun loadVault() {
        if (!_isFirebaseConfigured.value) {
            loadLocalVault()
            return
        }
        val uid = _currentUserUid.value
        if (uid.isBlank()) {
            loadLocalVault()
            return
        }
        viewModelScope.launch {
            val data = firebaseService.getVaultData(uid)
            _vaultBalance.value = data.first
            _vaultTransactions.value = data.second
        }
    }

    private fun loadLocalVault() {
        val bal = prefs.getInt("local_vault_balance", 45)
        val rawList = prefs.getString("local_vault_history", "[]") ?: "[]"
        _vaultBalance.value = bal
        try {
            _vaultTransactions.value = Json.decodeFromString(rawList)
        } catch (e: Exception) {
            _vaultTransactions.value = emptyList()
        }
    }

    // --- AUTHENTICATION ACTIONS ---
    fun setCustomUid(uid: String) {
        prefs.edit().putString("custom_uid", uid).apply()
        _currentUserUid.value = uid
        _currentUserEmail.value = "Direct Sync ($uid)"
        loadData()
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        _isAuthLoading.value = true
        _authError.value = ""
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                _isAuthLoading.value = false
                if (task.isSuccessful) {
                    val user = FirebaseAuth.getInstance().currentUser
                    val uid = user?.uid ?: ""
                    prefs.edit().putString("custom_uid", uid).putString("custom_email", email).apply()
                    _currentUserUid.value = uid
                    _currentUserEmail.value = email
                    loadData()
                    onSuccess()
                } else {
                    val msg = task.exception?.localizedMessage ?: "Sign In Failed"
                    _authError.value = msg
                    onFailure(msg)
                }
            }
    }

    fun registerWithEmail(email: String, password: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        _isAuthLoading.value = true
        _authError.value = ""
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                _isAuthLoading.value = false
                if (task.isSuccessful) {
                    val user = FirebaseAuth.getInstance().currentUser
                    val uid = user?.uid ?: ""
                    prefs.edit().putString("custom_uid", uid).putString("custom_email", email).apply()
                    _currentUserUid.value = uid
                    _currentUserEmail.value = email
                    loadData()
                    onSuccess()
                } else {
                    val msg = task.exception?.localizedMessage ?: "Registration Failed"
                    _authError.value = msg
                    onFailure(msg)
                }
            }
    }

    fun logout() {
        FirebaseAuth.getInstance().signOut()
        prefs.edit().remove("custom_uid").remove("custom_email").apply()
        _currentUserUid.value = ""
        _currentUserEmail.value = ""
        _tasks.value = emptyList()
        _goals.value = emptyList()
        loadData() // reloads local/guest data
    }

    // --- VAULT TIME EARN / SPEND ---
    fun earnTime(amount: Int, reason: String) {
        val currentBal = _vaultBalance.value
        var newBal = currentBal + amount
        if (newBal < 0) newBal = 0
        
        val transaction = VaultTransaction(
            id = System.currentTimeMillis().toString(),
            amount = amount,
            reason = reason,
            date = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date())
        )
        val updatedHistory = listOf(transaction) + _vaultTransactions.value
        val trimmedHistory = updatedHistory.take(50)
        
        _vaultBalance.value = newBal
        _vaultTransactions.value = trimmedHistory
        
        val uid = _currentUserUid.value
        if (_isFirebaseConfigured.value && uid.isNotBlank()) {
            viewModelScope.launch {
                firebaseService.updateVaultData(uid, newBal, trimmedHistory)
            }
        } else {
            prefs.edit().apply {
                putInt("local_vault_balance", newBal)
                putString("local_vault_history", Json.encodeToString(trimmedHistory))
                apply()
            }
        }
    }

    fun spendTime(amount: Int, reason: String): Boolean {
        val currentBal = _vaultBalance.value
        if (currentBal - amount < 0) {
            return false // Cannot afford
        }
        earnTime(-amount, reason)
        return true
    }

    // --- TASKS LOGIC ---
    fun addTask(
        title: String,
        category: String = "Work",
        priority: String = "Medium",
        energyLevel: String = "Medium",
        dueDate: String = ""
    ) {
        val newTask = Task(
            title = title,
            category = category,
            priority = priority,
            energyLevel = energyLevel,
            dueDate = dueDate,
            isCompleted = false
        )
        val uid = _currentUserUid.value
        if (_isFirebaseConfigured.value) {
            viewModelScope.launch {
                firebaseService.addTask(uid, newTask)
                loadTasks()
            }
        } else {
            val localTasks = _tasks.value.toMutableList()
            localTasks.add(newTask.copy(id = System.currentTimeMillis().toString()))
            _tasks.value = localTasks
        }
    }

    fun toggleTaskStatus(task: Task) {
        val updatedTask = task.copy(isCompleted = !task.isCompleted, completed = !task.isCompleted)
        
        // Earn/spend time in bank
        if (updatedTask.isCompleted) {
            val amt = when (task.priority) {
                "High", "A" -> 15
                "Medium", "B" -> 10
                "Low", "C" -> 5
                else -> 2
            }
            earnTime(amt, "Completed task: ${task.title}")
        } else {
            val amt = when (task.priority) {
                "High", "A" -> 15
                "Medium", "B" -> 10
                "Low", "C" -> 5
                else -> 2
            }
            earnTime(-amt, "Undo task complete: ${task.title}")
        }

        val uid = _currentUserUid.value
        if (_isFirebaseConfigured.value) {
            viewModelScope.launch {
                firebaseService.updateTask(uid, updatedTask)
                loadTasks()
            }
        } else {
            val localTasks = _tasks.value.toMutableList()
            val index = localTasks.indexOfFirst { it.id == task.id }
            if (index != -1) {
                localTasks[index] = updatedTask
                _tasks.value = localTasks
            }
        }
    }

    fun deleteTask(taskId: String) {
        val uid = _currentUserUid.value
        if (_isFirebaseConfigured.value) {
            viewModelScope.launch {
                firebaseService.deleteTask(uid, taskId)
                loadTasks()
            }
        } else {
            _tasks.value = _tasks.value.filterNot { it.id == taskId }
        }
    }

    // --- GOALS LOGIC ---
    fun addGoal(
        title: String,
        description: String = "",
        category: String = "Personal",
        targetValue: Int = 100,
        deadline: String = ""
    ) {
        val newGoal = Goal(
            title = title,
            description = description,
            category = category,
            targetValue = targetValue,
            currentValue = 0,
            progress = 0f,
            deadline = deadline,
            isCompleted = false
        )
        val uid = _currentUserUid.value
        if (_isFirebaseConfigured.value) {
            viewModelScope.launch {
                firebaseService.addGoal(uid, newGoal)
                loadGoals()
            }
        } else {
            val localGoals = _goals.value.toMutableList()
            localGoals.add(newGoal.copy(id = System.currentTimeMillis().toString()))
            _goals.value = localGoals
        }
    }

    fun updateGoalProgress(goal: Goal, currentValue: Int) {
        val clampedValue = currentValue.coerceIn(0, goal.targetValue)
        val progress = if (goal.targetValue > 0) clampedValue.toFloat() / goal.targetValue.toFloat() else 0f
        
        val newlyCompleted = clampedValue >= goal.targetValue && !goal.isCompleted
        val newlyUncompleted = clampedValue < goal.targetValue && goal.isCompleted

        val updatedGoal = goal.copy(
            currentValue = clampedValue,
            progress = progress,
            isCompleted = clampedValue >= goal.targetValue,
            completed = clampedValue >= goal.targetValue
        )

        // Vault transactions
        if (newlyCompleted) {
            val amt = if (goal.category.equals("Yearly", ignoreCase = true)) 30 else 10
            earnTime(amt, "Completed goal: ${goal.title}")
        } else if (newlyUncompleted) {
            val amt = if (goal.category.equals("Yearly", ignoreCase = true)) 30 else 10
            earnTime(-amt, "Undo goal complete: ${goal.title}")
        }

        val uid = _currentUserUid.value
        if (_isFirebaseConfigured.value) {
            viewModelScope.launch {
                firebaseService.updateGoal(uid, updatedGoal)
                loadGoals()
            }
        } else {
            val localGoals = _goals.value.toMutableList()
            val index = localGoals.indexOfFirst { it.id == goal.id }
            if (index != -1) {
                localGoals[index] = updatedGoal
                _goals.value = localGoals
            }
        }
    }

    fun deleteGoal(goalId: String) {
        val uid = _currentUserUid.value
        if (_isFirebaseConfigured.value) {
            viewModelScope.launch {
                firebaseService.deleteGoal(uid, goalId)
                loadGoals()
            }
        } else {
            _goals.value = _goals.value.filterNot { it.id == goalId }
        }
    }

    // --- GEMINI ACTIONS ---
    fun getGeminiRecommendation() {
        if (_tasks.value.isEmpty()) {
            _aiRecommendation.value = "You have no tasks yet! Please add some to receive custom prioritization."
            return
        }
        _aiRecommendation.value = "Analyzing tasks, matrixing energy load..."
        viewModelScope.launch {
            val taskList = _tasks.value.filter { !it.isCompleted }.map { 
                "${it.title} (${it.category}, Priority: ${it.priority}, Energy: ${it.energyLevel})"
            }
            if (taskList.isEmpty()) {
                _aiRecommendation.value = "Outstanding! All current items are completed. Enjoy some focus downtime!"
                return@launch
            }
            val result = prioritizeTasksWithGemini(taskList)
            _aiRecommendation.value = result
        }
    }

    fun getCoachAdvice(mood: String) {
        _currentMood.value = mood
        _coachAdvice.value = "Summoning Zen coach wisdom..."
        viewModelScope.launch {
            val activeTasksCount = _tasks.value.count { !it.isCompleted }
            val result = getRoutineCoachNudge(mood, activeTasksCount)
            _coachAdvice.value = result
        }
    }

    // --- POMODORO ADVANCED TIMER ---
    fun setPomodoroMode(mode: String) {
        _pomodoroMode.value = mode
        _isPomodoroRunning.value = false
        _pomodoroTimeLeft.value = when (mode) {
            "Work" -> 25 * 60
            "Short Break" -> 5 * 60
            "Long Break" -> 15 * 60
            else -> 25 * 60
        }
    }

    fun tickPomodoro() {
        if (_isPomodoroRunning.value && _pomodoroTimeLeft.value > 0) {
            _pomodoroTimeLeft.value -= 1
        } else if (_pomodoroTimeLeft.value == 0) {
            _isPomodoroRunning.value = false
            if (_pomodoroMode.value == "Work") {
                _completedSessions.value += 1
                earnTime(25, "Completed Pomodoro Work Session")
            }
        }
    }

    fun togglePomodoro() {
        _isPomodoroRunning.value = !_isPomodoroRunning.value
    }

    fun resetPomodoro() {
        _isPomodoroRunning.value = false
        setPomodoroMode(_pomodoroMode.value)
    }
}
