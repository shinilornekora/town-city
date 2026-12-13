package ru.course.cityservices.data.remote

import java.io.IOException

/**
 * Граница сети. Отдаёт только DTO; превращение в модели приложения делают мапперы слоя данных.
 * Сбой связи сообщается исключением [IOException]
 */
interface CityApi {

    suspend fun login(username: String, password: String): AuthDto

    suspend fun getServices(): List<ServiceDto>

    suspend fun getRequests(userId: Long): List<RequestDto>

    suspend fun createRequest(
        userId: Long,
        serviceId: Long,
        comment: String,
        address: String,
    ): RequestDto
}
