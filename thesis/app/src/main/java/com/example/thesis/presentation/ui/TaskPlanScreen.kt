package com.example.thesis.presentation.ui // Убедитесь, что пакет ваш

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.thesis.domain.model.*
import com.example.thesis.presentation.viewmodel.PlannerViewModel
import java.time.LocalDate
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import java.time.DayOfWeek
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.text.style.TextAlign
import java.time.temporal.TemporalAdjusters
import java.time.ZoneId

enum class Screen { HOME, ADD_TASK, CALENDAR, ANALYTICS }
enum class CalendarViewMode { TODAY, WEEK, MONTH }

@Composable
fun TaskPlanScreen(viewModel: PlannerViewModel) {
    var currentScreen by remember { mutableStateOf(Screen.HOME) }

    // Главный контейнер всего приложения - делаем нежно-желтый фон!
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets(0.dp)){
                NavigationBarItem(
                    selected = currentScreen == Screen.ADD_TASK,
                    onClick = { currentScreen = Screen.ADD_TASK },
                    icon = { Text("➕") },
                    label = { Text("Добавить") }
                )
                NavigationBarItem(
                    selected = currentScreen == Screen.CALENDAR,
                    onClick = { currentScreen = Screen.CALENDAR },
                    icon = { Text("📅") },
                    label = { Text("Расписание") }
                )
                NavigationBarItem(
                    selected = currentScreen == Screen.ANALYTICS,
                    onClick = { currentScreen = Screen.ANALYTICS },
                    icon = { Text("📊") },
                    label = { Text("Аналитика") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentScreen) {
                Screen.HOME -> HomeScreen()
                Screen.ADD_TASK -> AddTaskScreen(viewModel) { currentScreen = Screen.CALENDAR }
                Screen.CALENDAR -> CalendarScreen(viewModel)
                Screen.ANALYTICS -> AnalyticsScreen(viewModel)
            }
        }
    }
}

@Composable
fun HomeScreen() {
    // Этот контейнер растягивается на весь экран и центрирует текст
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Готовы поучиться?",
            style = MaterialTheme.typography.headlineLarge, // Сделал чуть крупнее
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFD54F),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun AddTaskScreen(viewModel: PlannerViewModel, onScheduleGenerated: () -> Unit) {
    val context = LocalContext.current
    // ПОДПИСЫВАЕМСЯ НА ЗАДАЧИ
    val tasks by viewModel.tasks.collectAsState()

    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var daysUntilDue by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TaskType.PRACTICE) }
    var expandedMenu by remember { mutableStateOf(false) }
    var chaptersCountText by remember { mutableStateOf("2") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Ввод учебных задач", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Дисциплина") }, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { expandedMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(selectedType.displayName) }
                        DropdownMenu(expanded = expandedMenu, onDismissRequest = { expandedMenu = false }) {
                            TaskType.entries.forEach { taskType ->
                                DropdownMenuItem(text = { Text(taskType.displayName) }, onClick = { selectedType = taskType; expandedMenu = false })
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(value = daysUntilDue, onValueChange = { daysUntilDue = it }, label = { Text("Дней до сдачи") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }

                if (selectedType == TaskType.DIPLOMA) {
                    OutlinedTextField(
                        value = chaptersCountText,
                        onValueChange = { newValue ->
                            if (newValue.isEmpty() || newValue.all { it.isDigit() }) {
                                chaptersCountText = newValue
                            }
                        },
                        label = { Text("Количество глав в дипломе") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }

                Button(
                    onClick = {
                        val days = daysUntilDue.toLongOrNull() ?: 0L
                        val chapters = if (selectedType == TaskType.DIPLOMA) {
                            chaptersCountText.toIntOrNull() ?: 2
                        } else {
                            null
                        }
                        viewModel.addTask(title, subject, selectedType, LocalDate.now().plusDays(days))
                        title = ""; subject = ""; daysUntilDue = ""
                        Toast.makeText(context, "Задача добавлена в бэклог", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                ) { Text("Добавить в бэклог") }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                viewModel.generateSchedule()
                Toast.makeText(context, "План составлен!", Toast.LENGTH_LONG).show()
                onScheduleGenerated()
            },
            // ЖЕЛТАЯ КНОПКА С ЧЕРНЫМ ТЕКСТОМ
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE082), contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Составить расписание", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))

        val schedule by viewModel.schedule.collectAsState() // Подписываемся на расписание

        Text("Уже в бэклоге:", fontWeight = FontWeight.Bold)
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            // ФИЛЬТР: Показываем только те задачи, под которые еще НЕТ слотов в расписании
            val tasksInBacklog = tasks.filter { task ->
                val isScheduled = schedule.any { it.parentTaskId == task.id }
                task.status == Status.PENDING && !isScheduled
            }

            items(tasksInBacklog) { task ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    // ИСПОЛЬЗУЕМ ROW, ЧТОБЫ РАСТАЩИТЬ ТЕКСТ И КНОПКУ ПО КРАЯМ
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // ТЕКСТ ЗАДАЧИ (СЛЕВА)
                        Text(
                            text = "📌 ${task.title} (${task.subject})",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f) // Занимает всё свободное место
                        )

                        Text(
                            text = "🗑️", // Вы можете вставить ❌ или любой другой стикер
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clickable {
                                    // Обработка клика осталась прежней
                                    viewModel.deleteTask(task.id)
                                }
                                .padding(8.dp) // Добавили отступы, чтобы было легко нажимать пальцем
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarScreen(viewModel: PlannerViewModel) {
    var viewMode by remember { mutableStateOf(CalendarViewMode.TODAY) }

    // ИСПРАВЛЕНИЕ: Явно привязываем системный часовой пояс смартфона
    val deviceZone = remember { ZoneId.systemDefault() }
    val today = remember(viewMode) { LocalDate.now(deviceZone) }

    var selectedDate by remember { mutableStateOf(LocalDate.now(deviceZone)) }
    val schedule by viewModel.schedule.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            OutlinedButton(
                onClick = {
                    viewMode = CalendarViewMode.TODAY
                    selectedDate = LocalDate.now(deviceZone)
                },
                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (viewMode == CalendarViewMode.TODAY) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            ) { Text("День") }
            OutlinedButton(
                onClick = { viewMode = CalendarViewMode.WEEK },
                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (viewMode == CalendarViewMode.WEEK) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            ) { Text("Неделя") }
            OutlinedButton(
                onClick = { viewMode = CalendarViewMode.MONTH },
                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (viewMode == CalendarViewMode.MONTH) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            ) { Text("Месяц") }
        }

        when (viewMode) {
            CalendarViewMode.TODAY -> {
                val dailyTasks = schedule.filter { it.date == selectedDate }
                ScheduleList(dailyTasks, viewModel)
            }
            CalendarViewMode.WEEK -> {
                // ИСПРАВЛЕНИЕ: Динамическое ограничение строго до конца текущей рабочей недели (пятницы)
                val endOfWeek = today.with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.FRIDAY))
                val weekTasks = schedule.filter { it.date in today..endOfWeek }
                ScheduleList(weekTasks, viewModel)
            }
            CalendarViewMode.MONTH -> {
                val daysInMonth = remember(today) {
                    val currentMonday = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
                    val dates = mutableListOf<LocalDate>()
                    var date = currentMonday

                    while (dates.size < 30) {
                        if (date.dayOfWeek != java.time.DayOfWeek.SATURDAY && date.dayOfWeek != java.time.DayOfWeek.SUNDAY) {
                            dates.add(date)
                        }
                        date = date.plusDays(1)
                    }
                    dates
                }

                Column(modifier = Modifier.padding(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        val weekDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт")
                        weekDays.forEach { dayName ->
                            Text(
                                text = dayName,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        userScrollEnabled = false
                    ) {
                        items(daysInMonth) { day ->
                            val tasksForDay = schedule.filter { it.date == day }
                            val taskCount = tasksForDay.size

                            val isPastDay = day.isBefore(today)
                            val isToday = day.isEqual(today)
                            val isSelected = day.isEqual(selectedDate)

                            Card(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .height(65.dp)
                                    .clickable {
                                        selectedDate = day
                                        viewMode = CalendarViewMode.TODAY
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = when {
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer // Выделение выбранного дня
                                        isToday -> MaterialTheme.colorScheme.secondaryContainer // Мягкое выделение текущего реального дня
                                        isPastDay -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        taskCount > 0 -> Color(0xFFFFCA28)
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${day.dayOfMonth}",
                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isPastDay) Color.Gray else MaterialTheme.colorScheme.onSurface
                                    )

                                    if (taskCount > 0) {
                                        Text(
                                            text = "$taskCount",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPastDay) Color.Gray else Color(0xFFD84315)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsScreen(viewModel: PlannerViewModel) {
    val recommendations by viewModel.recommendations.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val schedule by viewModel.schedule.collectAsState()
    val today = LocalDate.now()

    // Состояние для показа рекомендаций
    var showRecommendations by remember { mutableStateOf(false) }

    // Данные для списка на сегодня
    // Берем задачи из расписания на сегодня + находим оригинальные задачи для чекбокса
    val todaySlots = schedule.filter { it.date == today }

    // Статистика
    val totalTasks = tasks.size
    val completedTasks = tasks.count { it.status == Status.COMPLETED }
    val remainingTasks = totalTasks - completedTasks

    val closestTask = tasks.filter { it.status != Status.COMPLETED }.minByOrNull { it.dueDate }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("СВОДКА ЗА НЕДЕЛЮ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ВСЕГО", fontWeight = FontWeight.Bold); Text("$totalTasks")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ВЫПОЛНЕНО", fontWeight = FontWeight.Bold); Text("$completedTasks")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ОСТАЛОСЬ", fontWeight = FontWeight.Bold); Text("$remainingTasks")
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text("БЛИЖАЙШИЙ ДЕДЛАЙН", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            // (Ваш текущий блок дедлайна с ProgressIndicator)
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE082), contentColor = Color.Black)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (closestTask != null) {
                        val daysLeft = ChronoUnit.DAYS.between(today, closestTask.dueDate)
                        val subjectTasks = tasks.filter { it.subject == closestTask.subject }
                        val completedInSubject = subjectTasks.count { it.status == Status.COMPLETED }
                        val progressFraction = if (subjectTasks.isNotEmpty()) completedInSubject.toFloat() / subjectTasks.size else 0f

                        Text("${closestTask.title} по ${closestTask.subject}", fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${closestTask.dueDate.dayOfMonth} мая ($daysLeft дн.)", style = MaterialTheme.typography.bodyMedium)
                            Text("${(progressFraction * 100).toInt()}%", fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = Color.Black, trackColor = Color.White
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text("ПРОГРЕСС ЗА НЕДЕЛЮ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE082), contentColor = Color.Black)
            ) {
                // ИСПРАВЛЕНИЕ: Передаем и задачи, и текущее расписание!
                WeeklyProgressChart(tasks = tasks, schedule = schedule)
            }
        }

        // --- НОВЫЙ БЛОК: РЕКОМЕНДАЦИИ ---
        item {
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = {
                        viewModel.fetchPersonalRecommendations() // Запрашиваем у сервера!
                        showRecommendations = true
                    },
                    modifier = Modifier.padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color.Black)
                ) {
                    Text("📊 Рекомендации")
                }
            }
        }
    }

    // Всплывающее окно с рекомендациями
    if (showRecommendations) {
        AlertDialog(
            onDismissRequest = { showRecommendations = false },
            confirmButton = {
                TextButton(onClick = { showRecommendations = false }) { Text("Понятно!", color = Color.Black) }
            },
            title = { Text("Советы по продуктивности", color = Color.Black) },
            text = {
                Column {
                    recommendations.forEach { tip ->
                        Text("• $tip", color = Color.Black, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            },
            containerColor = Color(0xFFFFF9C4)
        )
    }
}

@Composable
fun WeeklyProgressChart(tasks: List<Task>, schedule: List<ScheduleSlot>) {
    val today = LocalDate.now()

    val currentDayOfWeek = today.dayOfWeek.value
    val startOfWeek = today.minusDays((currentDayOfWeek - 1).toLong())
    val weekDays = (0..6).map { startOfWeek.plusDays(it.toLong()) }
    val dayLabels = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")

    val flatTasks = tasks.flatMap { if (it.subTasks.isNotEmpty()) it.subTasks else listOf(it) }

    Box(modifier = Modifier.fillMaxWidth().height(150.dp).padding(16.dp)) {

        Canvas(modifier = Modifier.fillMaxSize()) {
            val axisY = size.height - 28.dp.toPx()
            drawLine(color = Color.Black, start = Offset(0f, 0f), end = Offset(0f, axisY), strokeWidth = 3f)
            drawLine(color = Color.Black, start = Offset(0f, axisY), end = Offset(size.width, axisY), strokeWidth = 3f)
        }

        Row(
            modifier = Modifier.fillMaxSize().padding(start = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.Bottom
        ) {
            weekDays.forEachIndexed { index, day ->
                // 1. Сколько выполнено в этот день
                val completedCount = flatTasks.count { it.status == Status.COMPLETED && it.scheduledDate == day }
                // 2. Сколько ЕЩЕ ОСТАЛОСЬ в расписании на этот день
                val pendingCount = schedule.count { it.date == day }

                // 3. Общий объем работы на этот день
                val totalInDay = completedCount + pendingCount

                // 4. Считаем процент выполнения (доля от 0.0 до 1.0)
                val heightFraction = if (totalInDay > 0) {
                    completedCount.toFloat() / totalInDay
                } else {
                    0f // Если на день ничего не планировалось, столбик не рисуем
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
                    Box(modifier = Modifier.weight(1f).padding(bottom = 6.dp), contentAlignment = Alignment.BottomCenter) {
                        if (heightFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    // Отрисовываем точную долю. Если 1 из 2, будет ровно 50% высоты!
                                    .fillMaxHeight(heightFraction.coerceAtLeast(0.05f))
                                    .background(Color.Black, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            )
                        }
                    }
                    Text(dayLabels[index], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleList(slots: List<ScheduleSlot>, viewModel: PlannerViewModel) {
    val context = LocalContext.current // Для всплывающих сообщений об ошибке

    if (slots.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("На этот период задач нет 🎉") }
        return
    }

    val monthNames = arrayOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")

    val grouped = slots.groupBy { it.date }.toSortedMap()
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        grouped.forEach { (date, dailySlots) ->
            item {
                // ИСПРАВЛЕНИЕ: Форматируем дату (День Месяц Год)
                val formattedDate = "${date.dayOfMonth} ${monthNames[date.monthValue - 1]} ${date.year}"

                Text(
                    text = "🗓️ $formattedDate",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }
            items(dailySlots.sortedBy { it.startTime }, key = { it.id }) { slot ->

                // 1. Создаем стейт без устаревших параметров
                val dismissState = rememberSwipeToDismissBoxState()

                // 2. Современный способ реагировать на свайпы
                LaunchedEffect(dismissState.currentValue) {
                    when (dismissState.currentValue) {
                        SwipeToDismissBoxValue.StartToEnd -> {
                            // Свайп вправо -> Выполнено!
                            viewModel.updateSlotStatus(slot.id, Status.COMPLETED)
                            dismissState.snapTo(SwipeToDismissBoxValue.Settled) // Сброс состояния
                        }
                        SwipeToDismissBoxValue.EndToStart -> {
                            // Свайп влево -> Проверяем, можно ли отложить
                            if (viewModel.canPostponeSlot(slot)) {
                                viewModel.updateSlotStatus(slot.id, Status.POSTPONED)
                                Toast.makeText(context, "Отложено в бэклог", Toast.LENGTH_SHORT).show()
                                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                            } else {
                                // ПРАВИЛО НЕ ПРОЙДЕНО! Блокируем свайп!
                                Toast.makeText(context, "Эту задачу нельзя отложить! (Лягушка или срочная)", Toast.LENGTH_LONG).show()
                                dismissState.snapTo(SwipeToDismissBoxValue.Settled) // Отпружиниваем карточку обратно
                            }
                        }
                        SwipeToDismissBoxValue.Settled -> { /* Карточка в покое, ничего не делаем */ }
                    }
                }
                // 3. Сама карточка (SwipeToDismissBox)
                SwipeToDismissBox(
                    state = dismissState,
                    modifier = Modifier.padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)),
                    backgroundContent = {
                        val backgroundColor by animateColorAsState(
                            when (dismissState.dismissDirection) {
                                SwipeToDismissBoxValue.StartToEnd -> Color(0xFF2E7D32) // Зеленый (Выполнено)
                                SwipeToDismissBoxValue.EndToStart -> if (viewModel.canPostponeSlot(slot)) Color(0xFFF57F17) else Color.DarkGray // Оранжевый или Серый (если нельзя)
                                else -> Color.Transparent
                            }, label = "bg_color"
                        )
                        val icon = when (dismissState.dismissDirection) {
                            SwipeToDismissBoxValue.StartToEnd -> "✅ Выполнено"
                            SwipeToDismissBoxValue.EndToStart -> if (viewModel.canPostponeSlot(slot)) "⏳ Отложить" else "⛔ Нельзя отложить!"
                            else -> ""
                        }
                        Box(
                            modifier = Modifier.fillMaxSize().background(backgroundColor).padding(horizontal = 20.dp),
                            contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                        ) { Text(text = icon, color = Color.White, fontWeight = FontWeight.Bold) }
                    },
                    content = {
                        // Сама карточка расписания (желтая тема)
                        val priorityColor = when (slot.priority) { Priority.HIGH -> Color.Red; Priority.MEDIUM -> Color(0xFFD4A017); Priority.LOW -> Color(0xFF2E7D32) }

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(0.25f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${slot.startTime}", fontWeight = FontWeight.Bold)
                                    Text("до", style = MaterialTheme.typography.bodySmall)
                                    Text("${slot.endTime}", fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(modifier = Modifier.height(40.dp).width(2.dp).padding(horizontal = 8.dp))
                                Column(modifier = Modifier.weight(0.75f)) {
                                    Text(slot.title, fontWeight = FontWeight.SemiBold)
                                    Text(slot.subject, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                    if (slot.isFrog) Text("🐸 Главная задача дня!", style = MaterialTheme.typography.bodySmall)
                                    Text("${slot.type.displayName} | ${slot.priority.displayName}", style = MaterialTheme.typography.bodySmall, color = priorityColor)
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}