package ru.course.cityservices.ui.requests

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.course.cityservices.data.repository.RequestsRepository
import ru.course.cityservices.model.RefreshResult
import ru.course.cityservices.model.RequestStatus
import ru.course.cityservices.model.ServiceRequest

data class RequestsUiState(
    val filter: RequestStatus? = null,
    val filters: List<RequestStatus> = RequestStatus.known,
    val requests: List<ServiceRequest> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

/**
 * Список заявок текущего пользователя. Фильтр и сортировка считаются здесь, а не в разметке;
 * список обновляется сам, когда опрос статусов записывает изменения в базу
 */
class RequestsViewModel(private val requests: RequestsRepository) : ViewModel() {

    private data class Progress(val loading: Boolean = true, val error: String? = null)

    private val filter = MutableStateFlow<RequestStatus?>(value = null)
    private val progress = MutableStateFlow(value = Progress())

    val uiState: StateFlow<RequestsUiState> =
        combine(requests.observeRequests(), filter, progress) { all, selected, current ->
            RequestsUiState(
                filter = selected,
                requests = all
                    .filter { request -> selected == null || request.status == selected }
                    .sortedByDescending { request -> request.createdAt },
                loading = current.loading,
                error = current.error,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = RequestsUiState(),
        )

    init {
        refresh()
    }

    fun refresh() {
        progress.value = Progress(loading = true)

        viewModelScope.launch {
            val error = when (requests.refresh()) {
                RefreshResult.NetworkError -> "Не удалось обновить заявки"
                RefreshResult.NoSession -> "Сессия завершена. Войдите заново."
                is RefreshResult.Updated -> null
            }

            progress.update { Progress(loading = false, error = error) }
        }
    }

    fun onFilterSelect(status: RequestStatus?) {
        filter.value = status
    }

    companion object {

        fun factory(requests: RequestsRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { RequestsViewModel(requests = requests) }
        }
    }
}
