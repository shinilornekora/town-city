package ru.course.cityservices.data.repository

import ru.course.cityservices.analytics.AnalyticsTracker
import ru.course.cityservices.data.mapper.toModel
import ru.course.cityservices.data.remote.CityApi
import ru.course.cityservices.model.CatalogResult
import ru.course.cityservices.model.Service
import java.io.IOException

/**
 * Каталог услуг (ADR-002). Последний загруженный каталог хранится в памяти:
 * карточка услуги получает услугу по идентификатору из ключа навигации
 */
interface ServicesRepository {

    suspend fun loadCatalog(): CatalogResult

    suspend fun getService(id: Long): Service?
}

class DefaultServicesRepository(
    private val api: CityApi,
    private val analytics: AnalyticsTracker,
) : ServicesRepository {

    @Volatile
    private var cache: List<Service>? = null

    override suspend fun loadCatalog(): CatalogResult {
        val loaded = try {
            api.getServices().map { dto -> dto.toModel() }
        } catch (exception: IOException) {
            analytics.track(event = "catalog_failed")

            return CatalogResult.NetworkError
        }

        cache = loaded
        analytics.track(event = "catalog_loaded", params = mapOf("count" to loaded.size.toString()))

        return CatalogResult.Success(services = loaded)
    }

    override suspend fun getService(id: Long): Service? {
        cache?.firstOrNull { service -> service.id == id }?.let { cached -> return cached }

        // Каталога в памяти нет (например, процесс был перезапущен на экране карточки) - загружаем
        val result = loadCatalog() as? CatalogResult.Success ?: return null

        return result.services.firstOrNull { service -> service.id == id }
    }
}
