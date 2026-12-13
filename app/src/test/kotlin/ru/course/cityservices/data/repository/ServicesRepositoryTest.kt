package ru.course.cityservices.data.repository

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.course.cityservices.model.CatalogResult
import ru.course.cityservices.testing.StubCityApi
import ru.course.cityservices.testing.silentAnalytics
import java.io.IOException

class ServicesRepositoryTest {

    private val api = StubCityApi()
    private val repository = DefaultServicesRepository(api = api, analytics = silentAnalytics())

    @Test
    fun `каталог загружается и превращается в модели`() = runTest {
        val result = repository.loadCatalog() as CatalogResult.Success

        assertEquals(listOf("Уборка снега", "Освещение"), result.services.map { service -> service.title })
    }

    @Test
    fun `сбой сети - NetworkError`() = runTest {
        api.failure = IOException("Сеть недоступна")

        assertEquals(CatalogResult.NetworkError, repository.loadCatalog())
    }

    @Test
    fun `услуга по идентификатору берётся из загруженного каталога`() = runTest {
        repository.loadCatalog()

        assertEquals("Освещение", repository.getService(id = 2L)?.title)
        assertEquals(1, api.catalogCalls)
    }

    @Test
    fun `без каталога в памяти услуга загружается с сервера`() = runTest {
        assertEquals("Уборка снега", repository.getService(id = 1L)?.title)
        assertNull(repository.getService(id = 99L))
    }
}
