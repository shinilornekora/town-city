package ru.course.cityservices.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.course.cityservices.data.repository.RequestsRepository
import ru.course.cityservices.data.repository.ServicesRepository
import ru.course.cityservices.model.CreateRequestResult
import ru.course.cityservices.model.Service

data class ServiceDetailUiState(
    val loading: Boolean = true,
    val service: Service? = null,
    val comment: String = "",
    val address: String = "",
    val commentError: String? = null,
    val addressError: String? = null,
    val message: String? = null,
    val sending: Boolean = false,
    val created: Boolean = false,
)

/**
 * Карточка услуги и форма заявки. Идентификатор услуги приходит из ключа навигации
 * ServiceDetail(serviceId), а не из глобального состояния (ADR-006)
 */
class ServiceDetailViewModel(
    private val serviceId: Long,
    private val services: ServicesRepository,
    private val requests: RequestsRepository,
) : ViewModel() {

    private val state = MutableStateFlow(value = ServiceDetailUiState())
    val uiState: StateFlow<ServiceDetailUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            val service = services.getService(id = serviceId)

            state.update { it.copy(loading = false, service = service) }
        }
    }

    fun onCommentChange(value: String) {
        state.update { it.copy(comment = value, commentError = null) }
    }

    fun onAddressChange(value: String) {
        state.update { it.copy(address = value, addressError = null) }
    }

    fun onSubmit() {
        val current = state.value
        if (current.sending || current.service == null) return

        state.update { it.copy(sending = true, message = null, commentError = null, addressError = null) }

        viewModelScope.launch {
            val result = requests.create(
                serviceId = serviceId,
                comment = current.comment,
                address = current.address,
            )

            state.update { it.reduce(result = result) }
        }
    }

    companion object {

        fun factory(
            serviceId: Long,
            services: ServicesRepository,
            requests: RequestsRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ServiceDetailViewModel(serviceId = serviceId, services = services, requests = requests)
            }
        }
    }
}

internal fun ServiceDetailUiState.reduce(result: CreateRequestResult): ServiceDetailUiState =
    when (result) {
        is CreateRequestResult.Created -> copy(sending = false, created = true)

        is CreateRequestResult.SavedOffline -> copy(
            sending = false,
            message = "Не удалось отправить заявку. Заявка сохранена локально.",
        )

        is CreateRequestResult.ValidationError -> copy(
            sending = false,
            commentError = result.errors.comment,
            addressError = result.errors.address,
        )

        is CreateRequestResult.Failed -> copy(
            sending = false,
            message = when (result.reason) {
                CreateRequestResult.FailureReason.NO_SESSION -> "Сессия завершена. Войдите заново."
                CreateRequestResult.FailureReason.STORAGE -> "Не удалось сохранить заявку на устройстве."
            },
        )
    }
