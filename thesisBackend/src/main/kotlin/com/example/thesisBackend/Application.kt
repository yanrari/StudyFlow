package com.example.thesisBackend

import com.example.thesisBackend.routes.configureRouting
import com.example.thesisBackend.services.*
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.ktor.serialization.jackson.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    // Настройка JSON для корректной передачи LocalDate и LocalTime
    install(ContentNegotiation) {
        jackson {
            registerModule(JavaTimeModule())
            disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        }
    }

    // Инициализация микросервисов
    val taskService = TaskService()
    val schedulingService = SchedulingService(taskService)
    val analyticsService = AnalyticsService(taskService)

    // Подключение маршрутов (API Gateway)
    configureRouting(taskService, schedulingService, analyticsService)
}