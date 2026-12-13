package ru.course.cityservices.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.data.repository.RequestsRepository
import ru.course.cityservices.data.repository.ServicesRepository
import ru.course.cityservices.model.Service

@Composable
fun ServiceDetailRoute(
    serviceId: Long,
    services: ServicesRepository,
    requests: RequestsRepository,
    onBack: () -> Unit,
    onCreated: () -> Unit,
) {
    val viewModel: ServiceDetailViewModel = viewModel(
        factory = ServiceDetailViewModel.factory(
            serviceId = serviceId,
            services = services,
            requests = requests,
        )
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.created) {
        if (state.created) onCreated()
    }

    ServiceDetailScreen(
        state = state,
        onCommentChange = viewModel::onCommentChange,
        onAddressChange = viewModel::onAddressChange,
        onSubmit = viewModel::onSubmit,
        onBack = onBack,
    )
}

@Composable
fun ServiceDetailScreen(
    state: ServiceDetailUiState,
    onCommentChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    val service = state.service

    when {
        state.loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        service == null -> Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(all = 20.dp)
        ) {
            Text(text = "Услуга не найдена. Проверьте соединение.")
            Spacer(modifier = Modifier.height(height = 12.dp))
            OutlinedButton(onClick = onBack) {
                Text(text = "Назад")
            }
        }

        else -> ServiceForm(
            service = service,
            state = state,
            onCommentChange = onCommentChange,
            onAddressChange = onAddressChange,
            onSubmit = onSubmit,
            onBack = onBack,
        )
    }
}

@Composable
private fun ServiceForm(
    service: Service,
    state: ServiceDetailUiState,
    onCommentChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 20.dp)
    ) {
        Text(
            text = service.title,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = service.category,
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
        Text(text = service.description)
        Spacer(modifier = Modifier.height(height = 20.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.comment,
            onValueChange = onCommentChange,
            label = {
                Text(text = "Комментарий")
            },
            isError = state.commentError != null,
            supportingText = state.commentError?.let { error -> { Text(text = error) } },
            minLines = 3
        )
        Spacer(modifier = Modifier.height(height = 12.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.address,
            onValueChange = onAddressChange,
            label = {
                Text(text = "Адрес (улица, дом)")
            },
            isError = state.addressError != null,
            supportingText = state.addressError?.let { error -> { Text(text = error) } },
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 12.dp))

        state.message?.let { text ->
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(height = 12.dp))
        }

        Row {
            OutlinedButton(
                onClick = onBack,
                enabled = !state.sending
            ) {
                Text(text = "Назад")
            }
            Spacer(modifier = Modifier.width(width = 8.dp))
            Button(
                onClick = onSubmit,
                enabled = !state.sending
            ) {
                Text(text = if (state.sending) "Отправка…" else "Создать заявку")
            }
        }
    }
}
