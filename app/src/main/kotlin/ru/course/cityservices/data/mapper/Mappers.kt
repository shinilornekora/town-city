package ru.course.cityservices.data.mapper

import ru.course.cityservices.data.local.RequestEntity
import ru.course.cityservices.data.local.SessionData
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.data.remote.ServiceDto
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.model.Service
import ru.course.cityservices.model.ServiceRequest
import ru.course.cityservices.model.User

// Мапперы слоя данных (ADR-003): единственное место, где встречаются
// сетевые DTO, строки Room и модели приложения

fun ServiceDto.toModel(): Service = Service(
    id = id,
    title = title,
    description = description,
    category = category,
)

fun RequestDto.toEntity(): RequestEntity = RequestEntity(
    id = id,
    userId = userId,
    serviceId = serviceId,
    status = status,
    comment = comment,
    address = address,
    createdAt = createdAt,
)

fun RequestEntity.toModel(): ServiceRequest = ServiceRequest(
    id = id,
    serviceId = serviceId,
    status = statusOf(title = status),
    comment = comment,
    address = address,
    createdAt = createdAt,
)

/**
 * Строка статуса сервера -> перечисление; незнакомая строка становится явным UNKNOWN
 */
fun statusOf(title: String): RequestStatus =
    RequestStatus.fromTitle(title = title) ?: RequestStatus.UNKNOWN

fun SessionData.toUser(): User = User(id = userId, username = username, displayName = displayName)

fun User.toSessionData(): SessionData =
    SessionData(username = username, userId = id, displayName = displayName)
