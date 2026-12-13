package ru.course.cityservices.model

// Результаты операций слоя данных (ADR-005). Каждая операция возвращает свой тип,
// экран получает понятный вариант вместо строки ошибки или null

sealed interface LoginResult {

    data class Success(val user: User) : LoginResult

    data object WrongCredentials : LoginResult

    data class ServerError(val message: String) : LoginResult

    data object NetworkError : LoginResult
}

sealed interface CatalogResult {

    data class Success(val services: List<Service>) : CatalogResult

    data object NetworkError : CatalogResult
}

sealed interface CreateRequestResult {

    data class Created(val request: ServiceRequest) : CreateRequestResult

    data class SavedOffline(val request: ServiceRequest) : CreateRequestResult

    data class ValidationError(val errors: RequestFieldErrors) : CreateRequestResult

    data class Failed(val reason: FailureReason) : CreateRequestResult

    enum class FailureReason { NO_SESSION, STORAGE }
}

sealed interface RefreshResult {

    data class Updated(val changedStatuses: Int) : RefreshResult

    data object NetworkError : RefreshResult

    data object NoSession : RefreshResult
}

/**
 * Ошибки проверки полей заявки: у каждого поля своя
 */
data class RequestFieldErrors(
    val comment: String? = null,
    val address: String? = null,
) {

    val isEmpty: Boolean get() = comment == null && address == null
}
