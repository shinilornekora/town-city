package ru.course.cityservices.analytics

import kotlin.time.Clock

/**
 * Куда пишутся события аналитики. На устройстве - системный журнал Android,
 * в тестах - простой список в памяти
 */
fun interface EventLogger {

    fun log(tag: String, message: String)
}

/**
 * Аналитика больше не обращается к android.util.Log напрямую: платформенный вызов
 * спрятан за [EventLogger], поэтому класс проверяется обычным JVM-тестом
 */
class AnalyticsTracker(
    private val logger: EventLogger,
    private val clock: Clock = Clock.System,
) {

    private val buffer = mutableListOf<Pair<String, Long>>()

    fun track(event: String, params: Map<String, String> = emptyMap()) {
        logger.log(tag = TAG, message = "$event $params")

        buffer += event to clock.now().toEpochMilliseconds()
    }

    fun recentEvents(): List<Pair<String, Long>> = buffer.toList()

    private companion object {

        const val TAG = "CityAnalytics"
    }
}
