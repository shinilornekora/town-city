package ru.course.cityservices.data.mapper

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.course.cityservices.data.remote.RequestDto
import ru.course.cityservices.data.remote.ServiceDto
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.model.Service
import ru.course.cityservices.model.User
import ru.course.cityservices.testing.DEMO_SESSION
import ru.course.cityservices.testing.FIXED_NOW

class MappersTest {

    private val dto = RequestDto(
        id = 100001L,
        userId = 1L,
        serviceId = 3L,
        status = "В работе",
        comment = "Яма у подъезда",
        address = "ул. Садовая, 3",
        createdAt = FIXED_NOW,
    )

    @Test
    fun `услуга из DTO переносится в модель без потерь`() {
        val model = ServiceDto(id = 7L, title = "Парковки", description = "Разметка", category = "Транспорт").toModel()

        assertEquals(Service(id = 7L, title = "Парковки", description = "Разметка", category = "Транспорт"), model)
    }

    @Test
    fun `строка статуса превращается в перечисление при чтении из базы`() {
        val model = dto.toEntity().toModel()

        assertEquals(RequestStatus.IN_PROGRESS, model.status)
        assertEquals(100001L, model.id)
    }

    @Test
    fun `в базе сохраняется исходная строка статуса сервера`() {
        assertEquals("В работе", dto.toEntity().status)
    }

    @Test
    fun `незнакомая строка статуса становится UNKNOWN`() {
        val model = dto.copy(status = "Закрыта").toEntity().toModel()

        assertEquals(RequestStatus.UNKNOWN, model.status)
    }

    @Test
    fun `сессия и пользователь преобразуются туда и обратно`() {
        val user = DEMO_SESSION.toUser()

        assertEquals(User(id = 1L, username = "RUT", displayName = "RUT MIIT"), user)
        assertEquals(DEMO_SESSION, user.toSessionData())
    }
}
