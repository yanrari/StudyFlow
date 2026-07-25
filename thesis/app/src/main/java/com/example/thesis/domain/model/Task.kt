package com.example.thesis.domain.model // Убедитесь, что пакет ваш

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

enum class TaskType(val weight: Double, val displayName: String, val estimatedHours: Int) {
    DIPLOMA(1.0, "Диплом", 10),
    COURSEWORK(0.9, "Курсовая работа", 10),
    EXAM(0.8, "Экзамен", 8),
    CREDIT(0.7, "Тест", 2),
    TEST(0.6, "Контрольная", 6),
    LAB(0.5, "Лабораторная", 4),
    PRACTICE(0.4, "Практическая", 4),
    ESSAY(0.3, "Реферат", 2)
}

enum class Priority(val displayName: String) {
    LOW("Низкий"),
    MEDIUM("Средний"),
    HIGH("Высокий")
}

enum class Status { PENDING, COMPLETED, POSTPONED }

// Это исходная задача (Бэклог)
@JsonIgnoreProperties(value = ["important"], ignoreUnknown = true)
data class Task(
    val id: String = UUID.randomUUID().toString(),
    var title: String,
    var subject: String,
    val type: TaskType,
    var dueDate: LocalDate,
    var status: Status = Status.PENDING, // По умолчанию задача "в ожидании"
    var parentId: String? = null,
    var subTasks: List<Task> = emptyList(), // Список для декомпозиции
    var isFrogOfTheDay: Boolean = false,
    val chaptersCount: Int? = null,

    // Поля для расписания
    var scheduledDate: LocalDate? = null,
    var startTime: LocalTime? = null,
    var endTime: LocalTime? = null
) {
    // Вес >= 0.7 считается высоким приоритетом (HIGH)
    val important: Boolean get() = type.weight >= 0.7
}

// Это конкретный блок в расписании (на 2 часа)
data class ScheduleSlot(
    val id: String = UUID.randomUUID().toString(),
    val parentTaskId: String,
    val title: String,
    val subject: String,
    val type: TaskType,
    val priority: Priority,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    var isFrog: Boolean = false
)
