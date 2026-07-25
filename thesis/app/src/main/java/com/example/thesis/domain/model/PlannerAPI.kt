package com.example.thesis.domain.model

import com.example.thesis.domain.model.*
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import retrofit2.Retrofit
import retrofit2.converter.jackson.JacksonConverterFactory
import retrofit2.http.*

// Специальный класс-обертка для отправки статуса
data class StatusUpdateRequest(val status: Status)

interface PlannerApi {
    @GET("/api/v1/tasks")
    suspend fun getTasks(): List<Task>

    @Headers("Content-Type: application/json")
    @POST("/api/v1/tasks")
    suspend fun addTask(@Body task: Task): Task

    @DELETE("/api/v1/tasks/{id}")
    suspend fun deleteTask(@Path("id") id: String)

    @Headers("Content-Type: application/json")
    @PATCH("/api/v1/tasks/{id}/status")
    suspend fun updateTaskStatus(@Path("id") id: String, @Body request: StatusUpdateRequest)

    @POST("/api/v1/schedule/generate")
    suspend fun generateSchedule(): List<ScheduleSlot>

    @GET("/api/v1/schedule")
    suspend fun getSchedule(): List<ScheduleSlot>

    @GET("/api/v1/analytics/recommendations")
    suspend fun getRecommendations(): List<String>
}

object RetrofitClient {
    // ВНИМАНИЕ: Измените IP-адрес для реального устройства!
    private const val BASE_URL = "http://192.168.0.18:8080/"

    private val mapper = ObjectMapper().apply {
        registerKotlinModule()
        registerModule(JavaTimeModule())
        disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    }

    val api: PlannerApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(JacksonConverterFactory.create(mapper))
            .build()
            .create(PlannerApi::class.java)
    }
}