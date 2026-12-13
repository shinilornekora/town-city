package ru.course.cityservices.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Ключи навигации (ADR-006). Экран - это тип, параметр экрана - поле ключа.
// Ключи сериализуемы: стек переходов переживает поворот и перезапуск процесса

@Serializable
data object Splash : NavKey

@Serializable
data object Login : NavKey

@Serializable
data object Services : NavKey

@Serializable
data class ServiceDetail(val serviceId: Long) : NavKey

@Serializable
data object Requests : NavKey

@Serializable
data object Notifications : NavKey
