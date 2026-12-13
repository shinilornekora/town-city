package ru.course.cityservices.analytics

import org.junit.Assert.assertEquals
import org.junit.Test

// Раньше тест падал на JVM («Method d in android.util.Log not mocked»).
// Теперь android.util.Log спрятан за интерфейсом EventLogger, и в тесте подставляется список в памяти
class AnalyticsTrackerTest {

    @Test
    fun `событие успешно записывается`() {
        val logged = mutableListOf<String>()
        val tracker = AnalyticsTracker(logger = { _, message -> logged += message })

        tracker.track(event = "test_event")

        assertEquals(listOf("test_event {}"), logged)
        assertEquals(listOf("test_event"), tracker.recentEvents().map { (event, _) -> event })
    }
}
