package ru.course.cityservices.model

/**
 * Вошедший пользователь (текущая сессия)
 */
data class User(
    val id: Long,
    val username: String,
    val displayName: String,
)
