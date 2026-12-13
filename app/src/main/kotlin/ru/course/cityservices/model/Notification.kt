package ru.course.cityservices.model

import kotlin.time.Instant

/**
 * Уведомление о смене статуса заявки. Неизменяемое: отметка «прочитано»
 * создаёт новую копию в репозитории, а не меняет поле на месте
 */
data class Notification(
    val id: Long,
    val requestId: Long,
    val text: String,
    val createdAt: Instant,
    val isRead: Boolean = false,
)
