package com.example.thesisBackend.services

import com.example.thesisBackend.models.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.Collections

class TaskService {
    // Потокобезопасный список для имитации базы данных
    val tasks = Collections.synchronizedList(mutableListOf<Task>())
    val schedule = Collections.synchronizedList(mutableListOf<ScheduleSlot>())

    fun getAllTasks(): List<Task> = tasks.toList()

    fun addTask(task: Task) {
        tasks.add(task)
    }

    fun deleteTask(id: String) {
        // Удаляем саму задачу
        tasks.removeIf { it.id == id }
        // И заодно вычищаем её из расписания, если она там была
        schedule.removeIf { it.parentTaskId == id }
    }

    fun updateStatus(id: String, newStatus: Status) {
        val slot = schedule.find { it.id == id } ?: return
        schedule.removeIf { it.id == id }

        val finalStatus = if (newStatus == Status.POSTPONED) Status.PENDING else newStatus
        val dateForAnalytics = if (newStatus == Status.COMPLETED) slot.date else null

        // ЛОГИКА ДЛЯ ПОДЗАДАЧ (которая случайно потерялась)
        for (i in tasks.indices) {
            val task = tasks[i]
            if (task.id == slot.parentTaskId) {
                tasks[i] = task.copy(
                    status = finalStatus,
                    scheduledDate = dateForAnalytics ?: task.scheduledDate
                )
                return
            } else if (task.subTasks.isNotEmpty()) {
                val updatedSubTasks = task.subTasks.map { sub ->
                    if (sub.id == slot.parentTaskId) sub.copy(
                        status = finalStatus,
                        scheduledDate = dateForAnalytics ?: sub.scheduledDate
                    ) else sub
                }
                if (updatedSubTasks != task.subTasks) {
                    tasks[i] = task.copy(subTasks = updatedSubTasks)
                    return
                }
            }
        }
    }
}

class SchedulingService(private val taskService: TaskService) {

    private data class TempChunk(val taskId: String, val title: String, val subject: String, val type: TaskType, val priority: Priority, val dueDate: LocalDate)

    private fun getTaskPriority(task: Task, currentDate: LocalDate = LocalDate.now()): Priority {
        val daysUntilDue = ChronoUnit.DAYS.between(currentDate, task.dueDate)
        return when {
            daysUntilDue <= 1 -> Priority.HIGH
            daysUntilDue <= 7 && task.important -> Priority.HIGH
            daysUntilDue > 7 && task.important -> Priority.MEDIUM
            daysUntilDue <= 7 && !task.important -> Priority.MEDIUM
            else -> Priority.LOW
        }
    }

    fun generateSchedule(): List<ScheduleSlot> {
        val today = LocalDate.now()
        val unassignedChunks = mutableListOf<TempChunk>()
        val pendingTasks = taskService.tasks.filter { it.status == Status.PENDING }

        pendingTasks.forEach { task ->
            val priority = getTaskPriority(task, today)

            if (task.type == TaskType.DIPLOMA) {
                // Новая логика декомпозиции диплома
                val chapters = task.chaptersCount ?: 2 // Если не указано, берем 2 главы по умолчанию

                // Блок 1: Введение + содержание (1 слот)
                unassignedChunks.add(TempChunk(task.id, "${task.title}: Введение + содержание", task.subject, task.type, priority, task.dueDate))

                // Блоки для глав (по одному слоту на каждую главу)
                for (i in 1..chapters) {
                    unassignedChunks.add(TempChunk(task.id, "${task.title}: Глава $i", task.subject, task.type, priority, task.dueDate))
                }

                // Блок 3: Заключение + список источников (1 слот)
                unassignedChunks.add(TempChunk(task.id, "${task.title}: Заключение + список источников", task.subject, task.type, priority, task.dueDate))

            } else {
                // Старая логика генерации частей для обычных учебных задач
                val chunksCount = maxOf(1, task.type.estimatedHours / 2)
                for (i in 1..chunksCount) {
                    val chunkTitle = if (chunksCount > 1) "${task.title} (Часть $i из $chunksCount)" else task.title
                    unassignedChunks.add(TempChunk(task.id, chunkTitle, task.subject, task.type, priority, task.dueDate))
                }
            }
        }

        unassignedChunks.sortWith(compareByDescending<TempChunk> { it.priority }.thenBy { it.dueDate })

        val dailyMap = mutableMapOf<LocalDate, MutableList<TempChunk>>()
        unassignedChunks.forEach { chunk ->
            var targetDate = today // Начинаем распределение строго с сегодняшнего дня
            var placed = false
            while (!placed && targetDate.isBefore(chunk.dueDate.plusDays(7))) {

                // ЖЕСТКИЙ ПРОПУСК ВЫХОДНЫХ ПРИ СУБЪЕКТИВНОМ РАСПРЕДЕЛЕНИИ СЛОТОВ
                if (targetDate.dayOfWeek == java.time.DayOfWeek.SATURDAY || targetDate.dayOfWeek == java.time.DayOfWeek.SUNDAY) {
                    targetDate = targetDate.plusDays(1)
                    continue
                }

                val daySlots = dailyMap.getOrPut(targetDate) { mutableListOf() }
                if (daySlots.size < 2) {
                    daySlots.add(chunk)
                    placed = true
                } else {
                    targetDate = targetDate.plusDays(1)
                }
            }
        }

        val finalSchedule = mutableListOf<ScheduleSlot>()
        dailyMap.forEach { (date, chunksInDay) ->
            val sortedDay = chunksInDay.sortedByDescending { it.priority }
            sortedDay.forEachIndexed { index, chunk ->
                val startTime = if (index == 0) LocalTime.of(16, 0) else LocalTime.of(18, 0)
                finalSchedule.add(ScheduleSlot(
                    parentTaskId = chunk.taskId, title = chunk.title, subject = chunk.subject,
                    type = chunk.type, priority = chunk.priority, date = date,
                    startTime = startTime, endTime = startTime.plusHours(2), isFrog = (index == 0)
                ))
            }
        }

        taskService.schedule.clear()
        taskService.schedule.addAll(finalSchedule)
        return finalSchedule
    }
}

class AnalyticsService(private val taskService: TaskService) {
    fun getRecommendations(): List<String> {
        val allTasks = taskService.tasks
        // ИСПРАВЛЕНИЕ: Добавили переменную currentSchedule, чтобы студия не ругалась!
        val currentSchedule = taskService.schedule
        val today = LocalDate.now()

        val pendingTasks = allTasks.filter { it.status == Status.PENDING }
        val completedToday = allTasks.count { it.status == Status.COMPLETED && it.scheduledDate == today }
        val postponedCount = allTasks.count { it.status == Status.POSTPONED }
        val recommendations = mutableListOf<String>()

        if (completedToday >= 2) recommendations.add("🌟 Отличный темп! Ты выполнил уже $completedToday задач(и) за сегодня." +
                " Не забудь вознаградить себя качественным отдыхом.")
        else if (completedToday == 0 && currentSchedule.any { it.date == today }) recommendations.add("🚀 Самое сложное — это начать. " +
                "Правило 2-х минут: если задачу можно начать делать за 2 минуты (например, просто открыть Word), сделай этот первый шаг прямо сейчас.")

        val frogForToday = currentSchedule.find { it.date == today && it.isFrog }
        if (frogForToday != null) {
            val allTasksFlat = allTasks.flatMap { listOf(it) + it.subTasks }
            val isFrogCompleted = allTasksFlat.find { it.id == frogForToday.parentTaskId }?.status == Status.COMPLETED
            if (isFrogCompleted == false) {
                recommendations.add("🐸 Твоя главная 'Лягушка' на сегодня («${frogForToday.title}») всё ещё ждет! Съешь её первой, и остаток дня пройдет намного легче.")
            }
        }

        val burningTasks = pendingTasks.filter { ChronoUnit.DAYS.between(today, it.dueDate) in 0..1 }
        if (burningTasks.isNotEmpty()) recommendations.add("🔥 Внимание! Горят дедлайны по ${burningTasks.size} задач(ам) " +
                "(например, «${burningTasks.first().title}»). Сосредоточься на них, отложив несрочные дела.")

        if (postponedCount >= 3) recommendations.add("⚠️ Замечено $postponedCount отложенных задач. " +
                "Прокрастинация часто возникает из-за страха перед объемом. Разбей эти задачи на смехотворно маленькие шаги.")
        if (pendingTasks.size > 10) recommendations.add("⚖️ У тебя в бэклоге накопилось много дел (${pendingTasks.size}).")
        if (recommendations.size < 2) recommendations.add("🕒 Попробуй метод «Помидора»: 25 минут сфокусированной работы и 5 минут отдыха." +
                " Это помогает мозгу не переутомляться.")

        return recommendations.take(3)
    }
}