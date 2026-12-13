package ru.course.cityservices.model

/**
 * Статус заявки. Строка сервера превращается в значение перечисления в слое данных (ADR-003),
 * экраны работают только с перечислением
 */
enum class RequestStatus(val title: String) {
    CREATED(title = "Создана"),

    ACCEPTED(title = "Принята"),

    IN_PROGRESS(title = "В работе"),

    DONE(title = "Выполнена"),

    /**
     * Строка, которой нет в контракте сервера. Явное значение вместо молчаливого null
     */
    UNKNOWN(title = "Неизвестен"),
    ;

    /**
     * Единственный допустимый следующий статус; для DONE и UNKNOWN - null
     */
    fun next(): RequestStatus? = when (this) {
        CREATED -> ACCEPTED
        ACCEPTED -> IN_PROGRESS
        IN_PROGRESS -> DONE
        DONE, UNKNOWN -> null
    }

    companion object {

        /**
         * Статусы из контракта сервера (без UNKNOWN)
         */
        val known: List<RequestStatus> = entries - UNKNOWN

        /**
         * Строки статусов приходят с сервера как есть; неизвестная строка - null
         */
        fun fromTitle(title: String): RequestStatus? =
            known.firstOrNull { entry -> entry.title == title }
    }
}
