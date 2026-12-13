package ru.course.cityservices.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

/**
 * Строка таблицы заявок. Схема таблицы совпадает с исходной (версия 1),
 * поэтому данные, сохранённые прежней версией приложения, читаются без миграции
 */
@Entity(tableName = "requests")
data class RequestEntity(
    @PrimaryKey val id: Long,
    val userId: Long,
    val serviceId: Long,
    val status: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
)
