package ru.course.cityservices.model

/**
 * Услуга каталога в том виде, в каком её видят экраны (ADR-003)
 */
data class Service(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
)
