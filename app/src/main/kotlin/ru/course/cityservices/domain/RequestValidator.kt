package ru.course.cityservices.domain

import ru.course.cityservices.model.RequestFieldErrors

/**
 * Правила заполнения заявки. Вызывается репозиторием заявок перед отправкой (ADR-005):
 * проверяются оба поля, ошибка возвращается для каждого поля отдельно
 */
object RequestValidator {

    const val MIN_COMMENT_LENGTH = 10

    fun validateComment(comment: String): String? = when {
        comment.isBlank() -> "Комментарий не заполнен"
        comment.length < MIN_COMMENT_LENGTH ->
            "Комментарий слишком короткий (минимум $MIN_COMMENT_LENGTH символов)"

        else -> null
    }

    fun validateAddress(address: String): String? = when {
        address.isBlank() -> "Адрес не заполнен"

        else -> null
    }

    /**
     * Полная проверка: ошибки всех полей сразу
     */
    fun validate(comment: String, address: String): RequestFieldErrors =
        RequestFieldErrors(
            comment = validateComment(comment = comment),
            address = validateAddress(address = address),
        )
}
