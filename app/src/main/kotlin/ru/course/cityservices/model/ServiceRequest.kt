package ru.course.cityservices.model

import kotlin.time.Instant

/**
 * Заявка жителя. Модель приложения: не знает ни про сервер, ни про Room (ADR-003)
 */
data class ServiceRequest(
    val id: Long,
    val serviceId: Long,
    val status: RequestStatus,
    val comment: String,
    val address: String,
    val createdAt: Instant,
)
