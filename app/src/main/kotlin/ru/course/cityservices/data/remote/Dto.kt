package ru.course.cityservices.data.remote

import kotlin.time.Instant

// Сетевые модели (DTO) - точная форма ответа сервера. Дальше слоя данных не уходят (ADR-003)

data class ServiceDto(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
)

data class RequestDto(
    val id: Long,
    val userId: Long,
    val serviceId: Long,
    val status: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
)

data class AuthDto(
    val success: Boolean,
    val userId: Long,
    val displayName: String,
    val error: String? = null,
    val errorCode: String? = null,
) {

    companion object {

        const val INVALID_CREDENTIALS = "invalid_credentials"

        const val SERVICE_UNAVAILABLE = "service_unavailable"
    }
}
