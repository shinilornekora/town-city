package ru.course.cityservices.data.remote

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.random.Random

// Раньше тесты делили один экземпляр FakeApi и общий счётчик вызовов всех методов,
// поэтому результат зависел от порядка запуска. Теперь у каждого теста свой экземпляр,
// у каждого метода свой счётчик, случайность зафиксирована, а задержки пропускает runTest
class FakeApiTest {

    private val api = FakeApi(random = Random(seed = 42))

    @Test
    fun `четыре заявки подряд создаются успешно`() = runTest {
        repeat(times = 4) { i ->
            val created = api.createRequest(
                userId = 1L,
                serviceId = 1L,
                comment = "Заявка номер ${i + 1}",
                address = "ул. Ленина, 12",
            )
            assertEquals("Создана", created.status)
        }
    }

    @Test
    fun `пятая заявка падает с тайм-аутом`() = runTest {
        repeat(times = 4) {
            api.createRequest(userId = 1L, serviceId = 1L, comment = "Заявка", address = "ул. Ленина, 12")
        }

        try {
            api.createRequest(
                userId = 1L,
                serviceId = 1L,
                comment = "Пятая заявка",
                address = "ул. Ленина, 12",
            )
            throw AssertionError("Ожидался IOException, но заявка создалась")
        } catch (expected: IOException) {
            // ожидаемо: сервер зарегистрировал заявку, но ответ «не дошёл»
        }

        assertTrue(api.getRequests(userId = 1L).any { request -> request.comment == "Пятая заявка" })
    }

    @Test
    fun `каталог содержит восемь услуг`() = runTest {
        assertEquals(8, api.getServices().size)
    }

    @Test
    fun `вызовы каталога не сдвигают счётчик сбоев заявок`() = runTest {
        repeat(times = 6) { api.getServices() }

        // При общем счётчике пятый вызов (getServices) уже был бы «сбойным» для createRequest
        val created = api.createRequest(userId = 1L, serviceId = 2L, comment = "Фонарь", address = "пр. Мира, 4")

        assertEquals(1L, created.userId)
    }

    @Test
    fun `неверный пароль возвращает код ошибки`() = runTest {
        val response = api.login(username = "RUT", password = "wrong")

        assertEquals(false, response.success)
        assertEquals(AuthDto.INVALID_CREDENTIALS, response.errorCode)
    }
}
