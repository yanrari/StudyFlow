package com.example.thesis.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.thesis.domain.model.RetrofitClient // Ваш путь к RetrofitClient
import com.example.thesis.domain.model.StatusUpdateRequest
import com.example.thesis.domain.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class PlannerViewModel : ViewModel() {

    private val api = RetrofitClient.api

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _schedule = MutableStateFlow<List<ScheduleSlot>>(emptyList())
    val schedule: StateFlow<List<ScheduleSlot>> = _schedule.asStateFlow()

    private val _recommendations = MutableStateFlow<List<String>>(emptyList())
    val recommendations: StateFlow<List<String>> = _recommendations.asStateFlow()

    init {
        // Загружаем данные с сервера при запуске приложения
        refreshData()
    }

    private fun refreshData() {
        viewModelScope.launch {
            try {
                _tasks.value = api.getTasks()
                _schedule.value = api.getSchedule()
            } catch (e: Exception) {
                e.printStackTrace() // Здесь можно добавить обработку ошибок сети
            }
        }
    }

    fun addTask(title: String, subject: String, type: TaskType, dueDate: LocalDate, chaptersCount: Int? = null) {
        viewModelScope.launch {
            val newTask = Task(title = title, subject = subject, type = type, dueDate = dueDate, chaptersCount = chaptersCount)
            try {
                api.addTask(newTask)
                refreshData() // Обновляем списки после добавления
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            try {
                // Говорим серверу удалить задачу
                api.deleteTask(taskId)
                // Запрашиваем у сервера свежие списки без удаленной задачи
                refreshData()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun generateSchedule() {
        viewModelScope.launch {
            try {
                // Сервер сам всё считает и присылает готовое расписание!
                _schedule.value = api.generateSchedule()
                _tasks.value = api.getTasks() // Обновляем статусы задач
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun updateSlotStatus(slotId: String, newStatus: Status) {
        viewModelScope.launch {
            try {
                val slot = _schedule.value.find { it.id == slotId } ?: return@launch

                // Отправляем новый статус на бэкенд
                api.updateTaskStatus(slot.id, StatusUpdateRequest(newStatus))

                // Запрашиваем актуальное состояние у сервера
                refreshData()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Единственная локальная функция, оставшаяся для UI (быстрой проверки свайпа)
    fun canPostponeSlot(slot: ScheduleSlot): Boolean {
        if (slot.isFrog) return false
        val originalTask = _tasks.value.find { it.id == slot.parentTaskId } ?: return false
        val isUrgent = ChronoUnit.DAYS.between(LocalDate.now(), originalTask.dueDate) <= 7

        return when (slot.priority) {
            Priority.HIGH -> !isUrgent
            Priority.MEDIUM -> false
            Priority.LOW -> true
        }
    }

    fun fetchPersonalRecommendations() {
        viewModelScope.launch {
            try {
                _recommendations.value = api.getRecommendations()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}