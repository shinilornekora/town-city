package ru.course.cityservices.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.data.repository.AuthRepository

/**
 * Связка экрана с ViewModel: создаёт ViewModel через фабрику и передаёт наверх только переход
 */
@Composable
fun LoginRoute(
    auth: AuthRepository,
    onLoggedIn: () -> Unit,
) {
    val viewModel: LoginViewModel = viewModel(factory = LoginViewModel.factory(auth = auth))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.loggedIn) {
        if (state.loggedIn) onLoggedIn()
    }

    LoginScreen(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onLoginClick = viewModel::onLoginClick,
        onDemoFill = viewModel::onDemoFill,
    )
}

/**
 * Экран входа без логики: рисует [LoginUiState] и сообщает о действиях пользователя
 */
@Composable
fun LoginScreen(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onDemoFill: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Городские услуги",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Личный кабинет жителя",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(height = 24.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.username,
            onValueChange = onUsernameChange,
            label = {
                Text(text = "Имя пользователя")
            },
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.password,
            onValueChange = onPasswordChange,
            label = {
                Text(text = "Пароль")
            },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 16.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onLoginClick,
            enabled = !state.loading,
        ) {
            if (state.loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(size = 18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(width = 8.dp))
            }
            Text(text = if (state.loading) "Выполняется вход…" else "Войти")
        }

        state.error?.let { text ->
            Spacer(modifier = Modifier.height(height = 8.dp))
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(modifier = Modifier.height(height = 24.dp))
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = onDemoFill,
        ) {
            Text(text = "Заполнить демо-доступ")
        }
        Spacer(modifier = Modifier.height(height = 8.dp))
        Text(
            text = "Демо-доступ: RUT / RUT",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
