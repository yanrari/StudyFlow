package com.example.thesisBackend.routes

import com.example.thesisBackend.models.*
import com.example.thesisBackend.services.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting(
    taskService: TaskService,
    schedulingService: SchedulingService,
    analyticsService: AnalyticsService
) {
    routing {
        route("/api/v1") {

            route("/tasks") {
                get { call.respond(taskService.getAllTasks()) }
                post {
                    val task = call.receive<Task>()
                    taskService.addTask(task)
                    call.respond(HttpStatusCode.Created, task)
                }
                delete("/{id}") {
                    val id = call.parameters["id"] ?: return@delete call.respond(HttpStatusCode.BadRequest)
                    taskService.deleteTask(id)
                    call.respond(HttpStatusCode.OK)
                }
                patch("/{id}/status") {
                    val id = call.parameters["id"] ?: return@patch call.respond(HttpStatusCode.BadRequest)
                    val request = call.receive<StatusUpdateRequest>()
                    taskService.updateStatus(id, request.status)
                    call.respond(HttpStatusCode.OK)
                }
            }

            route("/schedule") {
                get { call.respond(taskService.schedule.toList()) }
                post("/generate") {
                    val newSchedule = schedulingService.generateSchedule()
                    call.respond(HttpStatusCode.OK, newSchedule)
                }
            }

            route("/analytics") {
                get("/recommendations") {
                    call.respond(analyticsService.getRecommendations())
                }
            }
        }
    }
}